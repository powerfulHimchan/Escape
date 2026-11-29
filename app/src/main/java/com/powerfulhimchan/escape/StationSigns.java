package com.powerfulhimchan.escape;

import android.graphics.Canvas;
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
