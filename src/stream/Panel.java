package stream;

import java.util.*;
import java.util.regex.*;
import org.json.*;

final class Panel {
    static final int ROWS=100, BATCH=20;
    final List<String> keys=new ArrayList<>();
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
            int start=q.optInt("current_index",-1)+1;
            List<Map<String,String>> rows=new ArrayList<>();
            // Bound each API response and the total published card data.
            for(int offset=0;offset<ROWS;offset+=BATCH){
                JSONArray items=(JSONArray)api.call("player_queues/items",new JSONObject()
                    .put("queue_id",queue).put("limit",BATCH).put("offset",start+offset));
                for(int k=0;k<Math.min(BATCH,items.length());k++){
                    JSONObject entry=items.getJSONObject(k), media=entry.optJSONObject("media_item");
                    String id=entry.optBoolean("available",true)?entry.optString("queue_item_id",""):"";
                    ids.add(id);
                    String key=id.isEmpty()?"":UUID.nameUUIDFromBytes(
                        (queue+"\0"+current+"\0"+id).getBytes("UTF-8")).toString();
                    keys.add(key);
                    Map<String,String> row=new HashMap<>();
                    row.put("key",key);
                    row.put("title",shortLabel(media==null?entry.optString("name"):media.optString("name")));
                    row.put("artist",id.isEmpty()?"Unavailable":shortLabel(firstArtist(media)));
                    rows.add(row);
                }
                if(items.length()<BATCH) break;
            }
            data.put("rows",rows);
            if(rows.isEmpty()) data.put("note","End of queue");
            return;
        }
        if(track==null || !"track".equals(track.optString("media_type")) ||
                !Analysis.matchesTitle(track,title) ||
                (!artist.isEmpty() && !artist.toLowerCase(Locale.ROOT).contains(firstArtist(track).toLowerCase(Locale.ROOT)))){
            data.put("note","No lyrics for this track");return;
        }
        JSONArray result=(JSONArray)api.call("metadata/get_track_lyrics",new JSONObject().put("track",track));
        lyrics(result.isNull(0)?"":result.optString(0),result.isNull(1)?"":result.optString(1));
    }
    static String shortLabel(String s){
        String clean=s.replaceAll("[\\p{Cntrl}]"," ");
        return clean.codePointCount(0,clean.length())<=42?clean:clean.substring(0,clean.offsetByCodePoints(0,41))+"…";
    }
    int selection(Object args){
        if(!(args instanceof List) || ((List<?>)args).size()!=1) return -1;
        Object key=((List<?>)args).get(0);
        return key instanceof String && !((String)key).isEmpty()?keys.indexOf(key):-1;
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
