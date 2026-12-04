package com.powerfulhimchan.escape;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;
import org.json.JSONObject;

/** All actors, props and backgrounds use the same 512 x 256 stage. */
final class StationArt extends View {
    static final int ACTION_MS = 1250;
    private final Bitmap rooms, details, cast, steps, concourse, platform, landings, gateHall, counterHall, emptyBooth;
    private final Bitmap walkFrames, awayFrames, runFrames, stairFrames;
    private final Paint paint = new Paint();
    private final Rect source = new Rect();
    private final RectF target = new RectF();
    private static final int SHUTTER_TOP=ShutterPass.TOP, SHUTTER_SILL=ShutterPass.SILL;
    private static final float LAST_OPEN_DROP=ShutterPass.DECISION_DROP;
    private final Path gateFrontLeft=polygon(90,173,90,128,98,120,112,119,114,126,114,173);
    private final Path gateFrontRight=polygon(149,174,149,129,155,121,168,120,171,127,171,174);
    private final Path gateFrontLeftB=polygon(341,122,354,119,363,127,363,174,347,174,341,164);
    private final Path gateFrontRightB=polygon(399,121,410,119,422,128,423,174,404,174,399,164);
    private final Path trainOutline = polygon(60,130,65,121,124,98,132,91,160,82,172,83,
            188,77,191,70,220,59,232,59,260,49,273,49,289,43,303,49,322,62,
            322,129,116,202,102,202,62,186);
    private final Path trainBay = polygon(33,101,267,6,325,31,325,135,115,215,33,194);
    private final Path beam = polygon(8,-30,94,-27,58,-5);
    private final InteractionArt interactions=new InteractionArt();
    private final InteractionArt.Pickup[] choices=new InteractionArt.Pickup[2];
    private InteractionArt.Pickup selected;
    boolean pickups(JSONObject first,JSONObject second) {
        choices[0]=pickup(first); choices[1]=pickup(second);
        return choices[0]!=null || choices[1]!=null;
    }
    private InteractionArt.Pickup pickup(JSONObject option) {
        JSONObject data=option.optJSONObject("pickup");
        return data==null?null:new InteractionArt.Pickup(data);
    }
    private boolean photoFacesDoor;
    void choosePickup(int index) {
        photoFacesDoor=index==0;
        selected=index<0?null:choices[panel==2 ? 0 : index];
    }
    private String action = "hold";
    private String minseoAction = "hold", jianAction = "hold";
    private int setting;
    private int panel;
    private boolean close, minseo, jian, radio, lamp, hero;
    private boolean departing, arriving, emptyPlatform, atShutter, counterChoice, timedScene, callLight;
    private long entered, started = -1;
    private float closed, closedAtChoice;
    private boolean timing, enteringKiosk, opensDuringTimer;

    StationArt(Context context) {
        super(context);
        signs=new StationSigns(load(R.drawable.record_glyphs));
        rooms = load(R.drawable.station);
        details = load(R.drawable.detail);
        cast = load(R.drawable.cast);
        steps = load(R.drawable.cast_steps);
        concourse = load(R.drawable.concourse);

        platform = load(R.drawable.empty_platform);
        landings = load(R.drawable.landings);
        gateHall = load(R.drawable.gate_hall);
        emptyBooth = load(R.drawable.empty_booth);
        Bitmap counter=load(R.drawable.counter_hall);
        counterHall=counter.copy(Bitmap.Config.ARGB_8888,true);
        // Replace the painted handset and its shadow once, in the native artwork.
        Canvas counterCanvas=new Canvas(counterHall);
        counterCanvas.drawBitmap(counter,new Rect(554,169,571,202),new Rect(576,169,593,202),null);
        counter.recycle();
        walkFrames = load(R.drawable.motion_walk);
        awayFrames = load(R.drawable.motion_away);
        runFrames = load(R.drawable.motion_run);
        stairFrames = load(R.drawable.motion_stair);
        corridorDoor.setPolyToPoly(new float[]{386,80,446,86,446,186,386,178},0,
                new float[]{392,98,434,113,434,191,392,176},0,4);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private Bitmap load(int res) {
        return BitmapFactory.decodeResource(getResources(), res);
    }

    private static Path polygon(int... points) {
        Path p = new Path();
        p.moveTo(points[0], points[1]);
        for (int i=2; i<points.length; i+=2) p.lineTo(points[i], points[i+1]);
        p.close();
        return p;
    }

    private final StationSigns signs;
    private boolean hallEntrance, lockedHall, afterReset, inspectBoard;

    void storyTransition(boolean hall,boolean locked,boolean returning,boolean board) {
        hallEntrance=hall;
        lockedHall=locked;
        afterReset=returning;
        inspectBoard=board;
    }

    private void drawHallEntrance(Canvas c, boolean latched) {
        // The glass remains across the entire opening when the latch releases.
        prop(c,0x52597886,267,26,158,157);
        prop(c,0x708bafbd,271,34,3,140);
        prop(c,0x708bafbd,350,34,3,140);
        prop(c,0xff3b3c42,343,26,4,157);
        prop(c,0xff87827e,347,26,2,157);
        prop(c,0xff504e50,267,111,158,3);
        prop(c,0xffb3aaa0,267,111,158,1);
        prop(c,0xff2e3035,335,105,4,21);
        prop(c,0xffc6bba7,336,106,2,18);
        prop(c,0xff2e3035,354,105,4,21);
        prop(c,0xffc6bba7,355,106,2,18);
        prop(c,0xff322f30,340,32,15,5);
        prop(c,0xffb7afa1,latched ? 341 : 348,33,7,2);
        signs.clock(c,308,6,latched?15:16,true,latched);
    }

    private boolean officeCup, loweredCup, compareCup, acrossGlass;

    void storyDetails(boolean cup,boolean lowered,boolean compare,boolean distant) {
        officeCup=cup;
        loweredCup=lowered;
        compareCup=compare;
        acrossGlass=distant;
        glassNumber=distant;
    }

    private void drawOfficeCup(Canvas c,boolean low) {
        c.save(); c.translate(-8,19);
        paint.setAntiAlias(true);
        // Desk lamp at upper left. The notebook lies to the right of the glass.
        paint.setColor(0x66473430); c.drawOval(91,177,117,183,paint);
        paint.setColor(0xff816347); c.drawOval(87,174,114,181,paint);
        paint.setColor(low?0xffc1a77e:0xffb69b73); c.drawOval(87,173,114,179,paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.5f);
        paint.setColor(0xff967a5b); c.drawOval(104,158,113,169,paint);
        paint.setStrokeWidth(.7f); paint.setColor(0xffd9b98c); c.drawOval(104,157.8f,112.5f,168.2f,paint);
        paint.setStyle(Paint.Style.FILL);
        Path glassBody=new Path();
        glassBody.moveTo(91,156); glassBody.lineTo(107,156);
        glassBody.lineTo(105.5f,175); glassBody.quadTo(99,178,93,175); glassBody.close();
        paint.setShader(new android.graphics.LinearGradient(91,0,107,0,
                new int[]{0x9ccab58d,0x44564e4d,0x40564e4d,0x95847767},null,android.graphics.Shader.TileMode.CLAMP));
        paint.setColor(-1); c.drawPath(glassBody,paint); paint.setShader(null);
        c.save(); c.clipPath(glassBody);
        float level=low?170:162;
        paint.setColor(0x80796855); c.drawRect(91,level,108,177,paint);
        paint.setColor(0x999c9277); c.drawOval(91.5f,level-1.3f,106.8f,level+1.5f,paint);
        c.restore();
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(.9f); paint.setColor(0xffd2b58d);
        c.drawOval(91,153.8f,107,157.7f,paint);
        c.drawLine(92,157,93.8f,172,paint);
        paint.setStyle(Paint.Style.FILL);
        c.restore();

    }

    private boolean glassNumber;
    private String shotFocus="";
    void focusOn(String focus) {
        shotFocus=focus;
    }

    boolean hasDistantCompanion() { return acrossGlass; }
    int castMask() { return (minseo?1:0) | (jian?2:0); }
    void showShot(JSONObject shot,boolean lampOn,boolean lowWater,boolean radioOnCounter) {
        int view=shot.optInt("view"),cast=shot.optInt("cast");
        String focus=shot.optString("focus");
        boolean shutter="shutterClosed".equals(focus);
        boolean detail=view>=12 && view<24;
        int scene=view<24 ? view%12 : 0;
        boolean clue=focus.equals("record") || focus.equals("print") || focus.equals("desk");
        configure(scene,detail,(cast&1)!=0,(cast&2)!=0,radioOnCounter,lampOn,!clue && !focus.equals("inside"));
        close=detail && !(scene==10 && hero);
        panel=shutter?1:view>=25?view-25:-1;
        if (focus.equals("upperStairs")) panel=10;
        departing=focus.equals("departure");
        emptyPlatform=view==24;
        hallEntrance=shot.optBoolean("hall");
        acrossGlass=shot.optBoolean("glass");
        glassNumber=shot.optBoolean("glassNumber");
        officeCup=scene==2 && detail;
        loweredCup=lowWater;
        shotFocus=focus;
    }

    void configure(int scene, boolean closeUp, boolean withMinseo, boolean withJian,
                   boolean showRadio, boolean light, boolean showHero) {
        shotFocus="";
        glassNumber=false;
        hallEntrance=lockedHall=afterReset=inspectBoard=false;
        setting = scene;
        panel = -1;
        // The archive detail is a tabletop insert with no visible walking floor.
        close = (closeUp && !(scene==10 && showHero)) || scene == 5;
        minseo = withMinseo;
        jian = withJian;
        radio = showRadio;
        lamp = light;
        hero = showHero;
        entered = SystemClock.uptimeMillis();
        started = -1;
        selected=choices[0]=choices[1]=null;
        enteringKiosk = false;
        officeCup=loweredCup=compareCup=acrossGlass=false;
        departing = arriving = emptyPlatform = atShutter = counterChoice = timedScene = callLight = false;
        invalidate();
    }

    void stage(boolean departure, boolean arrival, boolean empty, boolean timed, boolean firstShutter, boolean calling, int journalPanel, boolean opening) {
        panel = journalPanel;
        opensDuringTimer = opening;
        departing = departure;
        arriving = arrival;
        emptyPlatform = empty;
        timedScene = timed;
        atShutter = timed && setting == 1;
        counterChoice = firstShutter;
        callLight = calling;
    }

    void enterKiosk() {
        enteringKiosk=carry==null || carry.optJSONArray("0")==null;
    }

    int actionDuration() {
        if (panel==2 && selected!=null) return 2450;
        if (action.equals("enterOffice") || action.equals("speakerStairs")) return 3000;
        if (action.equals("lightsOut")) return 430;
        if (counterChoice) return 1750;
        if (selected!=null) return 1650;
        return panel==10 || panel==3 && action.equals("runLeft") ? 1900 : ACTION_MS;
    }

    void countdown(long remaining, long total, boolean running) {
        timing = running;
        closed = remaining < 0 ? 0 : 1 - unit(remaining / (float) Math.max(1,total));
        invalidate();
    }

    void play(String motion, String companion, String rider) {
        minseoAction = companion;
        jianAction = rider;
        action = motion;
        closedAtChoice = closed;
        started = SystemClock.uptimeMillis();
        invalidate();
    }

    private static float unit(float p) { return Math.max(0,Math.min(1,p)); }
    private static float ease(float p) { p=unit(p); return p*p*(3-2*p); }

    private void bitmap(Canvas c, Bitmap b, int l, int t, int w, int h,
                        float x, float y, float dw, float dh) {
        source.set(l,t,l+w,t+h);
        target.set(x,y,x+dw,y+dh);
        paint.setColor(0xffffffff);
        c.drawBitmap(b,source,target,paint);
    }

    int viewId() {
        if (panel >= 0) return 25 + panel;
        if (departing || arriving || emptyPlatform) return 24;
        return setting + (close ? 12 : 0);
    }

    private final float[] actorX=new float[3],actorY=new float[3],actorH=new float[3];
    private final boolean[] facingLeft=new boolean[3];
    private JSONObject carry;
    private final java.util.ArrayList<InteractionArt.Pickup> visibleItems=new java.util.ArrayList<>();
    private int actorView=-1;

    JSONObject staging() {
        JSONObject stage=new JSONObject();
        Game.put(stage,"view",actorView);
        Game.put(stage,"ambient",Math.max(0,SystemClock.uptimeMillis()-entered));
        for(int i=0;i<3;i++) if(actorH[i]>0) {
            org.json.JSONArray a=new org.json.JSONArray();
            a.put(Math.round(actorX[i]*100)); a.put(Math.round(actorY[i]*100));
            a.put(Math.round(actorH[i]*100)); a.put(facingLeft[i]);
            Game.put(stage,String.valueOf(i),a);
        }
        org.json.JSONArray props=new org.json.JSONArray();
        for(InteractionArt.Pickup spot:visibleItems) {
            if(selected!=null && (spot==selected || selected.surface.equals("bin") && spot.surface.equals("bin"))) continue;
            props.put(spot.source);
        }
        Game.put(stage,"props",props);
        return stage;
    }
    void resumeStage(JSONObject previous) {
        carry=previous!=null && previous.optInt("view",-1)==viewId()?previous:null;
        if(carry!=null && shotFocus.isEmpty() && !inspectBoard && !afterReset)
            entered-=carry.optLong("ambient");
        visibleItems.clear();
        org.json.JSONArray props=carry==null?null:carry.optJSONArray("props");
        if(props!=null) for(int i=0;i<props.length();i++) {
            JSONObject data=props.optJSONObject(i);
            if(data!=null && (radio || !"radio".equals(data.optString("item")))) visibleItems.add(new InteractionArt.Pickup(data));
        }
        for(InteractionArt.Pickup authored:choices) if(authored!=null) {
            for(int i=visibleItems.size()-1;i>=0;i--)
                if(visibleItems.get(i).item.equals(authored.item)) visibleItems.remove(i);
            visibleItems.add(authored);
        }
        actorView=viewId();
        java.util.Arrays.fill(actorH,0);
    }
    private float coord(int who,int index,float fallback) {
        org.json.JSONArray actor=carry==null?null:carry.optJSONArray(String.valueOf(who));
        if(actor==null) return fallback;
        float x=actor.optInt(0)/100f,y=actor.optInt(1)/100f;
        FloorPlan f=currentFloor();
        FloorPlan.Exit corrected=null;
        if (viewId()==35 && x<149 && y<92) corrected=f.first;
        if (viewId()==29 && x>411 && y<160 || viewId()==30 && x>383 && y<199 ||
                viewId()==31 && x>409 && y<207 || viewId()==26 && x>446 && y<154) corrected=f.second;
        if (corrected!=null) {
            if(index==0) return corrected.endX;
            if(index==1) return corrected.endY;
            return f.travelHeight(corrected.endY,corrected,1);
        }
        if (index==2 && viewId()==26 && f.second.onLastLeg(x,y)) return f.heightAt(y);
        return actor.optInt(index)/100f;
    }
    private boolean orientation(int who) {
        org.json.JSONArray actor=carry==null?null:carry.optJSONArray(String.valueOf(who));
        return actor!=null && actor.optBoolean(3);
    }
    private void locate(int who,float x,float y,float h,boolean left) {
        actorX[who]=x; actorY[who]=y; actorH[who]=h; facingLeft[who]=left;
    }
    private void drawWindowLight(Canvas c, float x, int left, int right, int y) {
        if (x >= right || x + 13 <= left) return;
        c.save();
        c.clipRect(left, y, right, y + 3);
        paint.setColor(0x469c967c);
        c.drawRect(x, y, x + 13, y + 2, paint);
        c.restore();
    }

    private void fullImage(Canvas c, Bitmap image) {
        bitmap(c,image,0,0,image.getWidth(),image.getHeight(),0,0,512,256);
    }

    private void room(Canvas c) {
        if (panel == 0) { fullImage(c,gateHall); return; }
        if (panel == 1 || atShutter) { fullImage(c,counterHall); return; }
        if (panel >= 0) {
            int tile = panel < 4 ? panel : panel - 4;
            bitmap(c,panel < 4 ? concourse : landings,512*(tile%2)+2,256*(tile/2)+2,508,252,0,0,512,256);
            return;
        }
        if (departing || arriving || emptyPlatform) {
            bitmap(c,platform,0,0,512,256,0,0,512,256);
            return;
        }
        int tile = !close && setting == 4 ? 5 : setting;
        bitmap(c,close ? details : rooms,(tile%3)*512+2,(tile/3)*256+2,508,252,0,0,512,256);
    }

    View itemPicture(String item,JSONObject origin,boolean enlarged) {
        int defaultView=item.equals("radio")?26:item.equals("map")?29:item.equals("battery")?27:14;
        float defaultX=item.equals("radio")?389:item.equals("map")?120:item.equals("battery")?155:188;
        float defaultY=item.equals("radio")?124:item.equals("map")?217:item.equals("battery")?155:191;
        int view=origin==null?defaultView:origin.optInt("view",defaultView);
        float x=origin==null?defaultX:origin.optInt("x",(int)defaultX);
        float y=origin==null?defaultY:origin.optInt("y",(int)defaultY);
        return new View(getContext()) {
            @Override protected void onDraw(Canvas c) {
                float w=getWidth(),h=getHeight();
                float zoom=enlarged?Math.min(w/54,h/31):Math.min(w,h)/25;
                c.save(); c.translate(w/2,h/2); c.scale(zoom,zoom);
                if(enlarged) {
                    c.translate(-x,-y);
                    if(view==13 || view==26) fullImage(c,counterHall);
                    else if(view>=25 && view<=36) {
                        int panel=view-25,tile=panel<4?panel:panel-4;
                        bitmap(c,panel<4?concourse:landings,512*(tile%2)+2,256*(tile/2)+2,508,252,0,0,512,256);
                        if(panel==4) bareKioskTile(c);
                    } else if(view>=0 && view<24) {
                        int tile=view%12;
                        bitmap(c,view<12?rooms:details,512*(tile%3)+2,256*(tile/3)+2,508,252,0,0,512,256);
                    }
                    if(origin!=null && "bin".equals(origin.optString("surface")))
                        interactions.bin(c,new InteractionArt.Pickup(origin));
                    c.translate(x,y);
                }
                interactions.item(c,item,0,0); c.restore();
            }
        };
    }

    private void train(Canvas c, float elapsed) {
        float travel = departing ? ease((elapsed-1660)/2360) : 1-ease(elapsed/2350);
        if (travel >= 1) return;
        c.save();
        c.clipPath(trainBay);
        c.translate(-306*travel,110*travel);
        c.clipPath(trainOutline);
        bitmap(c,rooms,0,0,512,256,0,0,512,256);
        float gap = departing ? 1-ease((elapsed-850)/550) : ease((elapsed-2350)/480);
        if (gap > 0) {
            c.save();
            c.clipPath(door);
            c.drawColor(0xff242433);
            bitmap(c,rooms,201,96,15,63,201-16*gap,96,15,63);
            bitmap(c,rooms,216,93,14,63,216+16*gap,93,14,63);
            c.restore();
        }
        c.restore();
    }

    private final Path door = polygon(201,103,229,93,229,148,201,158);

    private void shutter(Canvas c, float amount) {
        // The compact roll at the lintel and the moving slats share the same material.
        float bottom=SHUTTER_TOP+(SHUTTER_SILL-SHUTTER_TOP)*amount;
        c.save();
        c.clipRect(40,SHUTTER_TOP,249,bottom);
        for (float y=bottom-13; y>SHUTTER_TOP-14; y-=13)
            bitmap(c,counterHall,64,72,306,17,40,y,209,13);
        if (amount>0) prop(c,0xff372c29,40,bottom-2,209,2);
        c.restore();
    }

    private void gateArm(Canvas c,int lane,float turn) {
        float hub=lane==0?111:363;
        paint.setStrokeWidth(1.9f);
        for (int i=0;i<3;i++) {
            double angle=i*2*Math.PI/3+turn*2*Math.PI/3;
            float tipX=hub+24+(float)Math.cos(angle)*9, tipY=134+(float)Math.sin(angle)*13;
            paint.setColor(0xff433e3c);
            c.drawLine(hub,134,tipX,tipY,paint);
            paint.setColor(0xffc9b99b);
            c.drawLine(hub,133,tipX,tipY-1,paint);
        }
        paint.setStrokeWidth(1);
    }

    private void gateHousing(Canvas c,Path housing) {
        c.save();
        c.clipPath(housing);
        fullImage(c,gateHall);
        c.restore();
    }

    // Only the hinged leaf moves. The narrow window to its right is fixed.
    private final Path officeDoor=polygon(390,84,427,88,427,182,390,176);
    private final float[] closedLeaf={390,84,427,88,427,182,390,176};
    private final float[] swungLeaf=closedLeaf.clone();
    private final Matrix leafTransform=new Matrix();
    private final Matrix corridorDoor=new Matrix();

    private void junctionFixtures(Canvas c) {
        // Use the same painted door at the earlier listening stop.
        c.save();
        c.clipPath(junctionDoor);
        c.concat(corridorDoor);
        bitmap(c,concourse,514,258,508,252,0,0,512,256);
        c.restore();
        signs.pillarAndSpeaker(c);
    }

    private final Path officeInteriorOpening=polygon(187,48,229,37,229,147,187,163);
    private void openOfficeDoor(Canvas c) {
        c.save();
        c.clipPath(officeInteriorOpening);
        // Seen from the office, the doorway frames the numbered pillar in the corridor.
        bitmap(c,landings,182,274,144,199,175,36,67,128);
        paint.setColor(0xff39322d);
        c.drawRect(201,78,212,88,paint);
        paint.setColor(0xffdfc798);
        paint.setTextSize(9);
        c.drawText("3",203,86,paint);
        c.restore();
    }

    private final Path junctionDoor=polygon(392,98,434,113,434,191,392,176);

    private void officeEntry(Canvas c,float p) {
        FloorPlan floor=currentFloor();
        FloorPlan.Exit exit=floor.second;
        float turn=interval(p,0,.19f);
        float approach=interval(p,.19f,.49f);
        float opening=interval(p,.53f,.75f);
        float crossing=interval(p,.75f,1);
        float x=mix(mix(floor.x,exit.turnX,turn),409,approach);
        float y=mix(mix(floor.y,exit.turnY,turn),182,approach);
        float h=floor.travelHeight(y,exit,approach);
        // Project the free edge into the room, leaving both hinge pins in place.
        double angle=opening*Math.toRadians(84);
        float depth=(float)Math.sin(angle);
        float edge=390+37*(float)Math.cos(angle)+8*depth;
        if (opening>0) {
            c.save();
            c.clipPath(officeDoor);
            bitmap(c,details,1024+295,59,114,137,387,80,52,108);
            swungLeaf[2]=swungLeaf[4]=edge;
            swungLeaf[3]=88+4*depth;
            swungLeaf[5]=182-15*depth;
            leafTransform.setPolyToPoly(closedLeaf,0,swungLeaf,0,4);
            c.concat(leafTransform);
            c.clipPath(officeDoor);
            bitmap(c,concourse,514,258,508,252,0,0,512,256);
            c.restore();
        }
        if (p<.49f) {
            person(c,0,x,y,h,approach>0?"awayRight":"runRight",turn+1.9f*approach,false);
        } else if (p<.75f) {
            float reach=interval(p,.49f,.53f)*(1-interval(p,.64f,.75f));
            shadow(c,x,y,h);
            interactions.stand(c,cast,x,y,h,false,mix(x-8,422-6*depth,reach),mix(y-24,138,reach));
        } else {
            // The right jamb gradually hides the actor as he turns into the office.
            c.save();
            c.clipRect(0,0,427,256);
            person(c,0,mix(x,448,crossing),mix(y,165,crossing),mix(h,h*.85f,crossing),
                    "awayRight",crossing*1.55f,false);
            c.restore();
        }
    }

    private final Path paperFootprint=polygon(103,219,117,209,142,215,130,226,110,225);
    private void bareKioskTile(Canvas c) {
        c.save(); c.clipPath(paperFootprint);
        bitmap(c,landings,81,208,38,19,103,208,38,19);
        c.restore();
    }
    private final Path supplyMap = polygon(251,77,350,55,350,131,251,154);

    private void fixtures(Canvas c, long now, float progress) {
        if (panel == 2) {
            float glow = started >= 0 && action.equals("insert") ? ease((progress-.95f)/.05f) : 0;
            c.save();
            c.clipPath(supplyMap);
            c.drawColor(((int)(195*(1-glow)) << 24) | 0x0013171b);
            c.restore();
        }
        if (!close || panel >= 0 || atShutter) return;
        if (setting == 2) {
            // Move the second hand on the clock above the dispatch console.
            double radians=(now-entered)/60000d*Math.PI*2;
            paint.setColor(0xff613728);
            c.drawLine(466,31,466+(float)Math.sin(radians)*12,31-(float)Math.cos(radians)*12,paint);
        } else if (setting == 5) {
            int signal=((now-entered)/680)%2==0 ? 0xffff5842 : 0xff9c3832;
            prop(c,signal,133,52,5,7);
            prop(c,signal,458,51,4,7);
        } else if (setting == 9) {
            // Fine rain crossing the shelter roof and reflections on the pavement.
            paint.setColor(0x748babc5);
            for(int i=0;i<18;i++) {
                float x=(i*113)%494+7;
                float y=(i*37+(now-entered)*.12f)%246;
                c.drawLine(x,y,x-1,y+4,paint);
            }
        }
    }

    private void timedFixture(Canvas c,float amount) {
        if (setting == 7) {
            // Glass leaves slide across the open street entrance. The street remains visible through them.
            float width = 153 * amount;
            paint.setColor(0x406a8290);
            c.drawRect(269,29,269+width,182,paint);
            prop(c,0xff3a3a40,267+width,29,3,153);
            prop(c,0xff5b5350,268,114,Math.round(width),3);
        } else if (setting == 6 || setting == 11) {
            boolean interior = setting == 6;
            int x = interior ? 1 : 275, y = interior ? 39 : 72;
            int w = interior ? 101 : 40, h = interior ? 213 : 105;
            float gap = (1-amount) * w * .5f;
            int tileX=(setting%3)*512, tileY=(setting/3)*256;
            c.save();
            c.clipRect(x,y,x+w,y+h);
            bitmap(c,details,interior ? 58 : 16,interior ? 133 : 24,85,73,x,y,w,h);
            bitmap(c,details,tileX+x,tileY+y,w/2,h,x-gap,y,w/2,h);
            bitmap(c,details,tileX+x+w/2,tileY+y,w-w/2,h,x+w/2+gap,y,w-w/2,h);
            c.restore();
        } else if (setting == 4) {
            // The shutter on the other side cuts off the view through the glass.
            c.save();
            c.clipPath(glass);
            c.translate(0,-224*(1-amount));
            paint.setColor(acrossGlass?0xff484650:0xa5484650);
            c.drawRect(48,-84,370,230,paint);
            paint.setColor(0x80545259);
            for (int y=-85;y<=230;y+=8) c.drawLine(48,y,370,y-90,paint);
            c.restore();
        } else if (setting==2 || setting==3 || setting==5 || setting==8 || setting==10) {
            int alpha = (int)(closed * (65+23*Math.cos(closed*30)));
            c.drawColor((alpha<<24) | 0x000a0e21);
        }
    }

    private final Path glass = polygon(53,1,366,48,366,143,53,251);

    private void prop(Canvas c, int color, float x, float y, int w, int h) {
        paint.setColor(color);
        c.drawRect(x,y,x+w,y+h,paint);
    }

    private void sprite(Canvas c, Bitmap sheet, int columns, int row, int frame,
                        float x,float y,float height,boolean left) {
        int size=sheet.getWidth()/columns;
        c.save();
        if (left) c.scale(-1,1,x,y);
        bitmap(c,sheet,frame*size,row*size,size,size,x-height/2,y-height,height,height);
        c.restore();
    }

    private void shadow(Canvas c,float x,float y,float h) {
        paint.setColor(0x60202434);
        c.drawOval(x-h*.13f,y-2,x+h*.13f,y+1,paint);
    }

    private void person(Canvas c,int who,float x,float y,float h,String pose,float cycle,boolean left) {
        if (viewId()==24 && !departing && !arriving) {
            // The diagonal platform edge and the opposite wall meet at the rear column.
            y=Math.max(y,Math.max(263-.40f*x, .45f*x-3));
        }
        h=currentFloor().actorHeight(x,y,h);
        c.save();
        clipArchitecture(c,x,y);
        drawPerson(c,who,x,y,h,pose,cycle,left);
        c.restore();
    }

    // Only the painted foreground between the viewer and the walkable lane masks an actor.
    private final Path kioskLintels=polygon(39,0,486,0,486,101,459,100,409,82,390,76,188,78,141,87,72,105,39,116);
    private final Path stairLintel=polygon(24,0,260,0,260,9,148,39,92,58,24,77);
    private final Path stairPost=polygon(83,87,94,85,124,119,125,171,116,175,116,126);
    private void clipArchitecture(Canvas c,float x,float y) {
        int view=viewId();
        if (view==29 && (x<135 || x>404) && y<191) c.clipPath(kioskLintels,android.graphics.Region.Op.DIFFERENCE);
        if (view==35 && x<211 && y<160) {
            c.clipPath(stairLintel,android.graphics.Region.Op.DIFFERENCE);
            c.clipPath(stairPost,android.graphics.Region.Op.DIFFERENCE);
        }
    }

    private void drawPerson(Canvas c,int who,float x,float y,float h,String pose,float cycle,boolean left) {
        locate(who,x,y,h,left);
        shadow(c,x,y,h);
        boolean retreat=pose.equals("backstep");
        if (pose.equals("walk") || retreat || pose.startsWith("run") || pose.startsWith("away")) {
            Bitmap sheet=pose.startsWith("run") ? runFrames : pose.startsWith("away") ? awayFrames : walkFrames;
            int frame=((int)(cycle*6)+who)%6;
            sprite(c,sheet,6,who,retreat?5-frame:frame,x,y,h,left);
            return;
        }
        if (who==0 && interactions.gesture(c,cast,pose,x,y,h,left,cycle)) return;
        boolean reach=pose.equals("pick");
        c.save();
        if (left) c.scale(-1,1,x,y);
        if (reach || pose.equals("signal") || pose.equals("push"))
            c.rotate((float)Math.sin(unit(cycle)*Math.PI)*(reach?10:-6),x,y);
        sprite(c,reach?steps:cast,3,reach?2:0,who,x,y,h,false);
        c.restore();
    }

    static boolean travels(String motion) {
        return motion.equals("waitThenAscend") || motion.equals("speakerStairs") || motion.equals("enterOffice") || motion.startsWith("run") || motion.startsWith("away") || motion.equals("ascend")
                || motion.equals("descend") || motion.equals("disembark") || motion.equals("backstep")
                || motion.equals("left") || motion.equals("right");
    }

    private void stairPerson(Canvas c,float x,float y,float height,float along,int direction,boolean left) {
        height=currentFloor().actorHeight(x,y,height);
        c.save();
        clipArchitecture(c,x,y);
        locate(0,x,y,height,left);
        shadow(c,x,y,height);
        int frame=(int)(along*18)%6;
        sprite(c,stairFrames,6,direction>0?0:1,frame,x,y,height,left);
        c.restore();
    }

    private FloorPlan currentFloor() {
        return atShutter || panel==1 ? FloorPlan.SHUTTER : FloorPlan.of(viewId());
    }

    private FloorPlan.Exit exitFor(FloorPlan floor,String cue,boolean trainPass) {
        boolean first = cue.endsWith("Left") || cue.equals("left") || cue.equals("ascend") || cue.equals("waitThenAscend");
        // A single doorway serves both choices at the street and train thresholds.
        if ((setting==7 && close || setting==11) && panel < 0) first = setting==11 && !close;
        if (setting==6 && (trainPass || cue.equals("disembark") || cue.equals("awayLeft"))) first=true;
        if (panel==2 || panel==4) first=cue.equals("pick");
        if (cue.equals("backstep")) first=false;
        if ((panel==5 || panel==6) && cue.equals("runRight")) first=true;
        return first ? floor.first : floor.second;
    }

    private void companion(Canvas c, int who, float x, boolean acting, String cue, float p, boolean trainPass) {
        String pose = acting ? cue : "hold";
        FloorPlan floor=currentFloor();
        if (pose.equals("backstep") && (setting==11 || setting==6 || atShutter)) {
            float t=interval(p,0,.72f);
            float y=188+10*t;
            person(c,who,x-18*t,y,floor.heightAt(y)*(who==1?.94f:.98f),pose,t*.8f,false);
            return;
        }
        FloorPlan.Exit exit=exitFor(floor,pose,trainPass);
        float y=emptyPlatform ? (who==1?193:231) : 188;
        if(emptyPlatform) x=who==1?318:207;
        x=coord(who,0,x); y=coord(who,1,y);
        if (pose.equals("catchUp")) {
            float t=ease(p);
            float endY=mix(y,211,t);
            person(c,who,mix(x,249,t),endY,floor.heightAt(endY)*.98f,"walk",t*1.2f,false);
            return;
        }
        // Follow through the same opening a fraction of a stride behind the leader.
        float along=travels(pose)?ease((p-.10f*who)/(1-.10f*who)):0;
        boolean direct=exit.onLastLeg(x,y);
        float turnX=direct?x:exit.turnX, turnY=direct?y:exit.turnY;
        float turn=Math.min(1,along*2), through=direct?along:Math.max(0,along*2-1);
        float endX=x+(turnX-x)*turn+(exit.endX-turnX)*through;
        float endY=y+(turnY-y)*turn+(exit.endY-turnY)*through;
        boolean left=through>0?exit.endX<turnX:turnX<x;
        float h=floor.travelHeight(endY,exit,through)*(who==1?.94f:.98f);
        float distance=turn*(float)Math.hypot(turnX-x,turnY-y)
                +through*(float)Math.hypot(exit.endX-turnX,exit.endY-turnY);
        if (travels(pose) && Math.hypot(x-exit.endX,y-exit.endY)<1) {
            pose="hold"; left=orientation(who);
        }
        person(c,who,endX,endY,along==0?coord(who,2,h):h,pose,travels(pose)?distance/(floor.standingHeight*.75f):p,along>0?left:orientation(who));
    }

    private static float mix(float a,float b,float t) { return a+(b-a)*t; }

    private static float interval(float p,float start,float end) {
        return ease((p-start)/(end-start));
    }

    private boolean crossingGroup() {
        return crosses(action) || minseo && crosses(minseoAction) || jian && crosses(jianAction);
    }

    private static boolean crosses(String cue) {
        return travels(cue) && !cue.equals("backstep");
    }

    // The timer leaves a person-sized opening until the decision is resolved. On a
    // crossing, the last traveller completes their path before the door can shut.
    private float doorAmount(float p,boolean acting) {
        float selected=acting?closedAtChoice:closed;
        if (opensDuringTimer) return 1-mix(selected,1,acting?interval(p,0,.25f):0);
        float initial=selected*LAST_OPEN_DROP;
        if (!acting) return initial;
        return mix(initial,1,interval(p,crossingGroup()?.82f:0,1));
    }

    private static final float CONTACT=.62f;
    private void looseItems(Canvas c,float pickupTime) {
        if ((panel==1 || atShutter) && radio && (selected==null || !selected.item.equals("radio") || pickupTime<CONTACT))
            interactions.item(c,"radio",389,124);
        for (InteractionArt.Pickup spot:visibleItems) {
            if ((panel==1 || atShutter) && spot.item.equals("radio")) continue;
            if (spot.surface.equals("bin")) interactions.bin(c,spot);
            if (spot!=selected || pickupTime<CONTACT) {
                if (spot.surface.equals("envelope")) {
                    c.save(); c.rotate(-10,spot.x,spot.y);
                    prop(c,0xff8b6d4d,spot.x-7,spot.y-4,14,8);
                    paint.setColor(0xffc6a97e);
                    c.drawLine(spot.x-7,spot.y-4,spot.x,spot.y+1,paint);
                    c.drawLine(spot.x,spot.y+1,spot.x+7,spot.y-4,paint); c.restore();
                } else interactions.item(c,spot.item,spot.x,spot.y);
            }
        }
    }

    private static final float PICK_ANGLE=-47;
    private static final float PICK_HAND_X=InteractionArt.ELBOW_X-26*(float)Math.sin(Math.toRadians(PICK_ANGLE));
    private static final float PICK_HAND_Y=InteractionArt.ELBOW_Y+26*(float)Math.cos(Math.toRadians(PICK_ANGLE));
    private float pickupHeight() {
        FloorPlan floor=currentFloor();
        if(selected.low()) {
            float y=(selected.y+59f/256*(floor.standingHeight-floor.y*floor.depthScale))
                    /(1-59f/256*floor.depthScale);
            return floor.heightAt(y);
        }
        return Math.min(floor.heightAt(selected.feetY),(selected.feetY-selected.y)*256/(256-PICK_HAND_Y));
    }
    private float pickupFeetX() {
        if(selected.low()) return selected.x+88f/256*pickupHeight();
        return selected.x-(selected.x<selected.feetX?-1:1)*(PICK_HAND_X-128)*pickupHeight()/256;
    }
    private float pickupFeetY() {
        return selected.y+(selected.low()?59:256-PICK_HAND_Y)*pickupHeight()/256;
    }
    private void collect(Canvas c,float t) {
        InteractionArt.Pickup spot=selected;
        FloorPlan floor=currentFloor();
        boolean low=spot.low(),left=low || spot.x<spot.feetX;
        float angle=PICK_ANGLE,rad=(float)Math.toRadians(angle);
        float footX=pickupFeetX(),footY=pickupFeetY(),height=pickupHeight();
        float along=interval(t,0,.36f);
        float x=mix(coord(0,0,floor.x),footX,along), y=mix(coord(0,1,floor.y),footY,along);
        if (t<.36f) {
            person(c,0,x,y,mix(coord(0,2,floor.standingHeight),height,along),"walk",along*1.5f,footX<coord(0,0,floor.x));
            return;
        }
        if (panel==4 && t>.90f) {
            float exit=interval(t,.90f,1);
            x=mix(x,floor.first.endX,exit); y=mix(y,floor.first.endY,exit);
            person(c,0,x,y,floor.heightAt(y),"awayLeft",exit,true); return;
        }
        float reach=interval(t,.36f,CONTACT)*(1-interval(t,CONTACT,.9f));
        float restX=x+(left?1:-1)*height*.105f,restY=y-height*.3125f;
        float handX=mix(restX,spot.x,reach),handY=mix(restY,spot.y,reach);
        shadow(c,x,y,height);
        if (low && reach>.01f) {
            float crouchH=height*(.78f+.22f*reach);
            sprite(c,steps,3,2,0,x,y,crouchH,left);
            handX=x-88f/256*crouchH; handY=y-59f/256*crouchH;
        } else if(low) sprite(c,cast,3,0,0,x,y,height,left);
        else {
            interactions.pickupPose(c,cast,x,y,height,left,angle*reach);
            float bend=rad*reach;
            handX=x+(left?-1:1)*(InteractionArt.ELBOW_X-26*(float)Math.sin(bend)-128)*height/256;
            handY=y+(InteractionArt.ELBOW_Y+26*(float)Math.cos(bend)-256)*height/256;
        }
        locate(0,x,y,height,left);
        if (t>=CONTACT && t<.9f) interactions.item(c,spot.item,handX,handY);
        if (action.equals("loadRadio") && t>=CONTACT) interactions.item(c,"radio",restX,restY+4);
    }

    private void supplyAction(Canvas c,float p) {
        if (p<=.55f) {
            collect(c,p/.55f);
            return;
        }
        boolean insert=action.equals("insert");
        float walk=interval(p,.55f,insert?.83f:1);
        float x=mix(pickupFeetX(),insert?300:433,walk);
        float y=mix(pickupFeetY(),insert?178:163,walk);
        float h=currentFloor().heightAt(y);
        if (insert && p>.83f) {
            float reach=interval(p,.83f,.95f);
            float gx=mix(x+10,314,reach),gy=mix(y-h*.32f,136,reach);
            shadow(c,x,y,h);
            interactions.stand(c,cast,x,y,h,false,gx,gy);
            if(p<.95f) interactions.item(c,"battery",gx,gy);
        } else {
            person(c,0,x,y,h,"walk",walk*(insert?2:4),false);
            if(insert) interactions.item(c,"battery",x+h*.10f,y-h*.32f);
        }
    }

    private void counterSequence(Canvas c,float p,boolean acting) {
        FloorPlan floor=currentFloor();
        float x=floor.x,y=floor.y;
        boolean running=acting && action.startsWith("run");
        boolean pickup=acting && selected!=null;
        float from=(acting?closedAtChoice:closed)*LAST_OPEN_DROP;
        float drop=from;
        int duck=-1;
        String pose="hold";
        float cycle=0;
        boolean left=false;
        if (running) {
            x=ShutterPass.x(p,floor.x);
            y=ShutterPass.y(p,floor.y);
            left=true;
            pose="runLeft";
            cycle=2*interval(p,0,.34f)+interval(p,.34f,.90f);
            duck=ShutterPass.duckFrame(p,y);
            drop=ShutterPass.drop(closedAtChoice,y);
        } else if (acting) {
            drop=mix(from,1,interval(p,0,.51f));
            float toRamp=interval(p,pickup?.54f:0,pickup?.81f:.69f);
            float inside=interval(p,pickup?.81f:.69f,1);
            float counterX=pickup?pickupFeetX():x;
            float counterY=pickup?pickupFeetY():y;
            x=mix(mix(counterX,floor.second.turnX,toRamp),floor.second.endX,inside);
            y=mix(mix(counterY,floor.second.turnY,toRamp),floor.second.endY,inside);
            pose=inside>0?"awayRight":"runRight";
            cycle=2*toRamp+inside;
            left=inside>0;
        }
        shutter(c,drop);
        float collectTime=pickup?unit(p/.54f):0;
        if (radio) looseItems(c,collectTime);
        if (pickup && p<=.54f) { collect(c,collectTime); return; }
        boolean behind=running && y<SHUTTER_SILL-9;
        c.save();
        if (behind) c.clipRect(40,SHUTTER_TOP,249,SHUTTER_SILL);
        float h=floor.heightAt(y);
        if (duck>=0) {
            shadow(c,x,y,h);
            sprite(c,stairFrames,6,2,duck,x,y,h,left);
        } else person(c,0,x,y,h,pose,cycle,left);
        c.restore();
        if (behind) shutter(c,drop);
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        long now=SystemClock.uptimeMillis();
        float elapsed=now-entered;
        float p=started<0 ? 0 : unit((now-started)/(float)actionDuration());
        boolean acting=started>=0;
        c.save();
        c.scale(getWidth()/512f,getHeight()/256f);
        if (inspectBoard) {
            signs.board(c,unit(elapsed/780f));
            c.restore();
            if (elapsed<780) postInvalidateOnAnimation();
            return;
        }
        if (shotFocus.equals("desk")) {
            fullImage(c, emptyBooth);
            c.restore();
            return;
        }
        if (shotFocus.equals("nightRide")) {
            room(c);
            // Passing tunnel lights are seen only through the dark window glass.
            float x = (elapsed % 2600f) / 2600f * 220f - 16f;
            drawWindowLight(c, x, 63, 87, 89);
            drawWindowLight(c, x, 153, 181, 94);
            drawWindowLight(c, x, 201, 225, 95);
            c.restore();
            postInvalidateDelayed(65);
            return;
        }
        boolean record=shotFocus.equals("record");
        boolean handprint=shotFocus.equals("print");
        if (record || handprint) {
            int width=record?83:139;
            c.scale(512f/width,512f/width);
            c.translate(record?-375:-14,record?-63:-81);
        }
        room(c);
        if (panel==0) bitmap(c,emptyBooth,412,153,377,309,237,77,37,36);
        if (panel==6) junctionFixtures(c);
        if (shotFocus.equals("officeDoorway")) openOfficeDoor(c);
        if (record) signs.gateRecord(c,elapsed);
        if (shotFocus.equals("shutterClosed")) shutter(c,1);
        if (departing) signs.distantLamp(c);
        if (departing || emptyPlatform) {
            c.save();
            c.translate(327,76);
            c.scale(.47f,.47f);
            signs.clock(c,0,0,11,false,false);
            c.restore();
        }
        fixtures(c, now, p);
        if (hallEntrance) drawHallEntrance(c,lockedHall && (!acting || p<.58f));
        if (!counterChoice) {
            if (panel==4) {
                signs.kioskHallArrow(c);
                // Restore bare tile beneath the folded map painted into the kiosk panel.
                bareKioskTile(c);
            }
            looseItems(c,selected==null?0:panel==2?p/.55f:p);
        }
        if (officeCup) drawOfficeCup(c,loweredCup || compareCup && acting && action.equals("cup") && p>.72f);
        if(glassNumber && setting==4) {
            paint.setTextSize(8); paint.setColor(0xffb6a58c); c.drawText("3",337,58,paint);
        }
        if (glassNumber && !timedScene && !acrossGlass && setting==4) timedFixture(c,1);
        if (acrossGlass) {
            c.save();
            c.clipPath(glass);
            boolean leaving=acting && minseoAction.startsWith("away");
            float along=leaving?ease(p):0;
            person(c,1,190+210*along,151-51*along,69-12*along,
                    acting?minseoAction:"hold",leaving?2*along:p,false);
            c.restore();
        }

        if(departing || arriving) train(c,elapsed);
        float door=doorAmount(p,acting);
        boolean trainPass = acting && !timedScene && close && panel<0
                && (setting==6 || setting==11) && crossingGroup();
        if (trainPass) {
            door=1-interval(p,0,.26f)+interval(p,.84f,1);
            timedFixture(c,door);
        }
        if (timedScene && !atShutter && !emptyPlatform) {
            if (close && panel < 0 && !hallEntrance) timedFixture(c,door);
            else c.drawColor(((int)(closed*47) << 24) | 0x000a1020);
        }
        if((callLight && panel < 4) || atShutter) {
            boolean on=((int)elapsed/460)%2==0;
            if(atShutter) prop(c,on?0xffff9d54:0xffc94428,273,66,4,5);
            else if(setting==2) prop(c,on?0xffffaa68:0xff87392c,close?410:300,close?86:89,4,3);
            else if(panel==3) prop(c,on?0xffff8546:0xffab371f,455,106,6,6);
        }
        if (atShutter && !counterChoice) shutter(c,door);
        if(panel==5 && acting && action.equals("speakerStairs")) {
            if (p<.38f) {
                float t=interval(p,.10f,.38f);
                FloorPlan f=currentFloor();
                float x=mix(coord(0,0,f.x),151,t),y=mix(coord(0,1,f.y),185,t);
                person(c,0,x,y,f.heightAt(y),t==0?"hold":"awayLeft",t*1.7f,true);
            } else {
                panel=10;
                room(c);
                FloorPlan f=currentFloor();
                float t=interval(p,.38f,.56f),up=interval(p,.56f,.96f);
                float x=mix(mix(231,f.first.turnX,t),f.first.endX,up),y=mix(mix(199,f.first.turnY,t),f.first.endY,up);
                if(up==0) person(c,0,x,y,f.heightAt(y),"awayLeft",t,true);
                else stairPerson(c,x,y,f.heightAt(y),up,1,true);
                actorView=viewId();
                panel=5;
            }
            c.restore(); if(p<1) postInvalidateOnAnimation(); return;
        }
        if (panel==3 && acting && action.equals("enterOffice")) {
            officeEntry(c,p);
            c.restore();
            if (p<1) postInvalidateOnAnimation();
            return;
        }
        if (counterChoice) {
            counterSequence(c,p,acting);
            c.restore();
            if (acting && p<1 || timing) postInvalidateOnAnimation();
            return;
        }
        // Leave the tail of the action for door motion after the last foot is through.
        float travelTime = (timedScene || trainPass) && acting && crossingGroup() ? unit(p/.82f) : p;
        FloorPlan floor = currentFloor();
        float x=coord(0,0,floor.x), y=coord(0,1,floor.y), walk=p;
        FloorPlan.Exit passage=null;
        float approach=0;
        String pose="hold";
        boolean left=orientation(0);
        int stair=0;
        if (shotFocus.equals("officeDoorway") || shotFocus.equals("intercom")) {
            boolean doorway=shotFocus.equals("officeDoorway");
            float targetX=doorway?242:326, targetY=doorway?173:190;
            float t=acting?1:interval(elapsed,0,650);
            left=doorway;
            if (!acting && t<1 && Math.hypot(targetX-x,targetY-y)>2) {
                pose="walk"; walk=t*1.4f; left=targetX<x;
            }
            x=mix(x,targetX,t); y=mix(y,targetY,t);
            if (acting && doorway) left=photoFacesDoor;
        } else if (shotFocus.equals("stairTop")) {
            x=floor.first.endX; y=floor.first.endY; left=true;
        } else if (shotFocus.equals("officeThreshold")) {
            x=204; y=168;
        } else if (shotFocus.equals("officeSpeaker")) {
            x=floor.second.endX; y=floor.second.endY; passage=floor.second; approach=1;
        } else if (shotFocus.equals("returnToPillar") || shotFocus.equals("pillarCover")) {
            float retreat=shotFocus.equals("pillarCover") ? 1 : interval(elapsed,220,1500);
            x=mix(floor.second.endX,312,retreat); y=mix(floor.second.endY,201,retreat);
            passage=floor.second; approach=1-retreat;
            if (retreat>0 && retreat<1) { left=true; pose="walk"; walk=retreat*1.7f; }
        }
        if(departing) {
            float step=ease(elapsed/780);
            x=219+22*step; y=148+31*step;
            pose=elapsed<780?"walk":elapsed<1660?"inspect":"hold"; walk=elapsed<780 ? step*1.25f : unit(elapsed/1660);
        }
        if (enteringKiosk && !acting && elapsed<860) {
            float t=ease(elapsed/860);
            // Both lower paths meet on the near landing; the side passages lead onward.
            x=mix(225,x,t);
            y=mix(244,y,t);
            pose="awayRight";
            left=false;
            walk=t*1.8f;
        }
        if(acting) {
            FloorPlan.Exit exit=exitFor(floor,action,trainPass);
            boolean fixture=panel==2;
            boolean travel=travels(action) || fixture || panel==4 && action.equals("pick");
            pose=action;
            if ((panel==5 || panel==6) && action.equals("backstep")) {
                float t=interval(p,.70f,1);
                x=mix(x,panel==5?191:304,t); y=mix(y,211,t);
                pose=t>0?"walk":"hold"; left=true; walk=t*.65f;
            } else if (action.equals("backstep") && (setting==11 || setting==6 || atShutter)) {
                float retreat=interval(p,0,.72f);
                x-=18*retreat;
                y+=10*retreat;
                walk=retreat*.8f;
            } else if(action.equals("guideExit")) {
                float f=ease(p);
                x=mix(x,345,f); y=mix(y,181,f);
                pose="awayRight"; walk=f*1.4f;
            } else if(travel && Math.hypot(x-exit.endX,y-exit.endY)<1) {
                pose=fixture?action:"hold";
            } else if(travel) {
                boolean direct=exit.onLastLeg(x,y);
                float turnX=direct?x:exit.turnX, turnY=direct?y:exit.turnY;
                float t=action.equals("waitThenAscend") ? interval(p,.48f,1) : ease(unit(travelTime/(fixture ? .74f : 1f)));
                float length1=(float)Math.hypot(turnX-x,turnY-y);
                float length2=(float)Math.hypot(exit.endX-turnX,exit.endY-turnY);
                float corner=length1/Math.max(.001f,length1+length2);
                boolean last=t>=corner;
                float f=last ? (t-corner)/Math.max(.001f,1-corner) : t/Math.max(.001f,corner);
                passage=exit;
                approach=last?f:0;
                float ax=last?turnX:x, ay=last?turnY:y;
                float bx=last?exit.endX:turnX, by=last?exit.endY:turnY;
                left=bx<ax;
                x=ax+(bx-ax)*f;
                stair=last ? exit.stairs : 0;
                float strides=f*6;
                float lift=stair==0 ? f : ((int)strides+ease(strides-(int)strides))/6f;
                y=ay+(by-ay)*lift;
                walk=t*(length1+length2)/(floor.standingHeight*(action.startsWith("run")?.92f:.75f));
                if (stair!=0) walk=f;
                if (action.equals("backstep")) left=!left;
                if (fixture && p>=.74f) { pose=action; walk=unit((p-.74f)/.26f); }
                else if (action.equals("backstep")) pose="backstep";
                else if (action.startsWith("run")) pose=action;
                else pose=t==0?"hold":by<ay-7?"awayRight":"walk";
            } else if(action.equals("pace")) {
                float out=p<.5f?2*p:2*(1-p);
                x=mix(floor.x,floor.second.turnX,ease(out)*.42f);
                y=mix(floor.y,floor.second.turnY,ease(out)*.42f);
                left=(floor.second.turnX<floor.x)!=(p>=.5f); pose="walk"; walk=p*2.5f;
            }
        }
        if (panel==0) {
            int lane=action.endsWith("Left")?0:1;
            if (!acting || lane!=0 || y>=179) gateArm(c,0,0);
            if (!acting || lane!=1 || y>=179) gateArm(c,1,0);
        }
        if (compareCup && !acting && elapsed<680) {
            float t=ease(elapsed/680);
            x=mix(204,floor.x,t); y=mix(149,floor.y,t); pose="walk"; walk=t*1.4f;
        }
        if (compareCup && acting && action.equals("cup")) {
            float t=interval(p,0,.62f);
            x=mix(floor.x,119,t); y=mix(floor.y,203,t); left=true;
            pose=p<.62f?"walk":"cup"; walk=p<.62f?1.5f*t:unit((p-.62f)/.38f);
        }
        if (shotFocus.equals("meetingLanding")) {
            x=242; y=212; left=true;
            person(c,1,205,207,floor.heightAt(207)*.94f,"hold",0,false);
        } else if(minseo && !acrossGlass) companion(c,1,setting==5?172:309,acting,minseoAction,travelTime,trainPass);
        if(jian) companion(c,2,164,acting,jianAction,travelTime,trainPass);
        if(lamp && setting==5){c.save();c.translate(x,y);paint.setColor(0x58ffe1a1);c.drawPath(beam,paint);c.restore();}
        if (hero && selected!=null && acting && panel==2) supplyAction(c,p);
        else if (hero && selected!=null && acting) collect(c,p);
        else if (hero) {
            float h=passage==null?floor.heightAt(y):floor.travelHeight(y,passage,approach);
            if (!acting && shotFocus.isEmpty() && !enteringKiosk && !compareCup && !departing) h=coord(0,2,h);
            if (stair == 0) person(c,0,x,y,h,pose,walk,left);
            else stairPerson(c,x,y,h,walk,stair,left);
        }
        if (panel==0 && acting) {
            int lane=action.endsWith("Left")?0:1;
            if (y<179) {
                gateHousing(c,lane==0?gateFrontLeft:gateFrontLeftB);
                gateHousing(c,lane==0?gateFrontRight:gateFrontRightB);
                gateArm(c,lane,interval(183-y,0,22));
            }
        }
        if ((timedScene || trainPass) && close && panel<0 && acting && crossingGroup() && p>=.82f) {
            if (atShutter) shutter(c,door);
            else if (setting==6 || setting==7 || setting==11) timedFixture(c,door);
        }
        if (shotFocus.equals("powerFlicker")) {
            float flicker=interval(elapsed,140,280)*(1-interval(elapsed,300,420));
            float dim=.40f*interval(elapsed,550,1150)+.37f*flicker;
            if (acting && action.equals("lightsOut")) dim=mix(.40f,1,ease(p));
            paint.setColor(((int)(dim*155))<<24);
            c.drawOval(101,125,124,146,paint);
            c.drawRect(383,69,406,93,paint);
            c.drawRect(411,77,435,100,paint);
            c.drawColor(((int)(dim*255))<<24);
        }
        boolean blackout=shotFocus.equals("blackout");
        if (blackout) c.drawColor(((int)(232*interval(elapsed,900,1650)))<<24);
        if (afterReset) c.drawColor(((int)(255*(1-interval(elapsed,0,490))))<<24);
        c.restore();
        if (((shotFocus.equals("intercom") || shotFocus.equals("officeDoorway")) && elapsed<650) ||
                (shotFocus.equals("powerFlicker") && elapsed<1150) || (shotFocus.equals("returnToPillar") && elapsed<1510) || (blackout && elapsed<1650) || (record && elapsed<5500) || (acting && p<1) || afterReset && elapsed<490 || compareCup && elapsed<680 || enteringKiosk && elapsed<860 || timing || (departing && elapsed<4100) || (arriving && elapsed<2900))
            postInvalidateOnAnimation();
        else if(close && setting==9) postInvalidateDelayed(80);
        else if(callLight || atShutter || close && (setting==2 || setting==5)) postInvalidateDelayed(420);
    }
}
