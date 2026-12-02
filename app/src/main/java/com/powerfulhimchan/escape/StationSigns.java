package com.powerfulhimchan.escape;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Paint;
import android.graphics.Typeface;

/** Painted station signs in the same 512 by 256 coordinate system as the room art. */
final class StationSigns {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int BRASS=0xffc1a375, PAPER=0xfff1e4bd, LIGHT=0xffefc56e;
    private static final int[] ROUTE={78,174,194,174,194,115,323,115,323,77,414,77};
    private static final String[] DIGITS={"111101101101111","010110010010111","111001111100111",
            "111001111001111","101101111001001","111100111001111","111100111101111"};

    private void rect(Canvas c,float l,float t,float r,float b,int color) {
        paint.setColor(color);
        c.drawRect(l,t,r,b,paint);
    }
    private void line(Canvas c,float x,float y,float ex,float ey,int color,float width) {
        paint.setStrokeWidth(width);
        paint.setColor(color);
        c.drawLine(x,y,ex,ey,paint);
    }
    private void label(Canvas c,String text,int x,int y,int size,int color) {
        paint.setColor(color);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(size);
        c.drawText(text,x,y,paint);
    }
    private final android.graphics.RadialGradient boothGlow=new android.graphics.RadialGradient(
            261,104,24,new int[]{0x99ffc46d,0x44e79a40,0x00e79a40},null,android.graphics.Shader.TileMode.CLAMP);
    private final android.graphics.Matrix signPlane=new android.graphics.Matrix();

    private static final int PANEL_W=101, PANEL_H=43;
    private final Bitmap recordPixels=recordPixels();
    private final Rect officeTile=new Rect(1026,2,1534,254);
    private final RectF roomPlane=new RectF(0,0,512,256);
    private final Path chair=outline(335,105,342,104,354,109,360,119,362,132,375,133,
            384,139,383,146,365,152,365,163,378,169,380,175,375,176,373,172,364,169,
            355,178,352,180,349,178,355,171,360,165,359,153,345,151,340,145,337,130);
    private final Path deskLamp=outline(83,180,85,176,90,175,88,152,87,141,91,134,
            100,128,103,124,103,121,108,119,113,121,114,125,119,127,123,132,125,135,
            122,139,101,145,100,140,101,135,95,137,92,143,95,173,105,175,109,179,105,184,89,185);

    StationSigns() {
        signPlane.setPolyToPoly(new float[]{0,0,PANEL_W,0,PANEL_W,PANEL_H,0,PANEL_H},0,
                new float[]{397.8f,68.1f,438.2f,78.3f,438.1f,103.7f,397.8f,89.2f},0,4);
    }

    private static Path outline(int... p) {
        Path shape=new Path();
        shape.moveTo(p[0],p[1]);
        for(int i=2;i<p.length;i+=2) shape.lineTo(p[i],p[i+1]);
        shape.close();
        return shape;
    }

    private void furniture(Canvas c,Bitmap office,Path outline,float x,float y,float scale,int cx,int cy) {
        c.save();
        c.translate(x,y);
        c.scale(scale,scale);
        c.translate(-cx,-cy);
        c.clipPath(outline);
        paint.setColor(-1);
        paint.setFilterBitmap(true);
        c.drawBitmap(office,officeTile,roomPlane,paint);
        c.restore();
    }

    void booth(Canvas c,Bitmap office) {
        c.save();
        c.clipRect(237,77,274,113);
        paint.setColor(-1);
        paint.setShader(boothGlow);
        c.drawCircle(261,104,24,paint);
        paint.setShader(null);
        paint.setColor(0x5a302626);
        c.drawOval(240,109,254,112,paint);
        furniture(c,office,chair,246,111.8f,.26f,359,179);
        paint.setColor(0x50ebb16a);
        c.drawOval(254,109,272,111.5f,paint);
        furniture(c,office,deskLamp,262,110.8f,.29f,97,184);
        c.restore();
    }

    void pillarAndSpeaker(Canvas c) {
        c.save();
        c.translate(273,85);
        c.skew(0,-.20f);
        label(c,"3",7,19,17,BRASS);
        c.restore();
        rect(c,445,121,456,131,0xff484047);
        for (int y=123;y<=128;y+=2) line(c,447,y,454,y+2,0xff272831,1);
    }

    void distantLamp(Canvas c) {
        rect(c,449,116,455,119,0x77e7a354);
        rect(c,450,116,453,118,0xffffd28b);
    }

    // Sample the Korean glyphs onto one fixed LED lattice before projecting the whole panel.
    private static Bitmap recordPixels() {
        Bitmap mask=Bitmap.createBitmap(PANEL_W,PANEL_H,Bitmap.Config.ARGB_8888);
        Canvas glyphs=new Canvas(mask);
        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        ink.setColor(-1);
        ink.setTextSize(15);
        glyphs.drawText("00:11 정차",7,17,ink);
        glyphs.drawText("하차 인원 0명",7,36,ink);
        int pitch=4;
        Bitmap dots=Bitmap.createBitmap(PANEL_W*pitch,PANEL_H*pitch,Bitmap.Config.ARGB_8888);
        Canvas leds=new Canvas(dots);
        for(int y=1;y<PANEL_H-1;y++) for(int x=1;x<PANEL_W-1;x++) {
            int coverage=mask.getPixel(x,y)>>>24;
            float cx=(x+.5f)*pitch,cy=(y+.5f)*pitch;
            if(coverage<25) continue;
            ink.setColor((coverage/3<<24)|0xff993e);
            leds.drawCircle(cx,cy,2.2f,ink);
            ink.setColor((Math.min(255,coverage+35)<<24)|0xf1b66a);
            leds.drawCircle(cx,cy,1.5f,ink);
        }
        mask.recycle();
        return dots;
    }

    private final RectF displayFace=new RectF(0,0,PANEL_W,PANEL_H);
    private final android.graphics.LinearGradient glassTint=new android.graphics.LinearGradient(0,0,PANEL_W,PANEL_H,
            new int[]{0xff382d27,0xff221f22,0xff312827},null,android.graphics.Shader.TileMode.CLAMP);

    void gateRecord(Canvas c,float elapsed) {
        c.save();
        c.concat(signPlane);
        paint.setColor(-1);
        paint.setShader(glassTint);
        c.drawRect(displayFace,paint);
        paint.setShader(null);
        for(int y=2;y<PANEL_H;y+=2) line(c,0,y,PANEL_W,y,0x146f5543,.42f);
        int light=Math.round(255*Math.max(0,Math.min(1,(5450-elapsed)/850)));
        if(light>0) {
            paint.setColor(-1);
            paint.setAlpha(light);
            paint.setFilterBitmap(true);
            c.drawBitmap(recordPixels,null,displayFace,paint);
        }
        line(c,1,1,PANEL_W-1,1,0x48766352,.55f);
        c.restore();
    }

    void board(Canvas c,float progress) {
        c.drawColor(0xff302e30);
        rect(c,8,6,504,250,0xff726252);
        rect(c,10,8,502,248,BRASS);
        rect(c,13,11,499,245,0xff263532);
        rect(c,19,16,493,54,0xff35433b);
        label(c,"비상 통로 안내",30,43,24,PAPER);
        label(c,"대합실 방면",377,41,16,BRASS);
        for (int x=32;x<485;x+=21) line(c,x,61,x,230,0xff32413a,1);
        for (int y=64;y<235;y+=21) line(c,24,y,486,y,0xff32413a,1);
        // Main corridor continues past the column. The lit branch turns behind the wall.
        line(c,31,174,474,174,0xff69736a,9);
        for(int i=0;i<ROUTE.length-2;i+=2) {
            int x=ROUTE[i],y=ROUTE[i+1],ex=ROUTE[i+2],ey=ROUTE[i+3];
            line(c,x,y,ex,ey,0xff6d6853,6);
            float part=Math.min(1,Math.max(0,progress*5-i/2));
            line(c,x,y,x+(ex-x)*part,y+(ey-y)*part,LIGHT,4);
        }
        rect(c,186,157,203,174,0xff8b9184);
        rect(c,73,169,83,179,PAPER);
        for(int i=0;i<5;i++) rect(c,397+4*i,72-i*2,401+4*i,82,LIGHT);
        label(c,"현재 위치",33,204,17,PAPER);
        label(c,"비품함",42,224,14,BRASS);
        label(c,"3번 기둥",160,203,17,PAPER);
        label(c,"벽 뒤 통로",229,103,17,PAPER);
        label(c,"대합실 계단",363,105,17,PAPER);
    }
    void clock(Canvas c,int x,int y,int minute,boolean lamp,boolean locked) {
        c.save();
        c.translate(x,y);
        rect(c,1,1,55,16,0xff382b2e);
        rect(c,0,0,54,14,0xff8a6952);
        rect(c,1,1,53,13,0xff514039);
        rect(c,4,2,50,12,0xff292828);
        String digits=minute==11?"0011":minute==15?"0015":"0016";
        for(int i=0;i<4;i++) {
            int dx=7+i*7+(i>=2?2:0);
            String mask=DIGITS[digits.charAt(i)-'0'];
            for(int k=0;k<15;k++) if(mask.charAt(k)=='1')
                rect(c,dx+k%3*1.5f,3+k/3*1.6f,dx+k%3*1.5f+1.2f,4.3f+k/3*1.6f,LIGHT);
        }
        rect(c,20,5,21.3f,6.3f,BRASS);
        rect(c,20,8,21.3f,9.3f,BRASS);
        if(lamp) {
            for(int i=0;i<2;i++) {
                int dx=38+7*i;
                int hue=(i==0)==locked?(locked?0xffe6a354:0xff8ec193):0xff625b4b;
                rect(c,dx,7,dx+5,10,hue);
                line(c,dx+1,7,dx+1,4,hue,1);
                line(c,dx+1,4,dx+4,4,hue,1);
                if(i==0) line(c,dx+4,4,dx+4,7,hue,1);
            }
        }
        c.restore();
    }
}
