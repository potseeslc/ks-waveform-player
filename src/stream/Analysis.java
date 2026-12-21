package stream;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import org.json.*;

final class Analysis {
    static final class AccessDenied extends IOException {}
    static final class WrongServer extends IOException {}
    static final class HttpBlocked extends IOException {}
    private final URL endpoint;
    private final String token;

    private final KioskMusic kiosk;
    private final String nativeLabel;
    Analysis(KioskMusic kiosk){this(kiosk,"Kiosk Music Assistant");}
    Analysis(KioskMusic kiosk,String label){
        nativeLabel=label;
        this.kiosk=kiosk;
        endpoint=null;
        token=null;
    }

    Analysis(String base, String token, boolean localHttp) throws Exception {
        nativeLabel=null;
        kiosk=null;
        endpoint=endpointFor(base,localHttp);
        if(!token.matches("[!-~]+")) throw new IOException();
        this.token=token;
    }

    // The HTTP opt-in never downgrades a bare address or a failed TLS request.
    static URL endpointFor(String base,boolean localHttp) throws Exception {
        String address=base.trim();
        if(!address.contains("://")) address="https://"+address;
        URI root=new URI(address);
        if(root.getHost()==null || root.getRawUserInfo()!=null || root.getRawQuery()!=null
                || root.getRawFragment()!=null || root.getPort()>65535 || root.getPort()==0
                || root.getRawAuthority().endsWith(":")) throw new IOException();
        if("http".equalsIgnoreCase(root.getScheme())){
            if(!localHttp || !Signal.privateHost(root.getHost())) throw new HttpBlocked();
        } else if(!"https".equalsIgnoreCase(root.getScheme())) throw new IOException();
        String path=root.getRawPath().replaceAll("/+$","").replaceFirst("/api$","");
        return new URL(root.getScheme()+"://"+root.getRawAuthority()+path+"/api");
    }

    String status(String detail){
        if(kiosk!=null) return nativeLabel+" · "+detail;
        String channel="https".equals(endpoint.getProtocol()) ? "HTTPS" : "unencrypted HTTP";
        return "Direct Music Assistant · "+channel+" · "+detail;
    }

    Object call(String command, JSONObject args) throws Exception {
        if(kiosk!=null) return kiosk.call(command,args);
        HttpURLConnection c=(HttpURLConnection)endpoint.openConnection();
        try {
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(4000);
            c.setReadTimeout(7000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Authorization","Bearer "+token);
            c.setRequestProperty("Content-Type","application/json");
            byte[] body=new JSONObject().put("command",command).put("message_id","stream")
                .put("args",args).toString().getBytes("UTF-8");
            try (OutputStream out=c.getOutputStream()) { out.write(body); }
            int code=c.getResponseCode();
            if(code==401 || code==403) throw new AccessDenied();
            if(code>=300 && code<400 || code==404) throw new WrongServer();
            if(code!=200) throw new IOException();
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try (InputStream in=c.getInputStream()) {
                byte[] block=new byte[8192];
                for (int n; (n=in.read(block))!=-1;) {
                    if (bytes.size()+n>524288) throw new IOException("Large response");
                    bytes.write(block,0,n);
                }
            }
            String response=bytes.toString("UTF-8");
            // Some JSONTokener implementations treat a raw NUL as end of input.
            if(response.indexOf('\0')>=0) throw new JSONException("Invalid response");
            JSONTokener tokens=new JSONTokener(response);
            Object value=tokens.nextValue();
            while(tokens.more()){
                if(" \t\r\n".indexOf(tokens.next())<0)
                    throw new JSONException("Trailing data in response");
            }
            if (value instanceof JSONObject && ((JSONObject)value).has("result"))
                return ((JSONObject)value).get("result");
            return value;
        } finally { c.disconnect(); }
    }

    // Only use the display name when exactly one available player matches.
    String resolve(String name,String override) throws Exception {
        Object data=call("players/all",new JSONObject().put("return_unavailable",false));
        if(!(data instanceof JSONArray)) throw new WrongServer();
        JSONArray players=(JSONArray)data;
        String found="";
        for(int i=0;i<players.length();i++){
            JSONObject p=players.getJSONObject(i);
            if(!p.optBoolean("available",true)) continue;
            String id=p.optString("player_id","");
            if(id.isEmpty()) continue;
            if(!override.isEmpty()){
                if(id.equals(override)) return id;
                continue;
            }
            if(name.isEmpty() || !name.equals(p.optString("display_name",p.optString("name")))) continue;
            if(!found.isEmpty() && !id.equals(found)) return "";
            found=id;
        }
        return found;
    }

    // Kiosk may display the version that Music Assistant stores separately.
    static boolean matchesTitle(JSONObject track, String title) {
        String name=track.optString("name","").trim();
        String version=track.optString("version","").trim();
        return !name.isEmpty() && (name.equalsIgnoreCase(title)
            || (!version.isEmpty() && (name+" ("+version+")").equalsIgnoreCase(title)));
    }

    static boolean matchesItem(JSONObject item,String title,String artist,long durationMs){
        JSONObject track=item.optJSONObject("media_item");
        if(track==null || !"track".equals(track.optString("media_type")) || !matchesTitle(track,title)
                || !Signal.credit(artist,Panel.firstArtist(track))) return false;
        double duration=item.optDouble("duration",0);
        return duration<=0 || durationMs<=0 || Math.abs(duration*1000-durationMs)<=3000;
    }

    List<Integer> fetch(String player, String title, String artist, long durationMs, BooleanSupplier valid) throws Exception {
        if(!valid.getAsBoolean()) return Collections.emptyList();
        Object queue=call("player_queues/get_active_queue",new JSONObject().put("player_id",player));
        if (!(queue instanceof JSONObject)) return Collections.emptyList();
        JSONObject item=((JSONObject)queue).optJSONObject("current_item");
        if (item==null) return Collections.emptyList();
        JSONObject details=item.optJSONObject("streamdetails");
        if(details==null || !matchesItem(item,title,artist,durationMs)) return Collections.emptyList();
        // The connection or profile may have changed during the queue request.
        if(!valid.getAsBoolean()) return Collections.emptyList();
        Object raw=call("audio_analysis/wave_form",new JSONObject()
            .put("item_id",details.getString("item_id"))
            .put("provider_instance_id_or_domain",details.getString("provider")));
        if (!(raw instanceof JSONArray)) return Collections.emptyList();
        JSONArray bins=(JSONArray)raw;
        if (bins.length()>16384) return Collections.emptyList();
        double[] values=new double[bins.length()];
        for (int i=0;i<values.length;i++) values[i]=bins.getDouble(i);
        return Signal.envelope(values);
    }
}
