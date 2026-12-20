package stream;

import java.util.*;
import java.util.function.BiConsumer;

// Owned by Stream's monitor. One slot per key, including retries. At 125 ms
// between writes we stay below Kiosk's shared ten updates per second limit.
final class CardWrites {
    static final int INTERVAL_MS=125;
    private final Map<String,Map<String,Object>> pending=new LinkedHashMap<>();
    private final Map<String,Integer> attempts=new HashMap<>();
    void offer(String key,Map<String,Object> value){
        pending.put(key,new HashMap<>(value));
        attempts.remove(key);
    }
    boolean pending(){return !pending.isEmpty();}
    boolean drainOne(BiConsumer<String,Map<String,Object>> sink){
        if(!pending()) return true;
        String key=pending.keySet().iterator().next();
        Map<String,Object> value=pending.remove(key);
        try{
            sink.accept(key,value);
        }catch(IllegalStateException busy){
            if(!pending.containsKey(key) && attempts.getOrDefault(key,0)<8){
                pending.put(key,value);
                attempts.put(key,attempts.getOrDefault(key,0)+1);
                return true;
            }
            return false;
        }catch(IllegalArgumentException rejected){
            return false;
        }
        attempts.remove(key);
        return true;
    }
}
