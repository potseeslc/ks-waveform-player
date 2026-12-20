package stream;

import java.util.*;

final class Speaker {
    // Keep user-controlled names in variables, never in the template source.
    static final String LOOKUP = "{% set ids = integration_entities('music_assistant') %}{% set matches = states.media_player | selectattr('entity_id','in',ids) | selectattr('name','eq',speaker_name) | rejectattr('state','in',['unavailable','unknown']) | list %}{% if matches | count == 1 and matches[0].state in ['playing','paused','buffering'] %}{{ [matches[0].entity_id, matches[0].attributes.get('active_queue') or ''] }}{% else %}{{ [] }}{% endif %}";
    static Map<String,Object> request(String name){
        Map<String,Object> message=new HashMap<>();
        message.put("type","render_template");
        message.put("template",LOOKUP);
        message.put("variables",Collections.singletonMap("speaker_name", name));
        message.put("report_errors",true);
        return message;
    }
    final String entity, queue;
    private Speaker(String id,String queue){this.entity=id;this.queue=queue;}
    static final Speaker EMPTY=new Speaker("","");
    static Speaker parse(Object event){
        if(!(event instanceof Map)) return EMPTY;
        Object value=((Map<?,?>)event).get("result");
        if(!(value instanceof List)) return EMPTY;
        List<?> pair=(List<?>)value;
        if(pair.size()!=2 || !(pair.get(0) instanceof String)) return EMPTY;
        String id=(String)pair.get(0);
        if(!id.matches("media_player[.][a-z0-9_]+")) return EMPTY;
        return new Speaker(id,pair.get(1) instanceof String ? (String)pair.get(1) : "");
    }
}
