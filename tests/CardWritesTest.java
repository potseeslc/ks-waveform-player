package stream;
import java.util.*;
public class CardWritesTest {
    public static void main(String[] args){
        CardWrites writes=new CardWrites();
        List<String> sent=new ArrayList<>();
        for(int i=0;i<500;i++) writes.offer("stream",Map.of("text","song"+i));
        writes.offer("layout",Map.of("text","wide"));
        writes.offer("panel",Map.of("text","Loading"));
        for(int i=0;i<2;i++) assert writes.drainOne((key,value)->sent.add(value.get("text").toString()));
        assert sent.equals(List.of("song499","wide"));
        assert writes.drainOne((k,v)->{throw new IllegalStateException();});
        writes.offer("panel",Map.of("text","Ready"));
        assert writes.drainOne((k,v)->sent.add(v.get("text").toString()));
        assert sent.get(2).equals("Ready") && !writes.pending();
        writes.offer("panel",Map.of());
        assert !writes.drainOne((k,v)->{throw new IllegalArgumentException();});
        assert !writes.pending();
        writes.offer("stream",Map.of());
        for(int i=0;i<9;i++) writes.drainOne((k,v)->{throw new IllegalStateException();});
        assert !writes.pending() && CardWrites.INTERVAL_MS>=110;
    }
}
