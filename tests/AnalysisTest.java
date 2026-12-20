package stream;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

public class AnalysisTest {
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
                        {"current_item":{"duration":180,"media_item":{"media_type":"track","name":"Song","artists":[{"name":"Band"}]},
                        "streamdetails":{"provider":"library","item_id":"123"}}}
                        """;
                    case "audio_analysis/wave_form" -> bins;
                    default -> throw new AssertionError(cmd);
                };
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
            list="["+one+"]";
            assert api.resolve("Room","").equals("a");
            assert api.resolve("Other","").isEmpty();
            list="["+one+","+one.replace("\"a\"","\"b\"")+"]";
            assert api.resolve("Room","").isEmpty();
            assert api.resolve("Room","b").equals("b");
            assert api.fetch("a","Other","Band",180000).isEmpty();
            assert !calls.contains("audio_analysis/wave_form");
            assert !api.fetch("a","Song","Band",180000).isEmpty();
            bins="null";
            assert api.fetch("a","Song","Band",180000).isEmpty();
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
