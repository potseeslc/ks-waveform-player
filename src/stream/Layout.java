package stream;

import java.util.*;

final class Layout {
    private static double number(Map<?,?> data, String key) {
        Object v = data.get(key);
        return v instanceof Number ? ((Number)v).doubleValue() : 0;
    }

    static Map<String,Object> measure(Map<?,?> data) {
        double density = number(data,"screenDensity");
        if (!(density > 0)) return Collections.emptyMap();
        double w = number(data,"screenWidth") / density;
        double h = number(data,"screenHeight") / density;
        if (w < 280 || h < 260) return Collections.emptyMap();
        boolean portrait = h >= 450 && w < h * 1.12;
        double panel = portrait ? w - 40 : (w - 76) * 11 / 21;
        double scale = Math.max(portrait && h<560 ? .54 : .64, Math.min(1.45,
            Math.min(panel / 510, h / (portrait ? 900 : 610))));
        // Leave space for two 48dp touch rows even at the smallest scale.
        double controls = 128 + 295 * scale;
        double art = portrait ? Math.min(w - 48, h - controls - 50)
                              : Math.min((w - 76) * 10 / 21, h - 50);
        Map<String,Object> out = new HashMap<>();
        out.put("portrait",portrait);
        out.put("art",(int)Math.max(72, Math.floor(art)));
        out.put("scale",scale);
        out.put("panel",(int)panel);
        return out;
    }
}
