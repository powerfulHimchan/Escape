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
    private final android.graphics.RadialGradient boothGlow=new android.graphics.RadialGradient(
            261,104,24,new int[]{0x99ffc46d,0x44e79a40,0x00e79a40},null,android.graphics.Shader.TileMode.CLAMP);
    private final android.graphics.Matrix signPlane=new android.graphics.Matrix();

    StationSigns() {
        signPlane.setPolyToPoly(new float[]{0,0,110,0,110,65,0,65},0,
                new float[]{399,67,437,80,437,103,399,90},0,4);
    }

    void booth(Canvas c) {
        c.save();
        c.clipRect(237,77,274,113);
        paint.setColor(0xffffffff);
        paint.setShader(boothGlow);
        c.drawCircle(261,104,24,paint);
        paint.setShader(null);
        // The empty chair catches the lamp on its top edge.
        rect(c,242,101,251,108,0xff49382e);
        rect(c,242,101,251,102,0xffae8357);
        rect(c,243,108,245,113,0xff554137);
        rect(c,248,108,250,113,0xff554137);
        line(c,262,110,262,99,0xffb29363,1.4f);
        rect(c,258,110,266,112,0xff86623f);
        rect(c,258,97,266,99,0xffb78a4b);
        rect(c,256,99,268,101,0xffffd996);
        rect(c,258,101,266,102,0xffffe6af);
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

    void gateRecord(Canvas c,float elapsed) {
        c.save();
        c.concat(signPlane);
        // Smoked glass follows the inset painted into the station wall.
        c.clipRect(1,1,109,64);
        paint.setColor(-1);
        paint.setShader(new android.graphics.LinearGradient(0,0,106,65,
                new int[]{0xee372e28,0xf5232024,0xee312825},null,android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(1,1,109,64,paint);
        paint.setShader(null);
        for(int y=4;y<64;y+=3) line(c,2,y,108,y,0x227c6251,.45f);
        for(int x=4;x<108;x+=3) line(c,x,2,x,63,0x16796252,.45f);
        int light=Math.round(255*Math.max(0,Math.min(1,(5450-elapsed)/850)));
        if(light>0) {
            label(c,"00:11 정차",8,27,20,(light<<24)|0xd8a569);
            label(c,"하차 인원 0명",8,49,16,(light<<24)|0xc0935e);
            for(int y=7;y<53;y+=2) line(c,6,y,104,y,0x352a2422,.4f);
        }
        line(c,2,2,106,2,0x65897663,1);
        line(c,7,61,44,2,0x0fcba581,5);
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
