package stream;

import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class Analysis {
    private final URL endpoint;
    private final String token;

    Analysis(String base, String token, boolean localHttp) throws Exception {
        endpoint = new URL(base.replaceAll("/+$","") + "/api");
        boolean privateHttp = localHttp && "http".equals(endpoint.getProtocol())
            && Signal.privateHost(endpoint.getHost());
        if ((!privateHttp && !"https".equals(endpoint.getProtocol())) || endpoint.getUserInfo()!=null ||
            endpoint.getQuery()!=null || endpoint.getRef()!=null || endpoint.getHost().isEmpty())
            throw new IOException("Use the HTTPS Music Assistant base URL");
        this.token=token;
    }

    private Object call(String command, JSONObject args) throws Exception {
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
            if (c.getResponseCode()!=200) throw new IOException("Music Assistant HTTP "+c.getResponseCode());
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try (InputStream in=c.getInputStream()) {
                byte[] block=new byte[8192];
                for (int n; (n=in.read(block))!=-1;) {
                    if (bytes.size()+n>524288) throw new IOException("Large response");
                    bytes.write(block,0,n);
                }
            }
            Object value=new JSONTokener(bytes.toString("UTF-8")).nextValue();
            if (value instanceof JSONObject && ((JSONObject)value).has("result"))
                return ((JSONObject)value).get("result");
            return value;
        } finally { c.disconnect(); }
    }

    List<Integer> fetch(String player, String title, String artist, long durationMs) throws Exception {
        Object queue=call("player_queues/get_active_queue",new JSONObject().put("player_id",player));
        if (!(queue instanceof JSONObject)) return Collections.emptyList();
        JSONObject item=((JSONObject)queue).optJSONObject("current_item");
        if (item==null) return Collections.emptyList();
        JSONObject track=item.optJSONObject("media_item"), details=item.optJSONObject("streamdetails");
        if (track==null || details==null || !"track".equals(track.optString("media_type"))
            || !title.equalsIgnoreCase(track.optString("name"))) return Collections.emptyList();
        JSONArray artists=track.optJSONArray("artists");
        if (!artist.isEmpty() && artists!=null && artists.length()>0) {
            String first=artists.getJSONObject(0).getString("name");
            if (!artist.toLowerCase(Locale.ROOT).contains(first.toLowerCase(Locale.ROOT))) return Collections.emptyList();
        }
        double duration=item.optDouble("duration",0);
        if (duration>0 && durationMs>0 && Math.abs(duration*1000-durationMs)>3000) return Collections.emptyList();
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
