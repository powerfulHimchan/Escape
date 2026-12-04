package com.powerfulhimchan.escape;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public final class CheckStage {
    private static void require(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        File dir=new File("app/src/main/res/drawable-nodpi");
        int[] top=new int[6];
        for (String name : new String[]{"walk","away","run","stair"}) {
            BufferedImage sheet=ImageIO.read(new File(dir,"motion_"+name+".png"));
            int size=sheet.getWidth()/6;
            require(size==128 && sheet.getHeight()==3*size,name+" grid");
            for (int row=0;row<3;row++) for (int frame=0;frame<6;frame++) {
                int first=size, last=-1;
                for (int y=0;y<size;y++) for (int x=0;x<size;x++) {
                    if ((sheet.getRGB(frame*size+x,row*size+y)>>>24)>80) {
                        first=Math.min(first,y); last=Math.max(last,y);
                    }
                }
                require(last>=size-5 && first<last,name+" foot registration");
                if (name.equals("stair") && row==2) top[frame]=first;
            }
        }
        FloorPlan floor=FloorPlan.SHUTTER;
        FloorPlan.Exit ramp=floor.second;
        float ratio=floor.actorHeight(ramp.endX,ramp.endY,floor.heightAt(ramp.endY))/floor.standingHeight;
        require(ratio>.75f && ratio<.90f,"open ramp should follow the hall perspective");
        require(ramp.onLastLeg((ramp.turnX+ramp.endX)/2f,(ramp.turnY+ramp.endY)/2f)
                && ramp.onLastLeg(ramp.endX,ramp.endY) && !ramp.onLastLeg(floor.x,floor.y),
                "continuing on the ramp must not send the actor back to the entrance");
        for (float decision : new float[]{0,.5f,.99999f,1}) {
            float previous=0;
            for (int ms=0;ms<=1750;ms++) {
                float p=ms/1750f, y=ShutterPass.y(p,floor.y);
                float drop=ShutterPass.drop(decision,y);
                require(drop>=previous,"shutter reversed");
                previous=drop;
                if (y>=ShutterPass.SILL-16 && y<=ShutterPass.SILL+3) {
                    int frame=ShutterPass.duckFrame(p,y);
                    require(frame>=0,"upright crossing");
                    float head=y-floor.heightAt(y)*(1-top[frame]/128f);
                    float blade=ShutterPass.TOP+(ShutterPass.SILL-ShutterPass.TOP)*drop;
                    require(head>=blade,"shutter meets traveller before trailing foot clears");
                }
            }
            require(previous==1,"shutter did not close after entry");
        }
        for (int view : new int[]{0,11,18,19,23,28,30,31,36}) {
            FloorPlan room=FloorPlan.of(view);
            FloorPlan.Exit door=view==0 || view==11 || view==18?room.first:room.second;
            require(door.clearHeight>0 && door.clearWidth>0,"missing door "+view);
            require(room.travelHeight(door.turnY,door,0)==room.heightAt(door.turnY),"jump on approach");
            float height=room.travelHeight(door.endY,door,1);
            require(height<=door.clearHeight*.87f && height*.60f<=door.clearWidth,"traveller exceeds portal "+view);
        }
        for (int view=0;view<=36;view++) {
            FloorPlan f=FloorPlan.of(view);
            for(FloorPlan.Exit e:new FloorPlan.Exit[]{f.first,f.second}) {
                for(int n=0;n<=100;n++) {
                    float t=n/100f,x=e.turnX+(e.endX-e.turnX)*t,y=e.turnY+(e.endY-e.turnY)*t;
                    float h=f.actorHeight(x,y,f.heightAt(y));
                    require(Float.isFinite(h) && h>0 && y-h>=0,"actor outside stage on route "+view);
                    if(e.clearWidth>0 && n==100)
                        require(h*.60f<=e.clearWidth && h<=e.clearHeight,"restored actor exceeds portal "+view);
                }
            }
        }
        FloorPlan landing=FloorPlan.of(35), kiosk=FloorPlan.of(29);
        require(landing.first.endY-landing.actorHeight(landing.first.endX,landing.first.endY,110)>=48,
                "head crosses painted landing lintel");
        require(kiosk.second.endY-kiosk.actorHeight(kiosk.second.endX,kiosk.second.endY,126)>=93,
                "head crosses right kiosk lintel");
        require(FloorPlan.of(30).second.endX<380 && FloorPlan.of(30).second.endY>=202,
                "resting on the speaker corridor door");
        FloorPlan glassHall=FloorPlan.of(4);
        for (FloorPlan.Exit exit : new FloorPlan.Exit[]{glassHall.first,glassHall.second}) {
            // Foot line of the painted partition runs from (184,249) to (342,151).
            for (int[] point : new int[][]{{glassHall.x,glassHall.y},{exit.turnX,exit.turnY},{exit.endX,exit.endY}})
                require(point[1]>249-(point[0]-184)*98/158f+5,"path crosses the glass partition");
        }
        FloorPlan gates=FloorPlan.of(25);
        for (FloorPlan.Exit e : new FloorPlan.Exit[]{gates.first,gates.second}) {
            float t=(174-e.turnY)/(float)(e.endY-e.turnY);
            float x=e.turnX+t*(e.endX-e.turnX);
            require((x>114 && x<149 || x>363 && x<399) && e.endY<150,"blocked gate lane");
        }
        System.out.println("Verified 72 registered poses, two traversable gates and shutter clearance from early input through deadline");
    }
}
