package stream;

import android.graphics.Bitmap;
import java.io.*;
import java.util.Map;
import java.util.concurrent.Executor;
import me.jxl.kiosk.plugins.*;

final class Bubble {
    static final int SIZE=64, PAD=12;
    private final PluginHost host;
    private final Executor io;
    private final Runnable open;
    private final File location;
    private int width, height, revision;
    private boolean shown;
    private float x=1, y=1;
    private BubbleView button, ghost;
    private boolean moving;
    private float dx,dy;
    private long position=-1, duration, since;
    private Bitmap cover;
    private String accent;

    Bubble(PluginHost host, Executor io, Runnable open){
        this.host=host;
        this.io=io;
        this.open=open;
        File file=null;
        try {
            file=new File(host.dataDirectory(),"shortcut-position");
            try(DataInputStream in=new DataInputStream(new FileInputStream(file))){
                float a=in.readFloat(), b=in.readFloat();
                if(a>=0 && a<=1 && b>=0 && b<=1){x=a;y=b;}
            }
        } catch(IOException | RuntimeException ignored){}
        location=file;
    }
    private void save(float a,float b){
        if(location==null) return;
        File temp=new File(location.getParentFile(),"shortcut-position.tmp");
        try {
            try(DataOutputStream out=new DataOutputStream(new FileOutputStream(temp))){
                out.writeFloat(a);out.writeFloat(b);
            }
            if(!temp.renameTo(location)) throw new IOException();
        } catch(IOException | RuntimeException failure){
            host.status("Couldn’t save shortcut position.",true);
        }
    }
    synchronized void measure(Map<?,?> info){
        double d=Layout.number(info,"screenDensity");
        if(!(d>0)) return;
        int w=(int)(Layout.number(info,"screenWidth")/d)-SIZE-2*PAD;
        int h=(int)(Layout.number(info,"screenHeight")/d)-SIZE-2*PAD;
        if(w<=0 || h<=0 || (w==width && h==height)) return;
        width=w;height=h;
        if(shown){
            cancel();
            try {place(x,y);} catch(RuntimeException busy){width=height=0;}
        }
    }
    synchronized void show(boolean visible){
        if(visible==shown) return;
        if(visible) place(x,y);
        else {
            cancel();
            host.hideOverlay("music");
            button=null;
            revision++;
        }
        shown=visible;
    }
    private void place(float a,float b){
        int next=revision+1;
        host.showOverlay("music",OverlaySpec.at(OverlaySpec.BOTTOM_RIGHT).size(SIZE,SIZE).inset(PAD)
            .offset(Math.round((a-1)*width),Math.round((b-1)*height)),factory(next,false));
        revision=next;
        button=null;
    }
    private OverlayFactory factory(int ticket,boolean preview){
        return new OverlayFactory(){
            public android.view.View create(android.content.Context context,KsTheme theme){
                BubbleView v=new BubbleView(context,theme,Bubble.this,preview);
                synchronized(Bubble.this){
                    if(ticket==revision && shown){
                        if(preview){if(moving){ghost=v;redraw();}}
                        else {cancel();button=v;}
                    }
                }
                return v;
            }
            public void onDestroy(android.view.View v){
                synchronized(Bubble.this){
                    if(v==button){cancel();button=null;}
                    if(v==ghost) ghost=null;
                }
            }
        };
    }
    private void cancel(){
        if(!moving) return;
        moving=false;ghost=null;
        host.hideOverlay("music_drag");
        redraw();
    }
    synchronized void drag(BubbleView source,float horizontal,float vertical,boolean finish){
        if(source==null || source!=button || width<=0 || height<=0) return;
        dx=shift(x,width,horizontal);
        dy=shift(y,height,vertical);
        if(finish){
            cancel();
            drop(dx,dy);
        }else if(!moving){
            try {
                host.showOverlay("music_drag",OverlaySpec.fullScreen().touchable(false),factory(revision,true));
                moving=true;
            } catch(RuntimeException unavailable){return;}
            redraw();
        }else if(ghost!=null) ghost.postInvalidateOnAnimation();
    }
    synchronized void drop(float left,float top){
        if(!shown || width<=0 || height<=0) return;
        float a=shift(0,width,left)/width,b=shift(0,height,top)/height;
        try {place(a,b);} catch(RuntimeException unavailable){return;}
        x=a;y=b;
        io.execute(()->save(a,b));
    }
    static float shift(float fraction,int range,float delta){
        return Math.max(0,Math.min(range,fraction*range+delta));
    }
    synchronized void abort(BubbleView source){if(button==source) cancel();}
    void click(BubbleView source){
        synchronized(this){if(button!=source || moving) return;}
        open.run();
    }
    synchronized void track(Map<?,?> data,boolean changed,long now){
        if(changed){cover=null;accent=null;position=-1;duration=0;}
        Object p=data.get("positionMs"),d=data.get("durationMs");
        if(d instanceof Number) duration=((Number)d).longValue();
        if(p instanceof Number){position=((Number)p).longValue();since=now;}
        else if(!Boolean.TRUE.equals(data.get("playing"))) position=-1;
        redraw();
    }
    synchronized void art(Bitmap image,String color){
        cover=image;accent=color;redraw();
    }
    private void redraw(){
        if(button!=null) button.postInvalidate();
        if(ghost!=null) ghost.postInvalidate();
    }
    synchronized float progress(long now){
        if(position<0 || duration<=0) return -1;
        return Math.min(1,(position+Math.max(0,now-since))/(float)duration);
    }
    synchronized void draw(BubbleView v,android.graphics.Canvas c){
        if(v==ghost && moving) c.translate(v.dp*(PAD+dx),v.dp*(PAD+dy));
        else if(v!=button || (moving && ghost!=null)) return;
        v.paint(c,cover,accent,progress(System.nanoTime()/1000000));
    }
}
