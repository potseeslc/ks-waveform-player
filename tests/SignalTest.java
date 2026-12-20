package stream;
import java.util.*;
public class SignalTest {
    public static void main(String[] args) {
        assert Signal.retrySeconds(0,1193000)==4;
        assert Signal.retrySeconds(1,1193000)==10;
        assert Signal.retrySeconds(2,1193000)==10;
        assert Signal.retrySeconds(30,203000)==10;
        assert Signal.retrySeconds(31,1193000)==30;
        assert Signal.retrySeconds(1,0)==15;
        assert Signal.retrySeconds(2,0)==-1;
        assert Signal.privateHost("192.168.1.5");
        assert !Signal.privateHost("192.168.1.5.example.com");
        assert !Signal.privateHost("172.32.1.5");
        assert !Signal.privateHost("10.0.0.256");
        Map<String,Object> track=new HashMap<>();
        track.put("title","Song"); track.put("artist","Band"); track.put("duration",180);
        track.put("bins",Arrays.asList(0,0.8,0.4));
        assert Signal.match(track,"Song","Band",180000).size()==12;
        assert Signal.match(track,"Other","Band",180000).isEmpty();
        assert Signal.match(track,"Song","Someone",180000).isEmpty();
        assert Signal.match(track,"Song","Band",170000).isEmpty();
        assert Signal.palette(new int[]{0xffff5500})[3].equals("#FF8447");
        assert Signal.palette(new int[]{0xff0000ff})[3].equals("#4747FF");
        assert Signal.palette(new int[0])[3].equals("#BEB9E1");
        double[] bins=new double[1800];
        assert Signal.envelope(bins).isEmpty();
        bins[900]=1;
        List<Integer> points=Signal.envelope(bins);
        assert points.size()==960 && points.get(241)==3 && points.get(239)==40;
        for(int i=0;i<480;i+=2){
            assert points.get(i).equals(points.get(958-i));
            assert points.get(i+1)+points.get(959-i)==80;
        }
        bins[0]=Double.NaN;
        assert Signal.envelope(bins).isEmpty();
        assert !Arrays.equals(Signal.palette(new int[]{0xffff5500}),Signal.palette(new int[]{0xff1155ff}));
        assert Arrays.equals(Signal.palette(new int[]{0xffffffff,0xffff5500}),Signal.palette(new int[]{0xffff5500}));
    }
}
