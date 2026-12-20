package stream;

import java.util.*;

final class Signal {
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
        if (votes[winner]==0) return new String[]{"#191A21","#383745","#211F2A"};
        int r=(color>>16)&255, g=(color>>8)&255, b=color&255;
        double max = Math.max(r, Math.max(g,b));
        double scale = Math.min(1.6, Math.min(164/max, 92/(.299*r+.587*g+.114*b)));
        String[] result = new String[3];
        int i=0;
        for (double weight : new double[]{.33,1,.53}) {
            double k=weight*scale;
            result[i++]=String.format(Locale.ROOT,"#%02X%02X%02X",12+(int)(r*k),10+(int)(g*k),12+(int)(b*k));
        }
        return result;
    }
}
