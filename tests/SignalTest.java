package stream;
import java.util.*;
public class SignalTest {
    public static void main(String[] args) {
        assert !Signal.credit("Kate Bush","Bush");
        assert !Signal.credit("Bush","");
        assert Signal.credit("Bush feat. Guest","Bush");
        assert Signal.credit("Earth, Wind & Fire","Earth, Wind & Fire");
        assert !Signal.allowHttp(Map.of("connection","Automatic","localHttp",true));
        assert !Signal.allowHttp(Map.of("connection","Kiosk Satellite","localHttp",true));
        assert !Signal.allowHttp(Map.of("connection","Direct Music Assistant","localHttp",false));
        assert Signal.allowHttp(Map.of("connection","Direct Music Assistant","localHttp",true));
        assert Signal.cleanup(Map.of("connection","Kiosk Satellite","token","saved")).isEmpty();
        assert Signal.cleanup(Map.of("connection","Direct Music Assistant","forgetDirect",true)).size()==1;
        var migrated=new HashMap<String,Object>(Map.of("connection","Kiosk Satellite","forgetDirect",true,
            "token","saved","server","host","localHttp",true,"playerId","p"));
        migrated.putAll(Signal.cleanup(migrated));
        assert migrated.get("token").equals("") && migrated.get("server").equals("");
        assert migrated.get("localHttp").equals(false) && migrated.get("playerId").equals("p");
        assert Signal.cleanup(migrated).isEmpty() && Signal.nativeMusic(migrated);
        var choice=Speaker.parse(Map.of("result",List.of("media_player.den","group")));
        assert choice.entity.equals("media_player.den") && choice.queue.equals("group");
        assert Speaker.parse(Map.of("result",List.of())).entity.isEmpty();
        assert Speaker.parse(Map.of("result",List.of("light.den","group"))).entity.isEmpty();
        assert Speaker.parse(null).entity.isEmpty();
        String hostile="TV {{ 1 + 2 }}";
        assert !Speaker.request(hostile).get("template").toString().contains(hostile);
        assert Speaker.request(hostile).get("variables").equals(Map.of("speaker_name",hostile));
        var a=Map.of("entity","media_player.office");
        var b=Map.of("entity","media_player.den");
        for(var rows:List.of(List.of(a),List.of(a,a),List.of(Map.of(),a)))
            assert Signal.cardSpeaker(Map.of("cards",Map.of("stream",rows))).equals("media_player.office");
        for(var rows:List.of(List.of(),List.of(a,b),List.of(Map.of("entity","light.den")),List.of("bad")))
            assert Signal.cardSpeaker(Map.of("cards",Map.of("stream",rows))).isEmpty();
        assert Signal.cardSpeaker(null).isEmpty();
        assert Signal.cardSpeaker(Map.of()).isEmpty();
        assert Signal.waveformSource(Map.of(),"media_player.office").equals("media_player.office");
        var direct=Map.of("server","https://example.org","token","test");
        assert Signal.direct(direct);
        assert !Signal.direct(Map.of("server","https://example.org"));
        assert !Signal.direct(Map.of("token","test"));
        assert Signal.waveformSource(direct,"media_player.office").isEmpty();
        assert Signal.waveformSource(Map.of("waveforms",false),"media_player.office").isEmpty();
        assert Signal.direct(Map.of("connection","Direct Music Assistant","waveformEntity","media_player.den"));
        assert !Signal.direct(Map.of("connection","Home Assistant bridge","server","x","token","y"));
        assert !Signal.direct(Map.of("waveformEntity","media_player.den","server","x","token","y"));
        assert Signal.waveformSource(Map.of("waveformEntity","media_player.den"),"media_player.office").equals("media_player.den");
        assert Signal.retrySeconds(0,1193000)==4;
        assert Signal.retrySeconds(1,1193000)==10;
        assert Signal.retrySeconds(2,1193000)==10;
        assert Signal.retrySeconds(30,203000)==10;
        assert Signal.retrySeconds(31,1193000)==30;
        assert Signal.retrySeconds(1,0)==15;
        assert Signal.retrySeconds(2,0)==-1;
        assert Signal.privateHost("192.168.1.5");
        assert !Signal.privateHost("192.168.1.5.example.com");
        assert !Signal.privateHost("172.32.1.5");
        assert !Signal.privateHost("10.0.0.256");
        Map<String,Object> track=new HashMap<>();
        track.put("title","Song"); track.put("artist","Band"); track.put("duration",180);
        track.put("bins",Arrays.asList(0,0.8,0.4));
        assert Signal.match(track,"Song","Band",180000).size()==12;
        assert Signal.match(track,"Other","Band",180000).isEmpty();
        assert Signal.match(track,"Song","Someone",180000).isEmpty();
        assert Signal.match(track,"Song","Band",170000).isEmpty();
        assert Signal.palette(new int[]{0xffff5500})[3].equals("#FF8447");
        assert Signal.palette(new int[]{0xff0000ff})[3].equals("#4747FF");
        assert Signal.palette(new int[0])[3].equals("#BEB9E1");
        double[] bins=new double[1800];
        assert Signal.envelope(bins).isEmpty();
        bins[900]=1;
        List<Integer> points=Signal.envelope(bins);
        assert points.size()==960 && points.get(241)==3 && points.get(239)==40;
        for(int i=0;i<480;i+=2){
            assert points.get(i).equals(points.get(958-i));
            assert points.get(i+1)+points.get(959-i)==80;
        }
        bins[0]=Double.NaN;
        assert Signal.envelope(bins).isEmpty();
        assert !Arrays.equals(Signal.palette(new int[]{0xffff5500}),Signal.palette(new int[]{0xff1155ff}));
        assert Arrays.equals(Signal.palette(new int[]{0xffffffff,0xffff5500}),Signal.palette(new int[]{0xffff5500}));
    }
}
