package in.kitty.voice;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.SystemClock;
import android.view.View;

final class Art extends View {
    static final int MINT=0xFF80F2C7, TEXT=0xFFF3F5FA, MUTED=0xFFA3ABBC, BG=0xFF0B0D12, PANEL=0xFF171A23, LINE=0xFF292D39, LILAC=0xFFB2A3FF;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String icon;int ink;
    boolean listening;
    Art(Context c,String s,int a){super(c);icon=s;ink=a;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    static GradientDrawable shape(int color,float radius,int stroke){
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(radius);
        if(stroke!=0)bg.setStroke(1,stroke);return bg;
    }
    void pen(int c,float w){p.setColor(c);p.setStrokeWidth(w);p.setStyle(w==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    void line(Canvas c,float...xy){Path v=new Path();v.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)v.lineTo(xy[i],xy[i+1]);c.drawPath(v,p);}
    void orb(Canvas c){
        float r=Math.min(getHeight()*.34f,getWidth()*.23f);
        c.translate(getWidth()/2f,getHeight()/2f);
        c.scale(r/70,r/70);
        float v=listening?(float) Math.sin(SystemClock.uptimeMillis()*.007):0;
        int color=listening?LILAC:MINT;
        pen(color,0);
        p.setShader(new RadialGradient(0,0,108,new int[]{color,0x523DB096,0x00134940},new float[]{0,.53f,1},Shader.TileMode.CLAMP));
        c.drawCircle(0,0,108,p);p.setShader(null);
        for(int i=0;i<22;i++){
            float x=91+i*5f;float y=3+((float)Math.sin(i*.7+v*2)+1)*((i+1)%4+3)*1.5f;
            if(listening)y*=1.8f;
            pen((color&0xffffff)|((175-i*7)<<24),2.4f);
            c.drawLine(x,-y,x,y,p);c.drawLine(-x,-y,-x,y,p);
        }
        pen(0x3865ECCA,.8f);c.drawCircle(0,0,82+v*4,p);
        pen(0x7B6BE2CA,1);c.drawCircle(0,0,72+v*2,p);
        pen(color,0);p.setShader(new LinearGradient(-45,-65,45,75,listening?0xFFEAE6FF:0xFFB5FFE1,listening?0xFF9077F7:0xFF42D6B8,Shader.TileMode.CLAMP));
        c.drawCircle(0,0,62+v*2,p);p.setShader(null);
        pen(0xFF0D2326,5);
        c.drawRoundRect(-10,-26,10,7,10,10,p);c.drawArc(-20,-14,20,18,0,180,false,p);
        c.drawLine(0,18,0,27,p);c.drawLine(-9,27,9,27,p);
        if(listening)postInvalidateDelayed(42);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);if(icon.equals("orb")){orb(c);return;}
        float z=Math.min(getWidth(),getHeight())/24f;c.translate((getWidth()-24*z)/2,(getHeight()-24*z)/2);c.scale(z,z);pen(ink,1.85f);
        switch(icon){
            case "wave":for(int i=0;i<5;i++){float a=new float[]{3,6,9,5,2}[i];c.drawLine(i*4+4,12-a,i*4+4,12+a,p);}break;
            case "memory":c.drawOval(4,3,20,10,p);c.drawLine(4,6,4,17.5f,p);c.drawLine(20,6,20,17.5f,p);c.drawArc(4,8,20,15,0,180,false,p);c.drawArc(4,14,20,21,0,180,false,p);break;
            case "setup":for(int i=0;i<3;i++){float x=5+i*7,y=i==1?15:8;c.drawLine(x,3,x,y-3,p);c.drawLine(x,y+3,x,21,p);c.drawCircle(x,y,2.4f,p);}break;
            case "arrow":line(c,5,12,19,12);line(c,13,6,19,12,13,18);break;
            case "chev":line(c,9,6,15,12,9,18);break;
            case "play":pen(ink,0);c.drawRoundRect(1,4,23,20,5,5,p);pen(0xff161b24,0);line(c,10,8,17,12,10,16,10,8);break;
            case "chat":c.drawRoundRect(3,3,21,19,7,7,p);line(c,8,19,5,22,5,17);line(c,8,10,16,10);line(c,8,14,13,14);break;
            case "globe":c.drawCircle(12,12,9,p);c.drawOval(8,3,16,21,p);line(c,3,12,21,12);break;
            case "search":c.drawCircle(10,10,7,p);line(c,15,15,21,21);break;
            case "note":c.drawRoundRect(5,3,19,21,3,3,p);line(c,9,9,15,9);line(c,9,13,14,13);break;
            case "x":line(c,6,6,18,18);line(c,6,18,18,6);break;
            case "star":line(c,12,1,15,9,23,12,15,15,12,23,9,15,1,12,9,9,12,1);break;
        }
    }
}
