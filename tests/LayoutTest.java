package stream;
import java.util.*;
public class LayoutTest {
    public static void main(String[] args){
        assert Layout.measure(Collections.emptyMap()).isEmpty();
        double[][] sizes={{960,480,1.21875},{1280,800,1.125},{1920,1080,1.5},
            {2560,1600,2},{2048,1536,2},{800,1280,1.125},{1080,1920,2},
            {480,320,1},{320,480,1},{360,540,1},{480,480,1},{600,600,1},{640,360,1},{2560,1080,1.5},{3840,2160,2}};
        for(double[] screen:sizes){
            Map<String,Object> data=new HashMap<>();
            data.put("screenWidth",screen[0]); data.put("screenHeight",screen[1]);
            data.put("screenDensity",screen[2]);
            Map<String,Object> a=Layout.measure(data);
            double w=screen[0]/screen[2], h=screen[1]/screen[2];
            int art=(int)a.get("art");
            boolean tall=(boolean)a.get("portrait");
            double scale=(double)a.get("scale");
            assert tall == (h>=w);
            assert art>0 && art<=w-40 && art<=h-40;
            assert tall ? art + 128+295*scale+50 <= h : art <= (w-76)*10/21;
            assert (int)a.get("panel")/5>=40;
            assert tall || 96+52+48*scale<=(int)a.get("panel");
        }
    }
}
