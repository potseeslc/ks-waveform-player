package stream;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

// Adapt the SDK's detached JSON on the plugin worker pool, never on a host callback.
final class KioskMusic {
    interface Reply { void done(boolean ok,Object data,String error); }
    interface Send { void send(String command,Map<String,Object> args,Reply reply); }
    static final class Failure extends IOException {
        final String code;
        Failure(String code){this.code=code;}
        String hint(){
            switch(code){
                case "not_allowed": return "Command unavailable · check Kiosk version and permissions";
                case "not_configured": return "Connect Music Assistant in Kiosk Media Player settings";
                case "auth_invalid": case "22": return "Check Kiosk Music Assistant permissions";
                default: return "Kiosk Music Assistant unavailable";
            }
        }
    }
    private final Send send;
    KioskMusic(Send send){this.send=send;}

    private static Object unpack(Object v) throws JSONException {
        if(v instanceof JSONObject){
            JSONObject obj=(JSONObject)v;
            Map<String,Object> out=new HashMap<>();
            for(Iterator<String> it=obj.keys();it.hasNext();){
                String key=it.next();
                out.put(key,unpack(obj.get(key)));
            }
            return out;
        }
        if(v instanceof JSONArray){
            JSONArray a=(JSONArray)v;
            List<Object> out=new ArrayList<>();
            for(int i=0;i<a.length();i++) out.add(unpack(a.get(i)));
            return out;
        }
        return v==JSONObject.NULL?null:v;
    }

    @SuppressWarnings("unchecked")
    Object call(String command,JSONObject args) throws Exception {
        CompletableFuture<Object> result=new CompletableFuture<>();
        try {
            send.send(command,(Map<String,Object>)unpack(args),(ok,data,error)->{
                if(ok) result.complete(data);
                else {
                    Object code=data instanceof Map?((Map<?,?>)data).get("code"):null;
                    result.completeExceptionally(new Failure(code==null?String.valueOf(error).split(":",2)[0]:code.toString()));
                }
            });
        } catch(UnsupportedOperationException e){throw new Failure("not_allowed");}
        try {
            Object v=result.get(27,TimeUnit.SECONDS);
            if(v instanceof Map) return new JSONObject((Map<?,?>)v);
            if(v instanceof List) return new JSONArray((List<?>)v);
            return v;
        } catch(ExecutionException e){throw (Failure)e.getCause();}
    }
}
