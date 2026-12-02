package com.powerfulhimchan.escape;

import android.graphics.Bitmap;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Region;
import org.json.JSONObject;

/** Item grips use room pixels. Gestures use coordinates on the 256px standing portrait. */
final class InteractionArt {
    static final class Pickup {
        final JSONObject source;
        final String item, surface;
        final float x,y,feetX,feetY;
        Pickup(JSONObject data) {
            source=data;
            item=data.optString("item"); surface=data.optString("surface");
            x=data.optInt("x"); y=data.optInt("y");
            feetX=data.optInt("footX"); feetY=data.optInt("footY");
        }
        boolean low() { return surface.equals("floor") || surface.equals("low") || surface.equals("envelope"); }
    }
    private final Paint paint=new Paint();
    private final Rect portrait=new Rect(0,0,256,256);
    private final Path forearm=new Path();
    InteractionArt() {
        forearm.moveTo(85,137); forearm.lineTo(116,140); forearm.lineTo(108,158);
        forearm.lineTo(112,171); forearm.lineTo(109,185); forearm.lineTo(89,183); forearm.close();
    }
    private void box(Canvas c,int color,float x,float y,float w,float h) {
        paint.setColor(color); c.drawRect(x,y,x+w,y+h,paint);
    }
    void bin(Canvas c,Pickup s) {
        box(c,0xff352f2e,s.x-10,s.y-11,20,18);
        box(c,0xff756957,s.x-10,s.y+4,20,3);
        box(c,0xff93836b,s.x-10,s.y-11,2,16);
    }
    private void face(Canvas c,int color,float... xy) {
        Path path=new Path();
        path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2) path.lineTo(xy[i],xy[i+1]);
        path.close();
        paint.setColor(color);
        c.drawPath(path,paint);
    }
    private void stroke(Canvas c,int color,float width,float x,float y,float ex,float ey) {
        paint.setColor(color);
        paint.setStrokeWidth(width);
        c.drawLine(x,y,ex,ey,paint);
    }
    private void oval(Canvas c,int color,float l,float t,float r,float b) {
        paint.setColor(color);
        c.drawOval(l,t,r,b,paint);
    }
    void item(Canvas c,String item,float x,float y) {
        c.save();
        c.translate(x,y);
        paint.setAntiAlias(true);
        oval(c,0x5232242b,-7,1,10,4);
        c.rotate(-14);
        if (item.equals("map")) {
            face(c,0xff63503e,-10,-3,5,-5,11,2,-5,5);
            face(c,0xffd7bb8d,-10,-3,-5,-4,0,2,-5,4);
            face(c,0xffaa9379,-5,-4,1,-4,5,2,0,2);
            face(c,0xffdcc399,1,-4,6,-5,11,1,5,2);
            stroke(c,0xff8d7560,.55f,-7,-2,4,-3);
            stroke(c,0xff918c71,.65f,-6,1,1,0);
            stroke(c,0xff918c71,.65f,1,0,2,-2);
            stroke(c,0xffb18a66,.6f,2,-2,7,-2);
            stroke(c,0xffedcf9d,.55f,-5,-3,0,2);
        } else if (item.equals("radio")) {
            stroke(c,0xff282830,1.7f,-3,-6,-5,-14);
            face(c,0xff252834,-5,-6,2,-8,6,-6,6,6,-1,9,-5,6);
            face(c,0xff56504b,-5,-6,2,-8,5,-6,-1,-4);
            face(c,0xff393b3c,-1,-4,5,-6,5,5,-1,8);
            face(c,0xff99a28a,0,-3,4,-4,4,-2,0,-1);
            for(int i=0;i<4;i++) stroke(c,0xff777064,.48f,0,1+i,4,i);
            oval(c,0xffc49c6c,-4,-6,-2,-4);
        } else {
            boolean lamp=item.equals("lamp");
            float len=lamp?8:5, h=lamp?2.5f:2;
            paint.setColor(-1);
            paint.setShader(new LinearGradient(0,-h,0,h,new int[]{0xff756951,0xffb9a17a,0xff514b48,0xff302e35},null,Shader.TileMode.CLAMP));
            c.drawRoundRect(-len,-h,len,h,h,h,paint);
            paint.setShader(null);
            if(lamp) {
                face(c,0xff585450,3,-2,7,-4,9,-3,9,3,6,4,3,2);
                oval(c,0xffa29b86,6,-3.8f,10,3.5f);
                oval(c,0xffd6c39c,7,-2.7f,9.4f,2.2f);
                for(int i=-5;i<1;i+=2) stroke(c,0xff4b4643,.55f,i,-1.4f,i+.5f,2);
            } else {
                oval(c,0xffc3ae88,3.8f,-2,6,2);
                oval(c,0xffa39581,5,-.9f,6.9f,1);
                stroke(c,0xffdac19a,.6f,-3,-1.25f,2,-1.25f);
            }
        }
        c.restore();
    }

    // Rotate the original sleeve and hand as a single piece at the elbow.
    // The pickup path brings the body within this fixed grip radius.
    private final Path rightSleeve=makeSleeve();
    private static Path makeSleeve() {
        Path p=new Path();
        p.moveTo(171,133); p.lineTo(184,130); p.lineTo(189,144);
        p.lineTo(181,167); p.lineTo(172,172); p.lineTo(169,160); p.close();
        return p;
    }
    static final float ELBOW_X=178, ELBOW_Y=137, GRIP_X=178, GRIP_Y=163;
    void pickupPose(Canvas c,Bitmap cast,float x,float y,float h,boolean left,float angle) {
        c.save();
        c.translate(x,y); c.scale((left?-h:h)/256f,h/256f); c.translate(-128,-256);
        paint.setColor(-1);
        c.save(); c.clipPath(rightSleeve,Region.Op.DIFFERENCE);
        c.drawBitmap(cast,portrait,portrait,paint); c.restore();
        c.rotate(angle,ELBOW_X,ELBOW_Y); c.clipPath(rightSleeve);
        c.drawBitmap(cast,portrait,portrait,paint);
        c.restore();
    }
    private void arm(Canvas c,Bitmap cast,float handX,float handY) {
        c.save(); c.clipPath(forearm,Region.Op.DIFFERENCE);
        paint.setColor(-1); c.drawBitmap(cast,portrait,portrait,paint); c.restore();
        float dx=handX-99,dy=handY-141;
        c.save(); c.translate(99,141);
        c.rotate((float)Math.toDegrees(Math.atan2(dy,dx)-Math.atan2(35,2)));
        c.scale(1,(float)Math.hypot(dx,dy)/35.06f);
        c.translate(-99,-141); c.clipPath(forearm);
        c.drawBitmap(cast,portrait,portrait,paint); c.restore();
    }
    void stand(Canvas c,Bitmap cast,float x,float y,float h,boolean left,float gx,float gy) {
        float scale=h/256f,direction=left?-1:1;
        c.save(); c.translate(x,y); c.scale(scale*direction,scale); c.translate(-128,-256);
        arm(c,cast,128+(gx-x)/(direction*scale),256+(gy-y)/scale); c.restore();
    }
    private static final int[] ROUTE={142,151,150,151,150,142,166,142};
    private static final int[] TRIANGLE={144,152,154,140,165,152,144,152};
    private static final int[] WORDS={142,145,146,142,148,146,151,142,154,146,157,142,160,146,166,144};
    private static float clamp(float t) { return Math.max(0,Math.min(1,t)); }
    boolean gesture(Canvas c,Bitmap cast,String cue,float x,float y,float h,boolean left,float p) {
        boolean phone=cue.equals("phoneSketch")||cue.equals("phoneNote")||cue.equals("phoneRecord");
        boolean note=cue.equals("sketch")||cue.equals("triangle")||cue.equals("write")||cue.equals("writeTime");
        if (cue.equals("photo") || phone) {
            float lift=clamp(p/.28f)*clamp((1-p)/.18f);
            float angle=-72*lift;
            float rad=(float)Math.toRadians(angle);
            pickupPose(c,cast,x,y,h,left,angle);
            float gx=x+(left?-1:1)*(ELBOW_X-26*(float)Math.sin(rad)-128)*h/256;
            float gy=y+(ELBOW_Y+26*(float)Math.cos(rad)-256)*h/256;
            c.save();
            c.translate(gx,gy);
            c.scale(h/150f,h/150f);
            box(c,0xff33313a,-4,-8,8,10);
            box(c,0xff9caeaf,-3,-7,6,7);
            if (cue.equals("phoneRecord")) oval(c,0xffac5044,-1,-5,2,-2);
            if (cue.equals("photo") && p>.56f && p<.61f) oval(c,0xafffecc7,-3,-6,4,0);
            c.restore();
            return true;
        }
        if (!note && !cue.equals("knock") && !cue.equals("inspect") && !cue.equals("file")
                && !cue.equals("insert") && !cue.equals("cup")) return false;
        float t=clamp((p-.18f)/.60f),lift=clamp(p/.18f)*clamp((1-p)/.2f);
        int[] path=cue.equals("sketch")?ROUTE:cue.equals("triangle")?TRIANGLE:WORDS;
        int segments=path.length/2-1;
        c.save(); c.translate(x,y); c.scale((left?-h:h)/256f,h/256f); c.translate(-128,-256);
        float tipX=149,tipY=141;
        if (note) {
            int i=Math.min(segments-1,(int)(segments*t))*2;
            float f=clamp(segments*t-i/2);
            tipX=path[i]+(path[i+2]-path[i])*f; tipY=path[i+1]+(path[i+3]-path[i+1])*f;
            if(cue.equals("writeTime")) { tipX=140+29*t; tipY=149; }
        } else if(cue.equals("knock")) tipX+=17*(float)Math.pow(Math.sin(2*Math.PI*t),2);
        else if(cue.equals("file")) { tipX-=43*t; tipY+=32*t; }
        else if(cue.equals("cup")) tipY=116+32*t;
        else if(cue.equals("insert")) tipX+=15*t;
        else tipY+=9*t;
        float handX=101+(tipX-(note?5:0)-101)*lift,handY=176+(tipY-176)*lift;
        arm(c,cast,handX,handY);
        if(note) {
            box(c,0xff7b6b53,137,135,36,24);
            box(c,0xffe2d0a7,139,137,32,20);
            paint.setColor(0xff37434a); paint.setStrokeWidth(1.8f);
            if(cue.equals("writeTime")) {
                paint.setTextSize(11); c.save(); c.clipRect(139,137,140+29*t,157);
                c.drawText("00:11",140,150,paint); c.restore();
            } else for(int j=0;j<segments;j++) {
                float f=clamp(t*segments-j); int k=j*2;
                if(f==0) break;
                c.drawLine(path[k],path[k+1],path[k]+(path[k+2]-path[k])*f,path[k+1]+(path[k+3]-path[k+1])*f,paint);
            }
            if(lift>.98f) c.drawLine(handX-2,handY-5,tipX,tipY,paint);
            box(c,0xffc19470,handX-2,handY-1,4,3);
        } else if(cue.equals("file") && t<1) box(c,0xffd4c5a7,handX,handY-8,13,9);
        else if(cue.equals("insert") && t<.85f) item(c,"battery",handX,handY);
        else if(cue.equals("cup") && t<.5f) box(c,0xff354957,handX,handY-9,9,12);
        c.restore(); return true;
    }
}
