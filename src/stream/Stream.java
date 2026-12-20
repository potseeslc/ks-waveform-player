package stream;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import me.jxl.kiosk.plugins.*;

public final class Stream implements KioskPlugin {
    private PluginHost host;
    private final ScheduledExecutorService workers=Executors.newScheduledThreadPool(2);
    private final ScheduledExecutorService timers=Executors.newSingleThreadScheduledExecutor();
    private final ScheduledExecutorService images=Executors.newSingleThreadScheduledExecutor();
    private final CardWrites writes=new CardWrites();
    private boolean draining;
    private synchronized void enqueue(String key,Map<String,Object> value){
        if(stopped) return;
        writes.offer(key,value);
        if(!draining){
            draining=true;
            timers.execute(this::flush);
        }
    }
    private synchronized void flush(){
        if(stopped || !writes.pending()){draining=false;return;}
        try {
            if(!writes.drainOne((key,value)->host.publishCardData(key,value)))
                host.status("Display update skipped · check card limits",true);
        } finally {
            if(!stopped) timers.schedule(this::flush,CardWrites.INTERVAL_MS,TimeUnit.MILLISECONDS);
        }
    }
    private Map<String,Object> settings, current;
    private final Map<String,Object> view=new HashMap<>();
    private String identity="";
    private volatile long generation;
    private volatile boolean stopped;
    private int events, cardRead;
    private String speaker="";
    private long bridgeRetryAt;
    private String followed="", subscription="";
    private int sequence;
    private Speaker auto=Speaker.EMPTY;

    private void follow(String name){
        if(name.equals(followed) && !(name.isEmpty() && !subscription.isEmpty())) return;
        if(!subscription.isEmpty()) host.haUnsubscribe(subscription);
        followed=name;
        auto=Speaker.EMPTY;
        subscription="";
        if(name.isEmpty()) return;
        String key="speaker"+(++sequence);
        subscription=key;
        host.haSubscribe(key,Speaker.request(name),(ok,data,error)->{
            synchronized(Stream.this){
                if(!stopped && !ok && key.equals(subscription)){
                    followed="";
                    host.status("Select a speaker on the card if automatic lookup is unavailable",false);
                }
            }
        });
    }
    private void resolved(Map<?,?> data){
        Speaker next=Speaker.parse(data.get("event"));
        if("ended".equals(data.get("type"))) followed="";
        if(!auto.entity.equals(next.entity) || !auto.queue.equals(next.queue)){
            auto=next;
            if(current!=null) refresh();
        }
    }

    private synchronized void readSpeaker(int attempt){
        if(stopped || !mediaAllowed) return;
        int request=++cardRead;
        host.executeCommand("getCardSettings",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(stopped || request!=cardRead) return;
                String next=ok ? Signal.cardSpeaker(data) : "";
                if(ok && data instanceof Map){
                    Object cards=((Map<?,?>)data).get("cards");
                    Object rows=cards instanceof Map ? ((Map<?,?>)cards).get("stream") : null;
                    fullBleed=false;
                    if(rows instanceof List) for(Object row:(List<?>)rows){
                        if(row instanceof Map && Boolean.TRUE.equals(((Map<?,?>)row).get("bleed"))) fullBleed=true;
                    }
                    checkTip();
                }
                String previous=speaker;
                speaker=next;
                if(current!=null && !previous.equals(next)) refresh();
                if(!ok && attempt<2) workers.schedule(()->{
                    synchronized(Stream.this){
                        if(request==cardRead) readSpeaker(attempt+1);
                    }
                },2,TimeUnit.SECONDS);
            }
        });
    }
    private boolean playing, holding, starting, clearing, mediaAllowed;
    private int screenFailures, profiles;
    private ScheduledFuture<?> release, retry, screenRetry;

    private boolean shortcutShown, opening;
    private boolean wantShortcut(){
        return !stopped && mediaAllowed && holding && !clearing && playing && current!=null
            && Boolean.TRUE.equals(settings.get("musicScreen"))
            && Boolean.TRUE.equals(settings.get("floatingShortcut"));
    }
    private void syncShortcut(){
        boolean wanted=wantShortcut();
        if(wanted==shortcutShown) return;
        try {
            if(wanted){
                // The dashboard layer stays below the screensaver, menu and voice UI.
                host.showOverlay("music",OverlaySpec.at(OverlaySpec.BOTTOM_RIGHT).size(56,56).inset(16),
                    (context,theme)->{
                        android.widget.ImageButton button=new android.widget.ImageButton(context);
                        button.setContentDescription("Open Stream Player");
                        button.setImageDrawable(theme.icon("mdi:music","onPrimary"));
                        android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
                        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                        circle.setColor(theme.color("primary"));
                        button.setBackground(circle);
                        button.setPadding(0,0,0,0);
                        button.setOnClickListener(v->reopen());
                        return button;
                    });
            }else host.hideOverlay("music");
            shortcutShown=wanted;
        } catch(RuntimeException unavailable){
            host.status("Floating shortcut unavailable. Use Quick Controls → Screensaver.",true);
        }
    }
    synchronized void reopen(){
        if(!wantShortcut() || opening) return;
        opening=true;
        host.executeCommand("startScreensaver",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                opening=false;
                if(!ok && !stopped) host.status("Couldn’t open Stream Player. Tap to retry.",true);
            }
        });
    }

    // A successful start holds the override until the pause grace period ends.
    // Never reopen a manually dismissed screen on track or volume changes.
    private synchronized void syncScreen(){
        if(stopped) return;
        syncShortcut();
        boolean enabled=mediaAllowed && Boolean.TRUE.equals(settings.get("musicScreen"));
        if(enabled && playing){
            if(release!=null){release.cancel(false);release=null;}
            if(holding || starting || clearing || screenRetry!=null) return;
            starting=true;
            host.executeCommand("setScreensaverMode",Collections.singletonMap("mode","native_dashboard"),(ok,data,error)->{
                synchronized(Stream.this){
                    if(stopped) return;
                    if(!ok){starting=false;retryScreen("set");return;}
                    if(!playing || !mediaAllowed || !Boolean.TRUE.equals(settings.get("musicScreen"))){
                        starting=false;
                        releaseScreen();
                        return;
                    }
                    host.executeCommand("startScreensaver",Collections.emptyMap(),(success,result,err)->{
                        synchronized(Stream.this){
                            if(stopped) return;
                            starting=false;
                            if(!success){
                                retryScreen("start");
                                releaseScreen();
                                return;
                            }
                            holding=true;
                            screenFailures=0;
                            syncScreen();
                        }
                    });
                }
            });
        }else if(holding && !clearing && screenRetry==null){
            if(!enabled) releaseScreen();
            else if(release==null) release=timers.schedule(()->{
                synchronized(Stream.this){
                    release=null;
                    if(!stopped && !playing && holding && !clearing) releaseScreen();
                }
            },15,TimeUnit.SECONDS);
        }
    }
    private void retryScreen(String operation){
        host.status("Couldn’t "+operation+" screensaver. Retrying.",true);
        if(screenRetry!=null) return;
        screenRetry=timers.schedule(()->{
            synchronized(Stream.this){
                screenRetry=null;
                if(stopped) return;
                if(clearing) releaseScreen();
                else syncScreen();
            }
        },Math.min(60,2 << Math.min(screenFailures++,5)),TimeUnit.SECONDS);
    }
    private void releaseScreen(){
        if(release!=null){release.cancel(false);release=null;}
        clearing=true;
        syncShortcut();
        host.executeCommand("clearScreensaverMode",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(stopped) return;
                if(!ok){retryScreen("clear");return;}
                clearing=holding=false;
                syncScreen();
            }
        });
    }

    // A placed card may be behind a clock or an ordinary dashboard. Wait for
    // both visibility signals before spending the device's one reminder.
    private File tipMarker;
    private boolean tipDone, cardShown, nativeSaver, fullBleed;
    private int cardEvents, saverEvents;
    private ScheduledFuture<?> tipDelay;

    private void watchTip(){
        try {
            tipMarker=new File(host.dataDirectory(),"cover-dismissal-seen");
            tipDone=tipMarker.exists();
        } catch(RuntimeException unavailable){tipMarker=null;}
        if(tipDone) return;
        host.subscribe("dashboard.cards");
        host.subscribe("screensaver.view");
        host.executeCommand("getCardState",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(!stopped && cardEvents==0 && ok && data instanceof Map) cardState((Map<?,?>)data);
            }
        });
        host.executeCommand("getScreensaverAppearance",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(!stopped && saverEvents==0 && ok && data instanceof Map) saverState((Map<?,?>)data);
            }
        });
    }
    private void cardState(Map<?,?> data){
        cardEvents++;
        Object count=data.get("shown");
        cardShown=count instanceof Number && ((Number)count).intValue()>0;
        checkTip();
    }
    private void saverState(Map<?,?> data){
        saverEvents++;
        nativeSaver="native_dashboard".equals(data.get("view"));
        checkTip();
    }
    private boolean canShowTip(){
        return !stopped && mediaAllowed && fullBleed && nativeSaver && cardShown
            && playing && mode.isEmpty() && Boolean.TRUE.equals(view.get("allowed"));
    }
    private void checkTip(){
        if(!tipDone && tipDelay==null && canShowTip())
            tipDelay=timers.schedule(this::showTip,600,TimeUnit.MILLISECONDS);
    }
    private synchronized void showTip(){
        tipDelay=null;
        if(!canShowTip()) return;
        tipDone=true;
        Map<String,Object> tip=new HashMap<>();
        tip.put("show",true);
        tip.put("shortcut",shortcutShown);
        enqueue("tip",tip);
        if(tipMarker!=null){
            try {tipMarker.createNewFile();}
            catch(IOException | SecurityException ignored){/* Once this session if storage is read-only. */}
        }
        timers.schedule(()->{
            Map<String,Object> fade=new HashMap<>(tip);
            fade.put("fade",true);
            enqueue("tip",fade);
        },6,TimeUnit.SECONDS);
        timers.schedule(()->enqueue("tip",Collections.singletonMap("show",false)),6400,TimeUnit.MILLISECONDS);
    }

    @Override public synchronized void start(PluginHost h, Map<String,Object> config) {
        host=h;
        settings=new HashMap<>(config);
        cleanSettings();
        host.subscribe("player.state");
        host.subscribe("cards.settings");
        host.subscribe("user.state");
        watchTip();
        measureDisplay();
        timers.scheduleWithFixedDelay(this::measureDisplay, 10, 10, TimeUnit.SECONDS);
        readUser(0);
    }
    private synchronized void readUser(int attempt){
        if(stopped || profiles!=0) return;
        host.executeCommand("getActiveUser",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(stopped || profiles!=0) return;
                if(ok && data instanceof Map) changeUser((Map<?,?>)data);
                else {
                    host.status("Waiting for Kiosk profile",true);
                    timers.schedule(()->readUser(attempt+1),Math.min(60,2 << Math.min(attempt,5)),TimeUnit.SECONDS);
                }
            }
        });
    }
    private void changeUser(Map<?,?> user){
        int profile=++profiles;
        generation++;
        if(retry!=null) retry.cancel(false);
        openPanel("",0,false);
        current=null;
        syncShortcut();
        identity=speaker="";
        cardRead++;
        follow("");
        auto=Speaker.EMPTY;
        bridgeRetryAt=0;
        Object role=user.get("role");
        Object permissions=role instanceof Map ? ((Map<?,?>)role).get("permissions") : null;
        mediaAllowed=permissions instanceof Map && (Boolean.TRUE.equals(((Map<?,?>)permissions).get("media"))
            || Boolean.TRUE.equals(((Map<?,?>)permissions).get("admin")));
        view.clear();
        enqueue("stream",view);
        if(!mediaAllowed){
            playing=false;
            syncScreen();
            host.status("Media unavailable for this profile",false);
            return;
        }
        readSpeaker(0);
        int initial=events;
        host.executeCommand("getNowPlaying",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(!stopped && profile==profiles && ok && events==initial && data instanceof Map) update((Map<?,?>)data);
            }
        });
    }

    private Map<String,Object> layout = Collections.emptyMap();
    private synchronized void measureDisplay(){
        if(stopped) return;
        host.executeCommand("getDeviceInfo",Collections.emptyMap(),(ok,info,error)->{
            synchronized(Stream.this){
                if(stopped || !ok || !(info instanceof Map)) return;
                Map<String,Object> next=Layout.measure((Map<?,?>)info);
                if(!next.isEmpty() && !next.equals(layout)){
                    enqueue("layout",next);
                    layout=next;
                }
            }
        });
    }

    private static String text(Map<?,?> map,String key){
        Object value=map.get(key);
        return value instanceof String ? ((String)value).trim() : "";
    }
    private void cleanSettings(){
        Map<String,Object> changes=Signal.cleanup(settings);
        if(!changes.isEmpty()){
            settings.putAll(changes);
            host.updateSettings(changes);
        }
    }
    private String connectionLabel(){
        if(Signal.nativeMusic(settings))
            return text(settings,"token").isEmpty()?"Kiosk Music Assistant":"Kiosk Music Assistant · unused direct token saved";
        if(!Signal.direct(settings)) return "Home Assistant bridge";
        if(text(settings,"server").regionMatches(true,0,"http://",0,7))
            return Signal.allowHttp(settings)?"Direct · unencrypted HTTP":"Direct · HTTP blocked";
        return "Direct · HTTPS";
    }
    @Override public synchronized void configure(Map<String,Object> config){
        if(!config.equals(settings)){
            generation++;
            request++;
            boolean changedServer=!text(settings,"server").equals(text(config,"server"))
                && !text(settings,"token").isEmpty()
                && text(settings,"token").equals(text(config,"token"));
            settings=new HashMap<>(config);
            if(changedServer){
                settings.put("token","");
                host.updateSettings(Collections.singletonMap("token",""));
            }
            cleanSettings();
            bridgeRetryAt=0;
            syncScreen();
            if(current!=null) refresh();
        }
    }
    @Override public synchronized void onEvent(String event,Map<String,Object> data){
        if(stopped) return;
        if(event.equals("ks.dashboard.cards")){cardState(data);return;}
        if(event.equals("ks.screensaver.view")){saverState(data);return;}
        if(event.equals("ks.user.state")){changeUser(data);return;}
        if(!mediaAllowed) return;
        if(!subscription.isEmpty() && event.equals("ks.ha.subscription."+subscription)) resolved(data);
        if(event.equals("ks.cards.settings")) readSpeaker(0);
        if(event.equals("ks.player.state")) {events++; update(data);}
    }
    private void update(Map<?,?> data){
        if(stopped) return;
        boolean wasPlaying=playing;
        playing=Boolean.TRUE.equals(data.get("playing"));
        current=new HashMap<>();
        for(String key:new String[]{"active","playerName","title","artist","album","durationMs","artwork"})
            current.put(key,data.get(key));
        syncScreen();
        String id=Arrays.asList(current.get("active"),current.get("playerName"),current.get("title"),
            current.get("artist"),current.get("album"),current.get("durationMs"),current.get("artwork")).toString();
        // A paused local speaker can retain metadata after MA releases the queue.
        // On resuming the same song, retry any analysis missed while idle.
        if(!id.equals(identity) || (playing && !wasPlaying && !view.containsKey("points"))){
            identity=id;
            refresh();
        }
        checkTip();
    }
    private synchronized void publish(long id,String key,Object value){
        if(stopped || id!=generation) return;
        view.put(key,value);
        enqueue("stream",view);
    }
    private Analysis nativeApi(){
        return new Analysis(new KioskMusic((command,args,reply)->host.maCall(command,args,reply::done)),connectionLabel());
    }
    private void refresh(){
        if(stopped) return;
        long id=++generation;
        if(retry!=null){retry.cancel(false);retry=null;}
        view.clear();
        view.put("allowed",true);
        String title=text(current,"title"), artist=text(current,"artist");
        String name=text(current,"playerName");
        follow(Boolean.TRUE.equals(current.get("active")) ? name : "");
        if(!auto.entity.isEmpty()){
            view.put("speaker",auto.entity);
            view.put("name",Signal.limit(name,512));
        }
        publish(id,"title",Signal.limit(title,1024));
        boolean active=Boolean.TRUE.equals(current.get("active"));
        if(!mode.isEmpty()) openPanel(active?mode:"",0,false);
        if(active && Boolean.TRUE.equals(current.get("artwork"))) artwork(id,0);
        if(Boolean.FALSE.equals(settings.get("waveforms"))){
            host.status(connectionLabel()+" · waveforms off",false);
            return;
        }
        Object duration=current.get("durationMs");
        long ms=duration instanceof Number?((Number)duration).longValue():0;
        if(Signal.nativeMusic(settings)){
            String override=text(settings,"playerId");
            Analysis api=nativeApi();
            report(id,connectionLabel()+(active?" · checking track":" · waiting for music"),false);
            if(!active) return;
            workers.schedule(()->connect(api,id,name,override,title,artist,ms,0),650,TimeUnit.MILLISECONDS);
            return;
        }
        if(Signal.direct(settings)){
            String url=text(settings,"server"), token=text(settings,"token");
            if(url.isEmpty() || token.isEmpty()){
                host.status("Enter the Music Assistant URL and access token",false);
                return;
            }
            final Analysis api;
            try {
                api=new Analysis(url,token,Signal.allowHttp(settings));
            } catch(Analysis.HttpBlocked blocked){
                host.status("HTTP blocked. Choose Kiosk Satellite or explicitly select Direct Music Assistant and allow local HTTP.",true);
                return;
            } catch(Exception invalid){
                host.status("Check the Music Assistant server address and token format",true);
                return;
            }
            String override=text(settings,"playerId");
            host.status(connectionLabel()+" · checking connection",false);
            workers.schedule(()->connect(api,id,name,override,active?title:"",artist,ms,0),650,TimeUnit.MILLISECONDS);
            return;
        }
        if(!active || title.isEmpty()){
            host.status("Home Assistant bridge · waiting for music",false);
            return;
        }
        String entity=Signal.waveformSource(settings,speaker.isEmpty()?auto.entity:speaker);
        if(!entity.isEmpty() && !title.isEmpty()){
            if(System.nanoTime()<bridgeRetryAt && text(settings,"waveformEntity").isEmpty()) return;
            host.status("Checking track waveform",false);
            loadHome(id,entity,title,artist,ms,0);
            return;
        }
        host.status("Waiting for a matching Home Assistant speaker",false);
    }
    private synchronized void report(long id,String message,boolean error){
        if(!stopped && id==generation) host.status(message,error);
    }
    private void connect(Analysis api,long id,String name,String override,String title,String artist,long ms,int attempt){
        if(id!=generation) return;
        try {
            String player=api.resolve(name,override);
            if(title.isEmpty()){
                report(id,api.status("waiting for music"),false);
                return;
            }
            if(player.isEmpty()){
                report(id,api.status("check speaker name or set a player ID"),true);
                retryWave(id,ms,attempt,()->connect(api,id,name,override,title,artist,ms,attempt+1));
                return;
            }
            load(api,id,player,title,artist,ms,0);
        } catch(Exception failure){
            if(transientError(id,failure))
                retryWave(id,ms,attempt,()->connect(api,id,name,override,title,artist,ms,attempt+1));
        }
    }
    private boolean transientError(long id,Exception failure){
        if(failure instanceof KioskMusic.Failure){
            KioskMusic.Failure error=(KioskMusic.Failure)failure;
            report(id,error.hint()+" · standard timeline",false);
            return Arrays.asList("timeout","unreachable","connection_lost").contains(error.code);
        }
        if(failure instanceof Analysis.AccessDenied){
            report(id,"Music Assistant denied access · check token and permissions",true);
            return false;
        }
        if(failure instanceof Analysis.WrongServer || failure instanceof org.json.JSONException){
            report(id,"Check the Music Assistant server address",true);
            return false;
        }
        report(id,"Music Assistant unavailable · check network and certificate",true);
        return true;
    }
    private synchronized void loadHome(long id,String entity,String title,String artist,long ms,int attempt){
        if(stopped || id!=generation) return;
        Map<String,Object> message=new HashMap<>();
        message.put("type","call_service");
        message.put("domain","ks_stream_player");
        message.put("service","get_waveform");
        message.put("service_data",Collections.singletonMap("entity_id",entity));
        message.put("return_response",true);
        host.haCall(message,(ok,data,error)->{
            synchronized(Stream.this){
                if(stopped || id!=generation) return;
                if(!ok && data instanceof Map && "service_not_found".equals(((Map<?,?>)data).get("code"))
                        && text(settings,"waveformEntity").isEmpty()){
                    bridgeRetryAt=System.nanoTime()+TimeUnit.MINUTES.toNanos(10);
                    host.status("Timeline ready. Optional waveform bridge not installed.",false);
                    return;
                }
                Object response=ok && data instanceof Map ? ((Map<?,?>)data).get("response") : null;
                if(response instanceof Map){
                    Map<?,?> track=(Map<?,?>)response;
                    List<Integer> points=Signal.match(track,title,artist,ms);
                    if(!points.isEmpty()){
                        publish(id,"points",points);
                        host.status("Home Assistant waveform loaded",false);
                        return;
                    }
                }
                boolean empty=response instanceof Map && ((Map<?,?>)response).get("bins") instanceof List
                    && ((List<?>)((Map<?,?>)response).get("bins")).isEmpty();
                host.status(!ok ? "Check Home Assistant waveform action" :
                    (empty ? "No analysis available yet" : "No matching waveform"),!ok);
                retryWave(id,ms,attempt,()->loadHome(id,entity,title,artist,ms,attempt+1));
            }
        });
    }
    private void load(Analysis api,long id,String player,String title,String artist,long ms,int attempt){
        if(id!=generation) return;
        try {
            List<Integer> points=api.fetch(player,title,artist,ms,()->!stopped && id==generation);
            if(!points.isEmpty()){
                publish(id,"points",points);
                report(id,api.status("waveform loaded"),false);
                return;
            }
            report(id,api.status("no matching waveform yet"),false);
        } catch(Exception failure){if(!transientError(id,failure)) return;}
        retryWave(id,ms,attempt,()->load(api,id,player,title,artist,ms,attempt+1));
    }
    private synchronized void retryWave(long id,long ms,int attempt,Runnable task){
        if(stopped || id!=generation || !playing) return;
        int delay=Signal.retrySeconds(attempt,ms);
        if(delay<0) return;
        retry=workers.schedule(()->{
            synchronized(Stream.this){
                if(stopped || id!=generation || !playing) return;
            }
            task.run();
        },delay,TimeUnit.SECONDS);
    }
    private synchronized void artwork(long id,int attempt){
        if(id!=generation || stopped) return;
        host.executeCommand("getPlayerArtwork",Collections.emptyMap(),(ok,data,error)->{
            if(stopped || id!=generation) return;
            String encoded=ok && data instanceof Map?text((Map<?,?>)data,"data"):"";
            synchronized(Stream.this){
                if(stopped || id!=generation) return;
                images.execute(()->{
                    if(id!=generation) return;
                    try{
                        if(encoded.length()>4194304) throw new IllegalArgumentException();
                        byte[] bytes=Base64.decode(encoded,Base64.DEFAULT);
                        BitmapFactory.Options opt=new BitmapFactory.Options();
                        opt.inJustDecodeBounds=true;
                        BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
                        if(opt.outWidth<=0 || opt.outHeight<=0 || Math.max(opt.outWidth,opt.outHeight)>16384)
                            throw new IllegalArgumentException();
                        opt.inJustDecodeBounds=false;
                        opt.inSampleSize=1;
                        while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>96) opt.inSampleSize*=2;
                        Bitmap art=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
                        if(art==null) throw new IllegalArgumentException();
                        int w=art.getWidth(),h=art.getHeight();
                        int[] pixels=new int[w*h];
                        art.getPixels(pixels,0,w,0,0,w,h);
                        art.recycle();
                        String[] colors=Signal.palette(pixels);
                        Map<String,Object> palette=new HashMap<>();
                        palette.put("edge",colors[0]); palette.put("mid",colors[1]); palette.put("end",colors[2]);
                        palette.put("accent",colors[3]);
                        synchronized(Stream.this){
                            if(stopped || id!=generation) return;
                            if(!palette.equals(view.get("palette"))) publish(id,"palette",palette);
                            // Kiosk can report a new title before its bitmap catches up.
                            if(attempt<2 || playing) images.schedule(()->artwork(id,attempt+1),
                                attempt==0 ? 4 : attempt==1 ? 12 : 60,TimeUnit.SECONDS);
                        }
                    }catch(RuntimeException failure){
                        if(attempt<6 && id==generation) images.schedule(()->artwork(id,attempt+1),
                            Math.min(30, 2L << attempt),TimeUnit.SECONDS);
                    }
                });
            }
        });
    }
    private String mode="";
    private int page;
    private volatile long request;
    private Panel shown;
    private ScheduledFuture<?> polling;

    private void panelData(long seq,Map<String,Object> map){
        if(stopped || seq!=request) return;
        enqueue("panel",map);
    }
    private void openPanel(String next,int number,boolean quiet){
        if(polling!=null) polling.cancel(false);
        long seq=++request;
        mode=next;
        page=number;
        if(!quiet) shown=null;
        Map<String,Object> message=new HashMap<>();
        message.put("mode",next);
        if(next.isEmpty()){
            checkTip();
            panelData(seq,message);
            return;
        }
        String url=text(settings,"server"),token=text(settings,"token");
        boolean nativeMode=Signal.nativeMusic(settings);
        if(!nativeMode && (!Signal.direct(settings) || url.isEmpty() || token.isEmpty())){
            message.put("note","Connect Music Assistant in the plugin settings");
            panelData(seq,message);
            return;
        }
        if(!quiet){
            message.put("note","Loading…");
            panelData(seq,new HashMap<>(message));
        }
        String name=text(current,"playerName"), override=text(settings,"playerId");
        String title=text(current,"title"), artist=text(current,"artist");
        Object duration=current.get("durationMs");
        long ms=duration instanceof Number?((Number)duration).longValue():0;
        boolean local=Signal.allowHttp(settings);
        workers.execute(()->{
            if(seq!=request || stopped) return;
            try {
                Panel panel=new Panel(nativeMode?nativeApi():new Analysis(url,token,local),next,number);
                panel.load(name,override,title,artist,ms,()->seq==request && !stopped);
                synchronized(Stream.this){
                    if(seq!=request || stopped) return;
                    if(shown==null || !shown.data.equals(panel.data)) panelData(seq,panel.data);
                    shown=panel;
                    if("queue".equals(mode)) polling=workers.schedule(()->{
                        synchronized(Stream.this){
                            if(seq==request && !stopped) openPanel(mode,page,true);
                        }
                    },15,TimeUnit.SECONDS);
                }
            }catch(Exception failure){
                synchronized(Stream.this){
                    if(seq!=request || stopped) return;
                    shown=null;
                    message.put("note",failure instanceof Analysis.HttpBlocked ? "HTTP blocked. Check Connection in settings." :
                        failure instanceof KioskMusic.Failure ? ((KioskMusic.Failure)failure).hint() :
                        failure instanceof Analysis.AccessDenied ?
                        "Check Music Assistant permissions" : "Couldn’t load "+next+". Tap to retry.");
                    panelData(seq,message);
                }
            }
        });
    }
    @Override public synchronized void execute(String command,Map<String,Object> args){
        if(stopped || current==null) return;
        if("cover".equals(command)){openPanel("",0,false);return;}
        if(!Boolean.TRUE.equals(current.get("active"))) return;
        if("queue".equals(command) || "lyrics".equals(command)){
            openPanel(command.equals(mode)?"":command,0,false);
        }else if("retry".equals(command) && !mode.isEmpty()) openPanel(mode,page,false);
        else if(shown!=null && ("prevpage".equals(command)||"nextpage".equals(command))){
            boolean next="nextpage".equals(command);
            if(Boolean.TRUE.equals(shown.data.get(next?"next":"prev"))) openPanel(mode,page+(next?1:-1),false);
        }else if(shown!=null && "queue".equals(mode) && "choose".equals(command)){
            Panel panel=shown;
            int row=panel.selection(args.get("args"));
            if(row<0) return;
            shown=null;
            if(polling!=null) polling.cancel(false);
            long seq=++request;
            workers.execute(()->{
                boolean success=false;
                try{if(request==seq && !stopped) success=panel.play(row,()->request==seq && !stopped);}
                catch(Exception ignored){}
                synchronized(Stream.this){
                    if(stopped || request!=seq) return;
                    if(success) openPanel("",0,false);
                    else{
                        Map<String,Object> error=new HashMap<>();
                        error.put("mode","queue");
                        error.put("note","Couldn’t play that track. Tap to refresh.");
                        panelData(seq,error);
                    }
                }
            });
        }
    }
    @Override public synchronized void stop(){stopped=true;generation++;request++;timers.shutdownNow();images.shutdownNow();workers.shutdownNow();}
}
