package stream;

import java.util.*;

final class Signal {
    // The SDK does not identify the visible dashboard. Never pick the first room.
    static String cardSpeaker(Object result){
        if(!(result instanceof Map)) return "";
        Object cards=((Map<?,?>)result).get("cards");
        if(!(cards instanceof Map)) return "";
        Object rows=((Map<?,?>)cards).get("stream");
        if(!(rows instanceof List)) return "";
        String speaker="";
        for(Object row:(List<?>)rows){
            if(!(row instanceof Map)) return "";
            Object value=((Map<?,?>)row).get("entity");
            if(value==null || "".equals(value)) continue;
            if(!(value instanceof String) || !((String)value).matches("media_player[.][a-z0-9_]+")) return "";
            if(!speaker.isEmpty() && !speaker.equals(value)) return "";
            speaker=(String)value;
        }
        return speaker;
    }

    // A stored HTTP opt-in is effective only when its settings are visible.
    static boolean allowHttp(Map<?,?> settings){
        return "Direct Music Assistant".equals(settings.get("connection"))
                && Boolean.TRUE.equals(settings.get("localHttp"));
    }

    static Map<String,Object> cleanup(Map<?,?> settings){
        Map<String,Object> changes=new HashMap<>();
        if(Boolean.TRUE.equals(settings.get("forgetDirect"))){
            changes.put("forgetDirect",false);
            if("Kiosk Satellite".equals(settings.get("connection"))){
                changes.put("server","");
                changes.put("token","");
                changes.put("localHttp",false);
            }
        }
        return changes;
    }

    static boolean nativeMusic(Map<?,?> settings){
        Object mode=settings.get("connection");
        return "Kiosk Satellite".equals(mode) ||
            ((mode==null || "Automatic".equals(mode)) && blank(settings.get("waveformEntity"))
             && blank(settings.get("server")) && blank(settings.get("token")));
    }

    static boolean direct(Map<?,?> settings){
        if("Kiosk Satellite".equals(settings.get("connection"))) return false;
        if("Home Assistant bridge".equals(settings.get("connection"))) return false;
        if("Direct Music Assistant".equals(settings.get("connection"))) return true;
        return blank(settings.get("waveformEntity")) && !blank(settings.get("server"))
            && !blank(settings.get("token"));
    }

    private static boolean blank(Object v){
        return !(v instanceof String) || ((String)v).trim().isEmpty();
    }

    static String waveformSource(Map<?,?> settings,String speaker){
        if(Boolean.FALSE.equals(settings.get("waveforms")) || direct(settings)) return "";
        Object override=settings.get("waveformEntity");
        return blank(override) ? speaker : ((String)override).trim();
    }

    // Analysis may finish well after playback begins. Avoid polling live radio forever.
    static int retrySeconds(int attempt,long durationMs){
        if(attempt==0) return 4;
        if(attempt==1 && durationMs<=0) return 15;
        if(durationMs<=0) return -1;
        return attempt<=30?10:30;
    }

    static boolean privateHost(String host) {
        String[] octets=host.split("\\.",-1);
        if(octets.length!=4) return false;
        for(String part:octets)
            if(!part.matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(part)>255) return false;
        int a=Integer.parseInt(octets[0]), b=Integer.parseInt(octets[1]);
        return a==10 || (a==192 && b==168) || (a==172 && b>=16 && b<=31);
    }

    static String limit(String s,int n){
        if(s.length()<=n) return s;
        return s.substring(0,Character.isHighSurrogate(s.charAt(n-1))?n-1:n);
    }
    static boolean credit(String artist,String first){
        if(artist.trim().isEmpty()) return true;
        String name=first.trim().toLowerCase(Locale.ROOT);
        String credits=artist.trim().toLowerCase(Locale.ROOT);
        if(name.isEmpty()) return false;
        if(credits.equals(name)) return true;
        if(!credits.startsWith(name)) return false;
        String rest=credits.substring(name.length());
        for(String separator:new String[]{", ","; "," & "," / ","/"," feat. "," feat "," ft. "," featuring "})
            if(rest.startsWith(separator)) return true;
        return false;
    }
    static List<Integer> match(Map<?,?> track,String title,String artist,long ms){
        Object raw=track.get("bins");
        String name=String.valueOf(track.get("title"));
        Object version=track.get("version");
        if(!(raw instanceof List) || !(title.equalsIgnoreCase(name) ||
                (version instanceof String && !version.equals("") && title.equalsIgnoreCase(name+" ("+version+")"))))
            return Collections.emptyList();
        String first=track.get("artist") instanceof String?(String)track.get("artist"):"";
        if(!credit(artist,first))
            return Collections.emptyList();
        Object duration=track.get("duration");
        if(duration instanceof Number && ms>0 && ((Number)duration).doubleValue()>0
            && Math.abs(((Number)duration).doubleValue()*1000-ms)>3000) return Collections.emptyList();
        List<?> bins=(List<?>)raw;
        if(bins.size()>1800) return Collections.emptyList();
        double[] values=new double[bins.size()];
        for(int i=0;i<values.length;i++){
            if(!(bins.get(i) instanceof Number)) return Collections.emptyList();
            values[i]=((Number)bins.get(i)).doubleValue();
        }
        return envelope(values);
    }

    // Each point represents an equal interval of the original time axis.
    static List<Integer> envelope(double[] bins) {
        if (bins.length < 2) return Collections.emptyList();
        int count = Math.min(240, bins.length);
        double[] rms = new double[count];
        double peak = 0;
        for (int i = 0; i < count; i++) {
            int start = i * bins.length / count, end = (i+1) * bins.length / count;
            for (int j = start; j < end; j++) {
                double b = bins[j];
                if (!Double.isFinite(b) || b < 0 || b > 1) return Collections.emptyList();
                rms[i] += b*b;
            }
            rms[i] = Math.sqrt(rms[i] / (end-start));
            peak = Math.max(peak, rms[i]);
        }
        if (peak == 0) return Collections.emptyList();
        List<Integer> points = new ArrayList<>();
        for (int side : new int[]{-1,1}) {
            for (int i=0; i<count; i++) {
                int j = side == -1 ? i : count-1-i;
                points.add(j * 480 / (count-1));
                points.add(40 + side * (int)Math.round(37 * rms[j] / peak));
            }
        }
        return points;
    }

    // Favor common, colorful midtones without letting a white border win.
    static String[] palette(int[] pixels) {
        double[] votes = new double[512];
        int winner = 0, color = 0;
        for (int p : pixels) {
            if ((p >>> 24) < 128) continue;
            int r=(p>>16)&255, g=(p>>8)&255, b=p&255;
            int hi=Math.max(r,Math.max(g,b)), lo=Math.min(r,Math.min(g,b));
            if (hi < 30 || lo > 230) continue;
            int bucket=(r>>5)*64+(g>>5)*8+(b>>5);
            votes[bucket] += 1 + (hi-lo)*0.05;
            if (votes[bucket] >= votes[winner]) { winner=bucket; color=p; }
        }
        if (votes[winner]==0) return new String[]{"#191A21","#383745","#211F2A","#BEB9E1"};
        int r=(color>>16)&255, g=(color>>8)&255, b=color&255;
        double max = Math.max(r, Math.max(g,b));
        double scale = Math.min(1.6, Math.min(164/max, 92/(.299*r+.587*g+.114*b)));
        String[] result = new String[4];
        int i=0;
        for (double weight : new double[]{.33,1,.53}) {
            double k=weight*scale;
            result[i++]=String.format(Locale.ROOT,"#%02X%02X%02X",12+(int)(r*k),10+(int)(g*k),12+(int)(b*k));
        }
        // Keep the cover hue but give the played region enough contrast on dark backgrounds.
        double lift = 184 / max;
        result[3]=String.format(Locale.ROOT,"#%02X%02X%02X",
            71+(int)Math.round(r*lift),71+(int)Math.round(g*lift),71+(int)Math.round(b*lift));
        return result;
    }
}
