package stream;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import java.util.*;
import java.util.concurrent.*;
import me.jxl.kiosk.plugins.*;

public final class Stream implements KioskPlugin {
    private PluginHost host;
    private final ScheduledExecutorService workers=Executors.newScheduledThreadPool(2);
    private Map<String,Object> settings, current;
    private final Map<String,Object> view=new HashMap<>();
    private String identity="", localId="";
    private volatile long generation;
    private boolean stopped;
    private int events;

    @Override public synchronized void start(PluginHost h, Map<String,Object> config) {
        host=h;
        settings=new HashMap<>(config);
        host.subscribe("player.state");
        host.subscribe("sendspin.player");
        int initial=events;
        host.executeCommand("getNowPlaying",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if (ok && events==initial && data instanceof Map) update((Map<?,?>)data);
            }
        });
        host.executeCommand("getSendspinPlayer",Collections.emptyMap(),(ok,data,error)->{
            synchronized(Stream.this){
                if(ok && data instanceof Map && localId.isEmpty()) local((Map<?,?>)data);
            }
        });
    }

    private static String text(Map<?,?> map,String key){
        Object value=map.get(key);
        return value instanceof String ? ((String)value).trim() : "";
    }
    private void local(Map<?,?> data){
        String id=text(data,"maPlayerId");
        if(!id.equals(localId)){
            localId=id;
            if(current!=null && text(settings,"playerId").isEmpty()) refresh();
        }
    }
    @Override public synchronized void configure(Map<String,Object> config){
        if(!config.equals(settings)){
            settings=new HashMap<>(config);
            if(current!=null) refresh();
        }
    }
    @Override public synchronized void onEvent(String event,Map<String,Object> data){
        if(event.equals("ks.player.state")) {events++; update(data);}
        if(event.equals("ks.sendspin.player")) local(data);
    }
    private void update(Map<?,?> data){
        if(stopped) return;
        current=new HashMap<>();
        for(String key:new String[]{"active","playerName","title","artist","album","durationMs","artwork"})
            current.put(key,data.get(key));
        String id=Arrays.asList(current.get("active"),current.get("playerName"),current.get("title"),
            current.get("artist"),current.get("album"),current.get("durationMs"),current.get("artwork")).toString();
        if(!id.equals(identity)){ identity=id; refresh(); }
    }
    private synchronized void publish(long id,String key,Object value){
        if(stopped || id!=generation) return;
        view.put(key,value);
        host.publishCardData("stream",new HashMap<>(view));
    }
    private void refresh(){
        if(stopped) return;
        long id=++generation;
        view.clear();
        String title=text(current,"title"), artist=text(current,"artist");
        publish(id,"title",title);
        if(!Boolean.TRUE.equals(current.get("active"))) return;
        if(Boolean.TRUE.equals(current.get("artwork"))) artwork(id,0);
        String url=text(settings,"server"), token=text(settings,"token");
        String player=text(settings,"playerId").isEmpty()?localId:text(settings,"playerId");
        Object duration=current.get("durationMs");
        long ms=duration instanceof Number?((Number)duration).longValue():0;
        if(url.isEmpty() || token.isEmpty() || player.isEmpty() || title.isEmpty()) return;
        boolean localHttp=Boolean.TRUE.equals(settings.get("localHttp"));
        workers.execute(()->{
            try {
                Analysis api=new Analysis(url,token,localHttp);
                load(api,id,player,title,artist,ms,0);
            } catch(Exception invalid){ publish(id,"status","Check HTTPS address"); }
        });
    }
    private void load(Analysis api,long id,String player,String title,String artist,long ms,int attempt){
        if(id!=generation) return;
        try {
            List<Integer> points=api.fetch(player,title,artist,ms);
            if(!points.isEmpty()){publish(id,"points",points);return;}
        } catch(Exception failure){publish(id,"status","Analysis unavailable");}
        if(attempt<2 && id==generation)
            workers.schedule(()->load(api,id,player,title,artist,ms,attempt+1),attempt==0?4:30,TimeUnit.SECONDS);
    }
    private synchronized void artwork(long id,int attempt){
        if(id!=generation || stopped) return;
        host.executeCommand("getPlayerArtwork",Collections.emptyMap(),(ok,data,error)->{
            if(id!=generation) return;
            String encoded=ok && data instanceof Map?text((Map<?,?>)data,"data"):"";
            workers.execute(()->{
                if(id!=generation) return;
                try{
                    byte[] bytes=Base64.decode(encoded,Base64.DEFAULT);
                    BitmapFactory.Options opt=new BitmapFactory.Options();
                    opt.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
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
                    publish(id,"palette",palette);
                }catch(RuntimeException failure){
                    if(attempt<2 && id==generation) workers.schedule(()->artwork(id,attempt+1),2,TimeUnit.SECONDS);
                }
            });
        });
    }
    @Override public void execute(String command,Map<String,Object> args){}
    @Override public synchronized void stop(){stopped=true;generation++;workers.shutdownNow();}
}
