package stream;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

public class AnalysisTest {
    static volatile boolean radio;
    static volatile int code=200;
    static volatile String list, bins="[0,0.8,0.4]";
    static final String one="{\"display_name\":\"Room\",\"player_id\":\"a\"}";
    static final List<String> calls=Collections.synchronizedList(new ArrayList<>());
    public static void main(String[] args) throws Exception {
        // Local HTTP server, no real network credentials or external requests.
        var http=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        var loopback=new URL("http://127.0.0.1:"+http.getAddress().getPort()+"/api");
        URL.setURLStreamHandlerFactory(protocol->!"http".equals(protocol)?null:new URLStreamHandler(){
            protected URLConnection openConnection(URL u) throws java.io.IOException {
                assert u.getHost().equals("192.168.1.5") && u.getPath().equals("/api");
                return loopback.openConnection(Proxy.NO_PROXY);
            }
        });
        http.createContext("/api",exchange->{
            try(exchange){
                assert "Bearer fixture".equals(exchange.getRequestHeaders().getFirst("Authorization"));
                var body=new JSONObject(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
                var cmd=body.getString("command");
                calls.add(cmd);
                String response=switch(cmd){
                    case "players/all" -> list;
                    case "player_queues/get_active_queue" -> """
                        {"queue_id":"q","current_index":0,"current_item":{"queue_item_id":"now","duration":180,"media_item":{"media_type":"track","name":"Song","version":"Remastered 2012","artists":[{"name":"Band"}]},
                        "streamdetails":{"provider":"library","item_id":"123"}}}
                        """;
                    case "player_queues/items" -> """
                        [{"queue_item_id":"next","name":"Later"}]
                        """;
                    case "player_queues/play_index" -> {
                        assert body.getJSONObject("args").getString("index").equals("next");
                        yield "null";
                    }
                    case "metadata/get_track_lyrics" -> """
                        [null,"[00:12.20]Demo"]
                        """;
                    case "audio_analysis/wave_form" -> bins;
                    default -> throw new AssertionError(cmd);
                };
                if(radio) response=response.replace("\"track\"","\"radio\"");
                byte[] bytes=response.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(code,bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        http.start();
        try {
            for(boolean optIn:List.of(false,true)){
                assert Analysis.endpointFor("music.example.org:8095",optIn).toString().equals("https://music.example.org:8095/api");
                assert Analysis.endpointFor("192.168.1.5:8095/api/",optIn).getProtocol().equals("https");
                assert Analysis.endpointFor("https://music.example.org/sub/",optIn).getPath().equals("/sub/api");
                assert new Analysis("music.example.org","fixture",optIn).status("ready").contains("HTTPS");
            }
            try { new Analysis("http://192.168.1.5","fixture",false); throw new AssertionError(); }
            catch(Analysis.HttpBlocked expected){}
            assert new Analysis("http://192.168.1.5","fixture",true).status("ready").contains("unencrypted HTTP");
            for(String bad:List.of("http://example.org","http://192.168.1.5.example.org","http://192.168.1.5@public.org","ftp://192.168.1.5","//example.org","https://example.org:0","https://example.org:","https://example.org/#secret","https://user@example.org","https://example.org/?q=1","http://127.0.0.1")){
                try { new Analysis(bad,"fixture",true); throw new AssertionError(); }
                catch(Exception expected){}
            }
            var api=new Analysis("http://192.168.1.5/api/","fixture",true);
            String players="["+one+"]";
            String wrapped="{\"result\":"+players+"}";
            for(String valid:List.of(players,wrapped)){
                list=valid+" \t\r\n";
                assert api.resolve("Room","").equals("a");
            }
            for(String bad:List.of(wrapped+"{}",players+" garbage",players+"\0extra",players+"/*comment*/")){
                list=bad;
                try { api.resolve("Room",""); throw new AssertionError("Accepted trailing data"); }
                catch(org.json.JSONException expected){}
                list=players;
                assert api.resolve("Room","").equals("a");
            }
            list="["+one+"]";
            assert api.resolve("Room","").equals("a");
            assert api.resolve("Other","").isEmpty();
            list="["+one+","+one.replace("\"a\"","\"b\"")+"]";
            assert api.resolve("Room","").isEmpty();
            assert api.resolve("Room","b").equals("b");
            assert api.fetch("a","Other","Band",180000,()->true).isEmpty();
            assert api.fetch("a","Song (Live)","Band",180000,()->true).isEmpty();
            assert api.fetch("a","Song (Remastered 2012)","Other",180000,()->true).isEmpty();
            assert api.fetch("a","Song (Remastered 2012)","Band",190000,()->true).isEmpty();
            int checkpoint=calls.size();
            assert api.fetch("a","Song","Band",180000,()->calls.size()==checkpoint).isEmpty();
            assert calls.size()==checkpoint+1;
            assert !calls.contains("audio_analysis/wave_form");
            radio=true;
            for(String mode:List.of("queue","lyrics")){
                Panel live=new Panel(api,mode,0);
                live.load("Room","a","Song","Band",0,()->true);
                assert live.data.get("note").toString().contains("live radio");
                assert live.ids.isEmpty();
            }
            radio=false;
            assert !api.fetch("a","Song (Remastered 2012)","Band",180000,()->true).isEmpty();
            assert !api.fetch("a","Song","Band",180000,()->true).isEmpty();
            Panel queue=new Panel(api,"queue",0);
            queue.load("Room","a","Song","Band",0,()->true);
            assert queue.ids.equals(List.of("next"));
            assert !queue.play(1,()->true);
            int before=calls.size();
            assert !queue.play(0,()->false);
            assert calls.size()==before+1 && !calls.contains("player_queues/play_index");
            assert queue.play(0,()->true);
            queue.current="changed";
            assert !queue.play(0,()->true);
            assert Collections.frequency(calls,"player_queues/play_index")==1;
            Panel words=new Panel(api,"lyrics",0);
            words.load("Room","a","Song (Remastered 2012)","Band",0,()->true);
            assert words.data.get("times").equals(List.of(12.2));
            assert words.data.get("lines").equals(List.of("Demo"));
            Panel plain=new Panel(api,"lyrics",1);
            plain.lyrics("a\nb\nc\nd","");
            assert plain.data.get("lines").equals(List.of("d"));
            assert !plain.data.containsKey("times");
            Panel fallback=new Panel(api,"lyrics",0);
            fallback.lyrics("Plain","[ar:Band]");
            assert fallback.data.get("lines").equals(List.of("Plain"));
            fallback.lyrics("x".repeat(5000),"");
            assert ((List<?>)fallback.data.get("lines")).size()==3;
            assert fallback.data.get("next").equals(true);
            Panel wrong=new Panel(api,"queue",0);
            wrong.load("Room","a","Song","Other Band",180000,()->true);
            assert wrong.ids.isEmpty();
            wrong.load("Room","a","Song","Band",190000,()->true);
            assert wrong.ids.isEmpty();
            bins="null";
            assert api.fetch("a","Song","Band",180000,()->true).isEmpty();
            for(int denied:List.of(401,403)){
                code=denied;
                try { api.resolve("Room",""); throw new AssertionError(); }
                catch(Analysis.AccessDenied expected){}
            }
            code=302;
            try { api.resolve("Room",""); throw new AssertionError(); }
            catch(Analysis.WrongServer expected){}
        } finally {http.stop(0);}
    }
}
