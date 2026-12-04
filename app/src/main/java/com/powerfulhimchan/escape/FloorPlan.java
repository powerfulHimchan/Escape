package com.powerfulhimchan.escape;

/** Foot positions in the painted 512 x 256 rooms. Each exit has an approach and a threshold. */
final class FloorPlan {
    final int x, y, standingHeight;
    final float depthScale;
    final Exit first, second;

    static final class Exit {
        final int turnX, turnY, endX, endY, stairs;
        final int clearHeight, clearWidth;
        Exit(int ax, int ay, int bx, int by, int stairs,int height,int width) {
            turnX=ax; turnY=ay; endX=bx; endY=by; this.stairs=stairs; clearHeight=height; clearWidth=width;
        }

        boolean onLastLeg(float x,float y) {
            float dx=endX-turnX, dy=endY-turnY;
            float length=dx*dx+dy*dy;
            if (length==0) return Math.hypot(x-endX,y-endY)<1;
            float t=((x-turnX)*dx+(y-turnY)*dy)/length;
            return t>=0 && t<=1.001f && Math.hypot(x-turnX-t*dx,y-turnY-t*dy)<1;
        }
    }

    private static Exit via(int x,int y,int endX,int endY) { return new Exit(x,y,endX,endY,0,0,0); }
    private static Exit door(int x,int y,int endX,int endY,int height,int width) {
        return new Exit(x,y,endX,endY,0,height,width);
    }
    private static Exit up(int x,int y,int endX,int endY) { return new Exit(x,y,endX,endY,1,0,0); }
    private static Exit down(int x,int y,int endX,int endY) { return new Exit(x,y,endX,endY,-1,0,0); }
    private FloorPlan(int x,int y,int standingHeight,float depthScale,Exit first,Exit second) {
        this.x=x; this.y=y; this.standingHeight=standingHeight; this.depthScale=depthScale; this.first=first; this.second=second;
    }
    private static FloorPlan floor(int x,int y,int height,float depth,Exit a,Exit b) {
        return new FloorPlan(x,y,height,depth,a,b);
    }

    // Heights are calibrated at the marked floor position against a door, gate or rail.
    float heightAt(float footY) {
        return Math.max(standingHeight*.46f, standingHeight+(footY-y)*depthScale);
    }

    float travelHeight(float y,Exit exit,float approach) {
        float normal=heightAt(y);
        if (exit.clearHeight==0) return normal;
        // Leave headroom beneath the lintel and room for shoulders and carried gear.
        float limit=Math.min(exit.clearHeight*.86f,exit.clearWidth*1.65f);
        float t= Math.max(0,Math.min(1,approach));
        t=t*t*(3-2*t);
        return normal+(Math.min(normal,limit)-normal)*t;
    }

    // Recover the same clearance from the feet on every frame, including a restored shot.
    // A threshold influences only its own approach lane.
    float actorHeight(float x,float y,float requested) {
        return Math.min(requested, Math.min(clearance(x,y,first),clearance(x,y,second)));
    }

    private float clearance(float x,float y,Exit exit) {
        if (exit.clearHeight==0) return Float.MAX_VALUE;
        float dx=exit.endX-exit.turnX, dy=exit.endY-exit.turnY;
        float length=dx*dx+dy*dy;
        float progress=Math.max(0,Math.min(1,((x-exit.turnX)*dx+(y-exit.turnY)*dy)/length));
        float distance=(float)Math.hypot(x-exit.turnX-progress*dx,y-exit.turnY-progress*dy);
        float weight=progress*Math.max(0,1-distance/Math.max(24,exit.clearWidth));
        return travelHeight(y,exit,weight);
    }

    private static Exit steps(int x,int y,int endX,int endY,int direction,int height,int width) {
        return new Exit(x,y,endX,endY,direction,height,width);
    }

    // Wide room atlas, then detail atlas, empty platform and the illustrated story panels.
    static final FloorPlan SHUTTER=floor(271,218,137,.60f,via(164,201,147,142),via(479,211,474,171));
    private static final FloorPlan[] ROOMS = {
        floor(278,204,76,0.32f,door(237,180,216,151,58,28),via(341,183,404,178)),
        floor(269,203,84,0.35f,via(213,171,166,151),via(335,192,409,182)),
        floor(273,198,86,0.36f,via(197,199,153,192),via(313,186,347,177)),
        floor(250,198,88,0.38f,via(159,183,100,181),door(329,160,352,117,73,35)),
        floor(291,218,88,0.46f,via(310,226,302,238),door(381,169,415,137,83,42)),
        floor(134,201,95,0.48f,via(119,180,146,154),via(171,168,204,128)),
        floor(241,200,88,0.4f,via(169,202,118,195),via(268,165,286,146)),
        floor(251,208,92,0.36f,steps(230,187,240,86,1,65,55),steps(275,185,265,87,1,65,55)),
        floor(328,210,86,0.32f,steps(322,181,230,122,1,78,45),steps(345,183,247,131,1,83,45)),
        floor(222,213,88,0.42f,via(164,181,93,174),via(316,177,401,156)),
        floor(245,202,88,0.36f,via(181,192,151,181),via(318,184,362,172)),
        floor(278,204,76,0.32f,door(237,180,216,151,58,28),via(341,183,404,178)),
        floor(246,223,144,0.62f,via(256,185,273,149),door(395,174,443,131,88,43)),
        floor(271,218,137,0.6f,via(207,193,145,150),via(339,192,397,172)),
        floor(241,212,155,0.62f,via(178,187,200,171),via(304,190,325,176)),
        floor(225,219,137,0.62f,via(98,181,82,114),via(356,173,429,113)),
        floor(324,224,148,0.67f,door(298,196,377,151,92,55),door(396,185,427,156,90,54)),
        floor(122,217,135,0.68f,door(160,181,211,145,77,45),door(165,176,232,133,69,36)),
        floor(246,225,170,0.7f,door(130,219,72,226,184,89),door(310,184,334,151,81,36)),
        floor(240,223,166,0.68f,via(273,203,285,177),door(356,199,389,173,144,96)),
        floor(211,229,149,0.52f,up(145,216,152,141),via(302,214,369,180)),
        floor(248,222,152,0.65f,via(137,195,70,175),via(359,207,438,171)),
        floor(227,196,145,0.56f,via(173,214,153,202),via(296,215,335,205)),
        floor(238,225,137,0.6f,via(144,190,75,145),door(283,202,293,173,98,39)),
        floor(277,202,78,0.35f,via(213,211,162,224),via(326,184,397,183)),
        // Paired gates, shutter, supply, final fork (left staircase/right office).
        floor(255,228,125,0.58f,via(130,193,148,104),via(383,193,362,104)),
        floor(252,207,134,0.6f,up(171,183,128,128),via(356,169,398,161)),
        floor(238,209,104,0.47f,via(185,199,153,178),via(277,187,304,167)),
        floor(183,238,103,0.42f,steps(101,173,75,111,1,68,41),door(279,231,418,179,92,58)),
        // Upper kiosk, speaker, pillar junction, view down to the lower mezzanine.
        floor(249,228,126,0.55f,door(122,211,96,175,82,46),door(396,207,431,167,76,42)),
        floor(228,228,122,0.54f,door(143,206,121,187,86,53),door(323,215,372,210,100,54)),
        floor(223,234,122,0.55f,via(139,216,162,168),door(331,225,383,204,94,53)),
        floor(363,215,117,0.48f,down(333,200,227,174),down(303,211,184,181)),
        // Maintenance walkway, far platform, switchback landing and service hall.
        floor(422,219,118,0.52f,door(409,193,430,154,77,42),door(427,181,443,148,71,38)),
        floor(339,223,121,0.6f,steps(354,164,347,127,1,72,42),door(298,185,304,161,83,41)),
        floor(255,210,110,0.42f,steps(177,151,135,101,1,57,36),steps(333,204,409,212,-1,75,45)),
        floor(201,226,119,0.5f,door(218,185,271,148,82,46),door(347,210,430,179,93,49))
    };
    static FloorPlan of(int view) { return ROOMS[view]; }
}
