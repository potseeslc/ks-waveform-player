package stream;

import java.util.*;
import java.util.regex.*;
import org.json.*;

final class Panel {
    static final int ROWS=4;
    static final Pattern STAMP=Pattern.compile("\\[(\\d{1,3}):(\\d{2}(?:[.]\\d+)?)\\]");
    final Map<String,Object> data=new HashMap<>();
    final List<String> ids=new ArrayList<>();
    String queue="", current="", player="";
    final Analysis api;
    final int page;
    Panel(Analysis api,String mode,int page){
        this.api=api;
        this.page=page;
        data.put("mode",mode);
        data.put("prev",page>0);
        data.put("next",false);
    }
    void load(String name,String override,String title,String artist) throws Exception {
        player=api.resolve(name,override);
        if(player.isEmpty()){data.put("note","Check the Music Assistant player ID");return;}
        JSONObject q=active();
        JSONObject i=q.optJSONObject("current_item");
        JSONObject track=i==null?null:i.optJSONObject("media_item");
        if(i==null){data.put("note","Nothing playing");return;}
        current=i.optString("queue_item_id","");
        queue=q.getString("queue_id");
        if("queue".equals(data.get("mode"))){
            int start=q.optInt("current_index",-1)+1+page*ROWS;
            JSONArray items=(JSONArray)api.call("player_queues/items",new JSONObject()
                .put("queue_id",queue).put("limit",ROWS+1).put("offset",start));
            List<Map<String,String>> rows=new ArrayList<>();
            for(int k=0;k<Math.min(ROWS,items.length());k++){
                JSONObject entry=items.getJSONObject(k), media=entry.optJSONObject("media_item");
                String id=entry.optString("queue_item_id","");
                ids.add(entry.optBoolean("available",true)?id:"");
                Map<String,String> row=new HashMap<>();
                row.put("title",media==null?entry.optString("name"):media.optString("name"));
                row.put("artist",firstArtist(media));
                row.put("number",String.valueOf(start+k+1));
                rows.add(row);
            }
            data.put("rows",rows);
            data.put("next",items.length()>ROWS);
            if(rows.isEmpty()) data.put("note","End of queue");
            return;
        }
        if(track==null || !"track".equals(track.optString("media_type")) ||
                !title.equalsIgnoreCase(track.optString("name")) ||
                (!artist.isEmpty() && !artist.toLowerCase(Locale.ROOT).contains(firstArtist(track).toLowerCase(Locale.ROOT)))){
            data.put("note","No lyrics for this track");return;
        }
        JSONArray result=(JSONArray)api.call("metadata/get_track_lyrics",new JSONObject().put("track",track));
        lyrics(result.isNull(0)?"":result.optString(0),result.isNull(1)?"":result.optString(1));
    }
    static String firstArtist(JSONObject track){
        JSONArray artists=track==null?null:track.optJSONArray("artists");
        JSONObject first=artists==null?null:artists.optJSONObject(0);
        return first==null?"":first.optString("name","");
    }
    JSONObject active() throws Exception {
        return (JSONObject)api.call("player_queues/get_active_queue",new JSONObject().put("player_id",player));
    }
    boolean play(int row) throws Exception {
        if(row<0 || row>=ids.size() || ids.get(row).isEmpty() || current.isEmpty()) return false;
        JSONObject q=active();
        if(!queue.equals(q.optString("queue_id")) || q.optJSONObject("current_item")==null ||
           !current.equals(q.getJSONObject("current_item").optString("queue_item_id"))) return false;
        api.call("player_queues/play_index",new JSONObject().put("queue_id",queue).put("index",ids.get(row)));
        return true;
    }
    void lyrics(String plain,String lrc){
        TreeMap<Double,String> timed=new TreeMap<>();
        List<String> lines=new ArrayList<>();
        String text=lrc.trim().isEmpty()?plain:lrc;
        for(String raw:text.split("\\r?\\n")){
            Matcher match=STAMP.matcher(raw);
            String line=match.replaceAll("").trim();
            if(line.isEmpty() || line.matches("\\[[A-Za-z]+:.*\\]")) continue;
            lines.add(line);
            match.reset();
            while(match.find()) timed.put(60*Double.parseDouble(match.group(1))+Double.parseDouble(match.group(2)),line);
        }
        if(lines.isEmpty()){data.put("note","No lyrics for this track");return;}
        if(!timed.isEmpty() && timed.size()<500 && text.length()<12000){
            data.put("times",new ArrayList<>(timed.keySet()));
            data.put("lines",new ArrayList<>(timed.values()));
        }else{
            int start=Math.min(page*3,lines.size());
            data.put("lines",lines.subList(start,Math.min(start+3,lines.size())));
            data.put("next",start+3<lines.size());
        }
    }
}
