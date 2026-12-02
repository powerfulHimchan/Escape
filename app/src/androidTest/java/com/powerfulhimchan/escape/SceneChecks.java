package com.powerfulhimchan.escape;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import org.json.JSONArray;
import org.json.JSONObject;

/** Exercises the actual save and scene transitions for each choice, including deadlines. */
public final class SceneChecks extends Instrumentation {
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    @Override public void onStart() {
        Bundle result=new Bundle();
        try {
            Story story=new Story(getTargetContext());
            int count=0;
            for (JSONObject[] act : story.chapters) for (JSONObject chapter : act) {
                JSONArray beats=chapter.getJSONArray("beats");
                for (int step=0;step<beats.length();step++) {
                    JSONObject beat=beats.getJSONObject(step);
                    for (int option=beat.has("seconds")?-1:0;option<2;option++) {
                        checkChoice(story,chapter,step,option);
                        count++;
                    }
                }
            }
            for (String memory : story.endings.keySet()) {
                Game game=new Game(story,"",true);
                game.restartWithMemory(memory);
                for (int i=0;i<3;i++) game.continueScene();
                require(game.memoryBeat()!=null,memory);
                game.select(0,25,0);
                if (game.has("memoryExit")) {
                    require(game.step()==0 && game.memoryBeat()!=null,memory);
                    game.select(0,25,0);
                }
                require(game.currentShot()!=null,memory+" missing result");
            }
            runOnMainSync(this::checkCounterArtwork);
            result.putString("stream","Verified "+count+" choices and timeouts, save/resume, rewind and 11 memories");
            finish(Activity.RESULT_OK,result);
        } catch (Throwable t) {
            result.putString("stream",android.util.Log.getStackTraceString(t));
            finish(Activity.RESULT_CANCELED,result);
        }
    }

    private void checkCounterArtwork() {
        StationArt stage=new StationArt(getTargetContext());
        stage.layout(0,0,512,256);
        JSONObject shot=new JSONObject();
        Game.put(shot,"view",26);
        Game.put(shot,"focus","shutterClosed");
        android.graphics.Bitmap before=counter(stage,shot,true);
        android.graphics.Bitmap after=counter(stage,shot,false);
        android.graphics.Bitmap reopened=counter(stage,shot,false);
        int changed=0;
        for(int y=106;y<139;y++) for(int x=376;x<405;x++) {
            if(before.getPixel(x,y)!=after.getPixel(x,y)) changed++;
            require(after.getPixel(x,y)==reopened.getPixel(x,y),"handset reappeared on resume");
        }
        require(changed>40,"handset must leave the counter when acquired");
        // In the cleared native texture, the former antenna position is the same wall
        // as the adjacent patch. A second handset baked into the backdrop fails here.
        int antenna=after.getPixel(388,118),wall=after.getPixel(374,118);
        require(Math.abs(android.graphics.Color.red(antenna)-android.graphics.Color.red(wall))<26,
                "painted handset remains on the counter");
        before.recycle(); after.recycle(); reopened.recycle();
    }

    private static android.graphics.Bitmap counter(StationArt stage,JSONObject shot,boolean available) {
        stage.showShot(shot,false,false,available);
        stage.resumeStage(null);
        android.graphics.Bitmap frame=android.graphics.Bitmap.createBitmap(512,256,android.graphics.Bitmap.Config.ARGB_8888);
        stage.draw(new android.graphics.Canvas(frame));
        return frame;
    }

    private static void checkChoice(Story story,JSONObject chapter,int step,int option) throws Exception {
        Game g=new Game(story,"",true);
        Game.put(g.state,"page","choice");
        Game.put(g.state,"act",chapter.getInt("act"));
        Game.put(g.state,"branch",chapter.getInt("index"));
        Game.put(g.state,"step",step);
        JSONObject beat=g.beat();
        int view=beat.getInt("setting");
        String key=chapter.getString("key")+"/"+step+"/"+option;
        g.select(option,view,0);
        if(chapter.optString("key").equals("voice") && step==1) {
            JSONObject result=g.currentShot();
            require(result!=null && result.optBoolean("glass")== (option==0) &&
                    result.optInt("cast")==0,key+" glass corridor cast");
        }
        if(chapter.optString("key").equals("start") && step==3)
            require(g.currentShot().optInt("view")==35,key+" missing upper landing");
        if(chapter.optString("key").equals("office") && step==1 && option==0)
            require(g.state.getJSONObject("itemOrigins").getJSONObject("map").getInt("x")==196,key+" map origin");
        boolean board=g.page().equals("board");
        if (step+1<chapter.getJSONArray("beats").length() && !board &&
                view!=Story.beat(chapter,step+1).getInt("setting"))
            require(g.currentShot()!=null,key+" dropped departure");
        int frames=0;
        while (g.currentShot()!=null) {
            String text=g.currentShot().getString("text");
            require(!text.isEmpty() && !g.state.has("timeLeft"),key);
            g=new Game(story,g.serialize(),true);
            require(text.equals(g.currentShot().getString("text")),key+" lost saved scene");
            g.continueScene();
            require(++frames<=4,key+" did not advance");
        }
        if (g.page().equals("ending")) {
            require(frames>0,key+" missing final action");
            require(!g.endingRecord().getString("body").startsWith(g.last()+"\n\n"),key+" duplicate result");
        }
        require(g.state.getJSONArray("log").length()==1,key+" duplicate decision");
        require(g.rewindChoice() && g.page().equals("choice") && g.step()==step &&
                g.state.getJSONArray("log").length()==0 && g.state.getJSONObject("flags").length()==0,key+" rewind");
    }

    private static void require(boolean condition,String message) {
        if (!condition) throw new AssertionError(message);
    }
}
