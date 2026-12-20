package stream;
import java.util.*;

public class KioskMusicTest {
    public static void main(String[] args) throws Exception {
        assert Signal.nativeMusic(Map.of());
        assert Signal.nativeMusic(Map.of("connection","Automatic"));
        var saved=Map.of("server","host","token","saved","connection","Kiosk Satellite");
        assert Signal.nativeMusic(saved) && !Signal.direct(saved);
        assert !Signal.nativeMusic(Map.of("connection","Home Assistant bridge"));
        assert !Signal.nativeMusic(Map.of("waveformEntity","media_player.room"));
        assert !Signal.nativeMusic(Map.of("server","host","token","saved"));
        var track=Map.of("media_type","track","name","Song","version","Remastered 2012",
                         "artists",List.of(Map.of("name","Band")));
        var item=Map.of("media_item",track,"queue_item_id","now","duration",200,
                        "streamdetails",Map.of("provider","local","item_id","test.flac"));
        List<String> jumps=new ArrayList<>();
        var sameRoom=new java.util.concurrent.atomic.AtomicBoolean(true);
        var transferDuringLookup=new java.util.concurrent.atomic.AtomicBoolean(false);
        Analysis api=new Analysis(new KioskMusic((command,params,cb)->{
            Object value;
            switch(command){
                case "players/all": value=List.of(Map.of("player_id","p","display_name","Room"));break;
                case "player_queues/get_active_queue":
                    if(transferDuringLookup.getAndSet(false)) sameRoom.set(false);
                    value=Map.of("queue_id","q","current_index",0,"current_item",item);break;
                case "player_queues/items": {
                    int start=(int)params.get("offset");
                    List<Object> rows=new ArrayList<>();
                    for(int i=start;i<start+(int)params.get("limit") && i<=55;i++)
                        rows.add(Map.of("queue_item_id","item"+i,"name","Song","available",i!=3));
                    value=rows;break;
                }
                case "player_queues/play_index":
                    assert params.equals(Map.of("queue_id","q","index","item55"));
                    jumps.add(command);value=null;break;
                case "metadata/get_track_lyrics":
                    assert params.get("track").equals(track);
                    value=Arrays.asList(null,"[00:03.50]Demo");break;
                case "audio_analysis/wave_form":
                    assert params.equals(Map.of("item_id","test.flac","provider_instance_id_or_domain","local"));
                    value=Collections.nCopies(1800,0.5);break;
                default:throw new AssertionError(command);
            }
            cb.done(true,value,null);
        }));
        String title="Song (Remastered 2012)";
        assert api.fetch("p",title,"Band",200000,()->true).size()==240*4;
        Panel queue=new Panel(api,"queue",0);
        queue.load("Room","",title,"Band",0,()->true);
        assert queue.ids.size()==55 && queue.selection(List.of("stale"))==-1;
        assert queue.selection(List.of(""))==-1 && queue.selection(null)==-1;
        assert !queue.play(2,()->true) && jumps.isEmpty();
        int selected=queue.selection(List.of(queue.keys.get(54)));
        transferDuringLookup.set(true);
        assert !queue.play(selected,sameRoom::get) && !sameRoom.get() && jumps.isEmpty();
        assert selected==54 && queue.play(selected,()->true) && jumps.size()==1;
        Panel lyrics=new Panel(api,"lyrics",0);
        lyrics.load("Room","",title,"Band",0,()->true);
        assert lyrics.data.get("times").equals(List.of(3.5));
        for(String code:List.of("not_allowed","not_configured","auth_invalid","timeout","22","missing")){
            Analysis legacy=new Analysis(new KioskMusic((cmd,params,cb)->{
                if(cmd.endsWith("get_active_queue")) cb.done(true,Map.of("current_item",item),null);
                else if(code.equals("missing")) cb.done(true,null,null);
                else cb.done(false,Map.of("code",code),code+": private details");
            }));
            try {
                assert legacy.fetch("p",title,"Band",200000,()->true).isEmpty();
                assert code.equals("missing");
            } catch(KioskMusic.Failure e){assert code.equals(e.code) && !e.hint().contains("private");}
        }
    }
}
