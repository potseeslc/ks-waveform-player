package stream;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import me.jxl.kiosk.plugins.KsTheme;

final class BubbleView extends View {
    final float dp;
    private final Bubble owner;
    private final int slop,base;
    private final Drawable note;
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF(2,2,62,62);
    private final Path circle=new Path();
    private final Rect crop=new Rect();
    private final RectF face=new RectF(5,5,59,59);
    private float startX,startY;
    private boolean pressed,dragging;

    BubbleView(Context context,KsTheme theme,Bubble owner,boolean preview){
        super(context);
        this.owner=owner;
        dp=theme.px(100)/100f;
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        base=theme.color("primary");
        note=theme.icon("mdi:music","onPrimary");
        if(note!=null) note.setBounds(18,18,46,46);
        circle.addCircle(32,32,27,Path.Direction.CW);
        if(!preview){
            setContentDescription("Open KS Waveform Player. Drag to move.");
            setOnClickListener(v->owner.click(this));
        }
    }
    @Override protected void onDraw(Canvas c){
        c.save();owner.draw(this,c);c.restore();
    }
    void paint(Canvas c,Bitmap art,String accent,float fraction){
        c.scale(dp,dp);
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(0xff121318);c.drawCircle(32,32,32,brush);
        if(art!=null){
            int w=art.getWidth(),h=art.getHeight(),side=Math.min(w,h);
            crop.set((w-side)/2,(h-side)/2,(w-side)/2+side,(h-side)/2+side);
            c.save();c.clipPath(circle);c.drawBitmap(art,crop,face,brush);c.restore();
        }else{
            brush.setColor(base);c.drawCircle(32,32,27,brush);
            if(note!=null) note.draw(c);
        }
        brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(3);
        brush.setStrokeCap(Paint.Cap.ROUND);brush.setColor(0xff505158);
        c.drawOval(bounds,brush);
        if(fraction>=0){
            brush.setColor(accent==null ? Color.WHITE : Color.parseColor(accent));
            c.drawArc(bounds,-90,360*fraction,false,brush);
            if(fraction<1 && !dragging) postInvalidateDelayed(1000);
        }
    }
    @Override protected void onDetachedFromWindow(){
        pressed=dragging=false;owner.abort(this);super.onDetachedFromWindow();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_CANCEL || e.getPointerCount()!=1){
            pressed=dragging=false;owner.abort(this);return true;
        }
        if(action==MotionEvent.ACTION_DOWN){
            startX=e.getX();startY=e.getY();pressed=true;dragging=false;
        }else if(pressed && (action==MotionEvent.ACTION_MOVE || action==MotionEvent.ACTION_UP)){
            float x=e.getX()-startX,y=e.getY()-startY;
            dragging|=x*x+y*y>slop*slop;
            boolean done=action==MotionEvent.ACTION_UP;
            if(dragging) owner.drag(this,x/dp,y/dp,done);
            else if(done) performClick();
            if(done) pressed=dragging=false;
        }
        return true;
    }
}
