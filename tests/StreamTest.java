package stream;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import me.jxl.kiosk.plugins.PluginHost;
import me.jxl.kiosk.plugins.OverlaySpec;
import me.jxl.kiosk.plugins.OverlayFactory;

// Run the plugin against the real SDK interface without a device or server.
public class StreamTest implements PluginHost {
    final Map<String,Map<String,Object>> cards=new ConcurrentHashMap<>();
    final Set<String> subscriptions=new HashSet<>();
    volatile int starts, clears, reads, follows, unfollows;
    OverlaySpec last;
    volatile boolean shortcut;
    public void showOverlay(String key,OverlaySpec spec,OverlayFactory factory){
        assert key.equals("music") && spec.layer().equals(OverlaySpec.LAYER_DASHBOARD);
        last=spec;
        shortcut=true;
    }
    public void hideOverlay(String key){assert key.equals("music");shortcut=false;}
    CommandCallback startup;
    String directory;
    public String dataDirectory(){return directory;}
    static final Map<String,Object> playing=Map.of("active",true,"playing",true,
        "title","Song","playerName","Room","artist","Band");
    static Map<String,Object> user(String id,boolean media){
        return Map.of("id",id,"role",Map.of("permissions",Map.of("media",media)));
    }
    public void showWindow(String a,String b,String c){}
    public void hideWindow(){}
    public void log(String s){}
    public void status(String msg,boolean error){}
    public void subscribe(String key){subscriptions.add(key);}
    public void haSubscribe(String key,Map<String,Object> msg,CommandCallback cb){follows++;}
    public void haUnsubscribe(String key){unfollows++;}
    public void publishCardData(String key,Map<String,Object> data){cards.put(key,data);}
    public void executeCommand(String cmd,Map<String,Object> args,CommandCallback cb){
        switch(cmd){
            case "getActiveUser": startup=cb; return;
            case "getNowPlaying": reads++; cb.onResult(true,playing,null); return;
            case "startScreensaver": cb.onResult(++starts>1,null,null); return;
            case "clearScreensaverMode": cb.onResult(++clears>1,null,null); return;
            case "getCardState": cb.onResult(true,Map.of("shown",1),null);return;
            case "getScreensaverAppearance": cb.onResult(true,Map.of("view","clock"),null);return;
            case "getCardSettings":
                cb.onResult(true,Map.of("cards",Map.of("stream",List.of(Map.of("bleed",true)))),null);
                return;
            case "setScreensaverMode": case "getDeviceInfo":
                cb.onResult(true,Map.of(),null);return;
            default: throw new AssertionError(cmd);
        }
    }
    static void await(BooleanSupplier ready) throws Exception {
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
        while(!ready.getAsBoolean()){
            if(System.nanoTime()>deadline) throw new AssertionError("Timed out waiting for plugin");
            Thread.sleep(20);
        }
    }
    public static void main(String[] args) throws Exception {
        var host=new StreamTest();
        var dir=java.nio.file.Files.createTempDirectory("stream-tip");
        host.directory=dir.toString();
        var bubble=new Bubble(host,Runnable::run,()->{});
        bubble.track(Map.of("positionMs",1000,"durationMs",10000,"playing",true),true,100);
        assert bubble.progress(4100)==.5f;
        bubble.track(Map.of("positionMs",2000,"playing",true),false,4200);
        assert bubble.progress(4200)==.2f && bubble.progress(20000)==1;
        bubble.track(playing,true,21000);
        assert bubble.progress(22000)<0;
        assert Bubble.shift(.5f,200,-120)==0 && Bubble.shift(.5f,200,120)==200;
        bubble.measure(Map.of("screenDensity",2,"screenWidth",1176,"screenHeight",776));
        bubble.show(true);
        assert host.last.offsetX()==0 && host.last.offsetY()==0;
        bubble.drop(125,400);
        assert host.last.offsetX()==-375 && host.last.offsetY()==0;
        bubble.show(false);
        bubble=new Bubble(host,Runnable::run,()->{});
        bubble.measure(Map.of("screenDensity",1,"screenWidth",388,"screenHeight",588));
        bubble.show(true);
        assert host.last.offsetX()==-225 && host.last.offsetY()==0;
        bubble.show(false);
        var saved=dir.resolve("shortcut-position");
        java.nio.file.Files.write(saved,new byte[]{1,2,3});
        bubble=new Bubble(host,Runnable::run,()->{});
        bubble.measure(Map.of("screenDensity",1,"screenWidth",388,"screenHeight",588));
        bubble.show(true);
        assert host.last.offsetX()==0 && host.last.offsetY()==0;
        bubble.show(false);
        java.nio.file.Files.delete(saved);
        var plugin=new Stream();
        try {
            plugin.start(host,Map.of("connection","Home Assistant bridge","musicScreen",true,"waveforms",false));
            assert host.subscriptions.contains("user.state");
            plugin.onEvent("ks.user.state",user("one",true));
            host.startup.onResult(true,user("stale",false),null);
            await(()->host.starts==2);
            assert host.clears==2 && host.reads==1;
            plugin.onEvent("ks.player.state",playing);
            assert host.starts==2;
            assert !host.shortcut;
            plugin.configure(Map.of("connection","Home Assistant bridge","musicScreen",true,"waveforms",false,"floatingShortcut",true));
            assert host.shortcut;
            plugin.reopen();
            assert host.starts==3;
            assert !host.cards.containsKey("tip");
            plugin.onEvent("ks.screensaver.view",Map.of("view","native_dashboard"));
            await(()->Boolean.TRUE.equals(host.cards.getOrDefault("tip",Map.of()).get("show")));
            await(()->Boolean.TRUE.equals(host.cards.get("tip").get("fade")));
            await(()->Boolean.FALSE.equals(host.cards.get("tip").get("show")));
            assert java.nio.file.Files.exists(dir.resolve("cover-dismissal-seen"));
            plugin.execute("queue",Map.of());
            await(()->"queue".equals(host.cards.get("panel").get("mode")));
            plugin.onEvent("ks.user.state",user("two",true));
            await(()->"".equals(host.cards.get("panel").get("mode")));
            assert host.follows==2 && host.unfollows==1;
            plugin.onEvent("ks.user.state",user("guest",false));
            plugin.onEvent("ks.player.state",playing);
            plugin.execute("lyrics",Map.of());
            await(()->host.cards.get("stream").isEmpty());
            assert !host.shortcut;
            plugin.reopen();
            assert host.starts==3;
            assert host.reads==2 && host.clears==3 && host.unfollows==2;
            assert "".equals(host.cards.get("panel").get("mode"));
        } finally {plugin.stop();}
        var restart=new Stream();
        host.subscriptions.clear();
        try {
            restart.start(host,Map.of());
            assert !host.subscriptions.contains("screensaver.view");
        } finally {
            restart.stop();
            java.nio.file.Files.delete(dir.resolve("cover-dismissal-seen"));
            java.nio.file.Files.delete(dir);
        }
    }
}
