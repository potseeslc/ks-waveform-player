package stream;
import java.util.*;
public class SignalTest {
    public static void main(String[] args) {
        assert Signal.privateHost("192.168.1.5");
        assert !Signal.privateHost("192.168.1.5.example.com");
        assert !Signal.privateHost("172.32.1.5");
        assert !Signal.privateHost("10.0.0.256");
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
