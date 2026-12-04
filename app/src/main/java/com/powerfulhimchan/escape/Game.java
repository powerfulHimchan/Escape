package com.powerfulhimchan.escape;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Game {
    private static final String[] TURN_SIGNALS = {
            "radio", "poweredRadio", "poweredLamp", "map", "routeRecord", "mark", "proofPlace",
            "proofTime", "promise", "trust", "code", "warned", "riderHelp", "signal", "detour"
    };

    JSONObject state;
    JSONArray checkpoints;
    private final Story story;
    private final boolean debugRewind;
    private JSONArray previousChoices;

    Game(Story story, String saved, boolean debugRewind) {
        this.debugRewind = debugRewind;
        this.story = story;
        try {
            JSONObject root = new JSONObject(saved);
            state = root.getJSONObject("state");
            checkpoints = root.getJSONArray("checkpoints");
            previousChoices = debugRewind ? root.optJSONArray("previousChoices") : null;
            if (debugRewind && previousChoices == null) previousChoices = new JSONArray();
            if (!root.has("sceneVersion")) restoreGateResult();
            if (root.optInt("sceneVersion")<2) restoreOfficePowerShot();
        } catch (JSONException | RuntimeException invalidSave) {
            restart();
        }
    }

    private static final String POWER_WARNING="책상 위 탁상등이 한 번 깜빡였다. 방송 장비의 주황빛도 서서히 흐려졌다.";

    private void restoreOfficePowerShot() {
        if (act()!=2 || step()!=9 || !"office".equals(chapter().optString("key"))) return;
        JSONObject shot=currentShot();
        if (shot!=null && "남은 전원".equals(shot.optString("title")) && shot.optString("focus").isEmpty()) {
            put(shot,"focus","powerFlicker");
            String text=shot.optString("text").replace("고정 호출기의 위치","인터폰의 위치");
            put(shot,"text",text+"\n\n"+POWER_WARNING);
        }
    }

    private void restoreGateResult() {
        if (act()!=1 || step()!=1 || !"link".equals(state.optString("page"))) return;
        JSONArray log=state.optJSONArray("log");
        JSONObject lastEntry=log==null ? null : log.optJSONObject(log.length()-1);
        if (lastEntry==null) return;
        JSONObject first=Story.beat(chapter(),0);
        JSONObject ending=story.endings.get(state.optString("memory"));
        if (ending!=null) first=ending.optJSONObject(has("memoryExit")?"memoryExit":"memory");
        if (first==null) return;
        for (int i=0;i<2;i++) {
            JSONObject opt=Story.option(first,i);
            if (!opt.optString("effect").equals(lastEntry.optString("effect"))) continue;
            JSONObject frame=new JSONObject();
            put(frame,"title",opt.optString("resultTitle",first.optString("title")));
            put(frame,"text",opt.optString("after"));
            put(frame,"view",25);
            put(frame,"focus",opt.optString("focus"));
            put(state,"shots",new JSONArray().put(frame));
            put(state,"resultRead",true);
            return;
        }
    }

    void restart() {
        previousChoices = debugRewind ? new JSONArray() : null;
        state = new JSONObject();
        checkpoints = new JSONArray();
        put(state, "act", 1);
        put(state, "branch", 0);
        put(state, "step", 0);
        put(state, "page", "intro");
        put(state, "flags", new JSONObject());
        put(state, "log", new JSONArray());
        checkpoint();
    }

    static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException error) {
            throw new IllegalStateException(key, error);
        }
    }

    private static JSONObject copy(JSONObject object) {
        try {
            return new JSONObject(object.toString());
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    String serialize() {
        JSONObject root = new JSONObject();
        put(root,"sceneVersion",2);
        put(root, "state", state);
        put(root, "checkpoints", checkpoints);
        if (debugRewind) put(root, "previousChoices", previousChoices);
        return root.toString();
    }

    int act() { return state.optInt("act", 1); }
    int step() { return state.optInt("step"); }
    String page() { return currentShot()!=null ? "shot" : state.optString("page"); }

    JSONObject currentShot() {
        JSONArray frames=state.optJSONArray("shots");
        if (frames==null && "intro".equals(state.optString("page")))
            frames=chapter().optJSONArray("openingShots");
        return frames==null ? null : frames.optJSONObject(state.optInt("shotIndex"));
    }

    boolean resultRead() { return state.optBoolean("resultRead"); }
    JSONObject chapter() { return story.chapter(act(), state.optInt("branch")); }
    void restartWithMemory(String id) {
        restart();
        if (story.endings.containsKey(id)) put(state, "memory", id);
        checkpoint();
    }

    JSONObject memoryBeat() {
        if (act() != 1 || step() != 0 || !"choice".equals(page())) return null;
        JSONObject ending = story.endings.get(state.optString("memory"));
        if (ending == null) return null;
        return ending.optJSONObject(has("memoryExit") ? "memoryExit" : "memory");
    }

    JSONObject beat() {
        JSONObject memory = memoryBeat();
        if (memory!=null) return memory;
        JSONObject beat=Story.beat(chapter(),step());
        if (beat.has("stairs") && !has("speaker")) return beat.optJSONObject("stairs");
        return beat;
    }
    String last() { return state.optString("last"); }
    boolean has(String key) { return state.optJSONObject("flags").optBoolean(key); }
    private boolean ownsBattery() { return has("battery") && !has("poweredRadio") && !has("poweredLamp"); }

    void continueScene() {
        if (currentShot()!=null) {
            put(state,"shotIndex",state.optInt("shotIndex")+1);
            if (currentShot()!=null) return;
            if (!state.has("shots")) put(state,"page","choice");
            state.remove("shots");
            state.remove("shotIndex");
            return;
        }
        if ("intro".equals(page()) || "link".equals(page()) || "board".equals(page())) {
            put(state, "page", "choice");
        }
    }

    private void checkpoint() {
        try {
            checkpoints.put(act() - 1, copy(state));
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    boolean replay(int act) {
        JSONObject snapshot = checkpoints.optJSONObject(act - 1);
        if (snapshot == null) return false;
        if (debugRewind) previousChoices = new JSONArray();
        state = copy(snapshot);
        for (int i = checkpoints.length() - 1; i >= act; i--) checkpoints.remove(i);
        return true;
    }

    boolean canRewind() {
        return debugRewind && previousChoices.length() > 0;
    }

    private void rememberChoice() {
        // The choice log is append-only between rewinds. All snapshots share its prefix.
        JSONObject snapshot = copy(state);
        JSONArray log = (JSONArray) snapshot.remove("log");
        put(snapshot, "logLength", log.length());
        snapshot.remove("timeLeft");
        previousChoices.put(snapshot);
    }

    boolean rewindChoice() {
        if (!canRewind()) return false;
        JSONObject snapshot = (JSONObject) previousChoices.remove(previousChoices.length() - 1);
        JSONArray log = state.optJSONArray("log");
        int length = snapshot.optInt("logLength");
        snapshot.remove("logLength");
        while (log.length() > length) log.remove(log.length() - 1);
        put(snapshot, "log", log);
        state = snapshot;
        while (checkpoints.length() > act()) checkpoints.remove(checkpoints.length() - 1);
        return true;
    }

    String choiceLabel(int index) {
        JSONObject beat = beat();
        JSONObject option = Story.option(beat, index);
        if (index == 0 && "supply".equals(beat.optString("mode")) && has("radio"))
            return "건전지를 무전기에 넣고 호출을 받는다";
        if ("power".equals(beat.optString("mode"))) {
            if (index == 0 && (!has("radio") || !ownsBattery())) {
                return has("poweredRadio") ? "무전기의 신호를 확인한다" : "인터폰이 어디 있는지 확인한다";
            }
            if (index == 1 && (!has("lamp") || !ownsBattery())) {
                return has("poweredLamp") ? "손전등으로 모퉁이를 비춘다" : "비상등 아래에서 방향을 기억한다";
            }
        }
        String label = option.optString("label");
        String route = chapter().optString("key");
        if (act() == 5 && step() == 8) {
            if (index == 0 && "change".equals(route) && has("poweredRadio")) {
                return "무전기로 바뀐 합류 지점을 전한다";
            }
            if (index == 0 && "rescueDark".equals(route) && has("poweredLamp")) {
                return "손전등으로 길을 비추며 함께 나간다";
            }
            if (index == 0 && "dawn".equals(route) && !has("poweredRadio") && (!has("radio") || !ownsBattery())) {
                return "정류장으로 나가 약속한 소리를 기다린다";
            }
        }
        return label;
    }

    JSONObject linkView() {
        JSONObject views=chapter().optJSONObject("linkViews");
        return "link".equals(page()) && views!=null ? views.optJSONObject(String.valueOf(step())) : null;
    }

    // Re-read revised outcomes for an older save paused on a transition.
    String linkResult() {
        JSONObject previous=Story.beat(chapter(),step()-1);
        JSONArray log=state.optJSONArray("log");
        JSONObject entry=log.optJSONObject(log.length()-1);
        if (entry==null) return "";
        String effects=entry.optString("effect");
        if (previous.has("seconds") && effects.equals(previous.optString("timeoutEffect")))
            return previous.optString("timeout");
        for (int index=0;index<2;index++) {
            JSONObject choice=Story.option(previous,index);
            if (choice.optString("label").equals(entry.optString("label")) ||
                    effects.equals(choice.optString("effect"))) return choice.optString("after");
        }
        return last();
    }

    String tagNote() {
        if (has("junctionPhoto")) return "도윤은 갈림길 사진을 열었다. 기둥 번호 옆으로 꺾인 통로가 눈앞의 모퉁이와 같았다.";
        if (has("broadcastPhoto")) return "도윤은 ‘방송 시작’이라고 저장한 벽시계 사진을 열었다. 사진 속 바늘과 지금 시각을 비교했다.";
        boolean sketch=has("tagSketch"), time=has("tagTime");
        if (!sketch && !time) {
            JSONArray log=state.optJSONArray("log");
            for (int i=0;i<log.length();i++) {
                JSONObject entry=log.optJSONObject(i);
                if (entry.optInt("act")!=2) continue;
                String label=entry.optString("label");
                if (label.equals("표찰 한 칸에 위치를 그린다")) sketch=true;
                if (label.equals("표찰 한 칸에 정차 시각을 쓴다")) time=true;
            }
        }
        if (sketch) return "기록표에는 승강장까지 꺾어 가는 길이 그려져 있다. 도윤은 종이를 돌려 자기가 걸어온 방향에 맞췄다.";
        if (time) return "기록표에 적어 둔 00:11은 그대로다. 도윤은 지금 들리는 소리가 그때로부터 얼마나 뒤인지 가늠했다.";
        return "";
    }

    String timerClue() {
        if (act() == 5 && step() == 8 && "streetProof".equals(chapter().optString("key"))
                && (!has("proofPlace") || !has("proofTime"))) {
            return "기록에 장소나 시각이 빠져 있다. 출구를 건너면 지금 가진 자료만 보여줄 수 있다.";
        }
        return "";
    }

    String select(int index, int view, int cast) {
        if (debugRewind) rememberChoice();
        JSONObject ch = chapter();
        state.remove("resultRead");
        JSONObject beat = beat();
        boolean timeout = index < 0;
        int currentAct = act();
        boolean finalStep = step() == Story.LENGTHS[currentAct - 1] - 1;
        JSONObject option = timeout ? null : Story.option(beat, index);
        String label = timeout ? "시간 안에 고르지 못함" : choiceLabel(index);
        String aftermath = timeout ? beat.optString("timeout") : option.optString("after");
        String effects = timeout ? beat.optString("timeoutEffect") : option.optString("effect");
        JSONObject flags = state.optJSONObject("flags");
        boolean important = finalStep || timeout;
        String motion = "hold";
        if (index == 0 && finalStep && "dawn".equals(ch.optString("key"))
                && has("radio") && ownsBattery()) effects += ",poweredRadio";
        if (index == 0 && "supply".equals(beat.optString("mode")) && has("radio")) {
            effects = "battery,poweredRadio,signal";
            aftermath = "건전지를 밀어 넣자 무전기에서 구두 굽 소리와 짧은 숨소리가 들렸다. 도윤은 무전기를 쥐고 비품함을 떠났다.";
        }
        if ("powerRadio".equals(effects)) {
            if (has("radio") && ownsBattery()) {
                effects = "poweredRadio,signal";
            } else {
                effects = "signal";
                aftermath = has("poweredRadio") ? "작은 표시등이 깜박인다. 도윤은 같은 신호를 알아볼 수 있다."
                        : "인터폰의 위치를 기억해 두었다.";
            }
        } else if ("powerLamp".equals(effects)) {
            if (has("lamp") && ownsBattery()) {
                effects = "poweredLamp,darkRoute";
            } else {
                effects = "darkRoute";
                aftermath = has("poweredLamp") ? "켜고 끄는 불빛으로 벽의 꺾이는 부분을 확인했다."
                        : "비상등 아래에서 다음 모퉁이에 이르는 방향을 기억했다.";
            }
        }
        if ("powerFlicker".equals(beat.optString("resultFocus")))
            aftermath+="\n\n"+POWER_WARNING;
        if(option!=null && option.has("pickup")) {
            JSONObject origin=copy(option.optJSONObject("pickup"));
            String item=origin.optString("item");
            if(java.util.Arrays.asList(effects.split(",")).contains(item)) {
                put(origin,"view",view);
                JSONObject origins=state.optJSONObject("itemOrigins");
                if(origins==null) { origins=new JSONObject(); put(state,"itemOrigins",origins); }
                put(origins,item,origin);
            }
        }
        for (String name : effects.split(",")) {
            if (name.isEmpty()) continue;
            if ("run".equals(name) || "pick".equals(name)) {
                motion = "run".equals(name) ? (index == 1 ? "runRight" : "runLeft") : name;
                continue;
            }
            if (has(name)) continue;
            put(flags, name, true);
            for (String signal : TURN_SIGNALS) {
                if (signal.equals(name)) important = true;
            }
        }

        motion = option == null ? (currentAct == 1 ? "backstep" : "hold") : option.optString("motion", motion);
        if (index==0 && "supply".equals(beat.optString("mode")) && has("radio")) motion="loadRadio";
        boolean moved = StationArt.travels(motion) || view == 29 && motion.equals("pick")
                || view == 13 && motion.equals("pick");
        if (moved) put(state, "departedView", view);

        JSONObject entry = new JSONObject();
        put(entry, "act", currentAct);
        put(entry, "label", label);
        put(entry, "after", aftermath);
        put(entry, "important", important);
        put(entry, "fork", finalStep);
        put(entry, "effect", effects);
        state.optJSONArray("log").put(entry);
        put(state, "last", aftermath);
        state.remove("timeLeft");
        if ("memoryExit".equals(effects)) return motion;
        put(state,"returnItem",option!=null && option.optBoolean("returnItem"));
        if (option != null && option.has("ending")) {
            put(state, "ending", option.optString("ending"));
            put(state, "page", "ending");

        } else if (!finalStep) {
            put(state, "step", step() + 1);
            if (index==1 && "supply".equals(beat.optString("mode"))) put(state,"page","board");
            else if (ch.optJSONObject("links").has(String.valueOf(step()))) put(state, "page", "link");
        } else if (currentAct < 5) {
            put(state, "branch", state.optInt("branch") * 2 + index);
            put(state, "act", currentAct + 1);
            put(state, "step", 0);
            put(state, "page", "intro");
            checkpoint();
        } else {
            String ending = ch.optJSONArray("ends").optString(index);
            String route = ch.optString("key");
            if (index == 0 && "change".equals(route) && has("poweredRadio")) {
                ending = "together";
                aftermath = "민서는 무전으로 새 갈림길을 듣고 달려왔다. 둘은 같은 문을 건넜다.";
                put(entry, "after", aftermath);
            } else if (index == 0 && "streetProof".equals(route)
                    && (!has("proofPlace") || !has("proofTime"))) {
                ending = "receipt";
                aftermath = "두 사람은 지상에 나왔지만, 밖에서 확인할 수 있는 항목이 기록에 빠져 있었다.";
                put(entry, "after", aftermath);
            } else if ("dawn".equals(ending) && !has("poweredRadio") && (!has("radio") || !ownsBattery())) {
                put(flags, "outsideListener", true);
            }
            put(state, "last", aftermath);
            put(state, "ending", ending);
            put(state, "page", "ending");
        }
        queueResult(ch,beat,option,currentAct,view,cast,aftermath);
        return motion;
    }

    private void queueResult(JSONObject ch,JSONObject beat,JSONObject option,int currentAct,
                             int view,int cast,String aftermath) {
        String destination=state.optString("page");
        boolean finalStep=beat==Story.beat(ch,Story.LENGTHS[currentAct-1]-1);
        JSONObject next=beat();
        boolean changedRoom=beat.optInt("setting")!=next.optInt("setting");
        JSONObject link=linkView();
        if (link!=null) changedRoom |= beat.optInt("setting")!=link.optInt("setting");
        boolean start="start".equals(ch.optString("key"));
        boolean ending="ending".equals(destination);
        boolean needShot=ending || beat.optBoolean("cut") || changedRoom || start ||
                (!finalStep && next.has("seconds"));
        if ("board".equals(destination) || beat.optBoolean("arrivalOnly"))
            needShot=false;
        if (needShot) {
            JSONObject frame=new JSONObject();
            JSONObject cue=option==null ? new JSONObject() : option;
            put(frame,"act",currentAct);
            put(frame,"view",cue.optInt("resultView",view));
            put(frame,"cast","change".equals(ch.optString("key")) && ending && "together".equals(state.optString("ending"))?1:cue.optInt("resultCast",cast));
            put(frame,"title",cue.optString("resultTitle",beat.optString("title")));
            put(frame,"text",aftermath);
            String focus=option==null?beat.optString("timeoutFocus"):cue.optString("focus");
            if (focus.isEmpty()) focus=beat.optString("resultFocus");
            if (start && has("memoryExit") && beat==story.endings.get("left").optJSONObject("memoryExit")) focus="exitMemory";
            put(frame,"focus",focus);
            put(frame,"hall","hall".equals(ch.optString("key")) && beat.optInt("setting")==7 && (beat.has("seconds") || beat==Story.beat(ch,0)));
            boolean glass="voice".equals(ch.optString("key")) && beat==Story.beat(ch,1);
            put(frame,"glass",glass && cue.optString("minseoMotion").equals("signal"));
            if(glass) {
                put(frame,"cast",0);
                put(frame,"glassNumber",true);
            }
            JSONArray frames=new JSONArray().put(frame);
            JSONArray follow=cue.optJSONArray("followingShots");
            if (follow!=null) for (int i=0;i<follow.length();i++) frames.put(follow.optJSONObject(i));
            if (ending && "safe".equals(state.optString("ending"))) {
                JSONObject testimony=new JSONObject();
                put(testimony,"title","두 사람이 본 역");
                put(testimony,"text","도윤이 정류장 위치를 지도에서 짚었다. 민서는 같은 자리에서 읽은 시각을 말해 주었다. 역무원은 두 사람의 말을 적고 다음 날 마지막 열차를 함께 확인하자고 했다.");
                put(testimony,"view",9);
                put(testimony,"cast",1);
                frames.put(testimony);
            }
            put(state,"shots",frames);
            put(state,"resultRead",true);
        }
    }

    JSONObject endingRecord() {
        JSONObject ending = story.endings.get(state.optString("ending"));
        JSONObject record = new JSONObject();
        put(record, "id", ending.optString("id"));
        put(record, "title", ending.optString("title"));
        put(record, "route", has("memoryExit") && act() == 1 ? "셔터 반대편에서" : chapter().optString("name"));
        put(record, "type", ending.optString("type"));
        put(record, "art", ending.optInt("art"));
        put(record, "setting", ending.optInt("setting"));
        String primary = ending.optString("body");
        if ("dawn".equals(ending.optString("id")) && has("outsideListener")) {
            primary = "도윤은 지상 정류장에서 약속한 시각을 기다렸다. 역 입구가 있던 벽 쪽에서 작은 잡음이 흘러나왔다.";
        }
        String outcome=ending.optString("id"), route=chapter().optString("key");
        boolean three="three".equals(outcome) || ("broadcast".equals(outcome) && "retrieve".equals(route));
        boolean withMinseo=three || "together".equals(outcome) || "broadcast".equals(outcome)
                || "safe".equals(outcome) || "train".equals(outcome) && has("aboardTogether")
                || "receipt".equals(outcome) && "streetProof".equals(route) && has("finalLeft");
        put(record,"withMinseo",withMinseo);
        put(record,"withJian",three);
        put(record,"outsideListener",has("outsideListener"));
        if (three && "broadcast".equals(outcome))
            primary="다시 00:11. 민서는 수신기를 지켰고 지안은 방송실 문을 열고 승강장을 살폈다. 새 열차가 다가오자 도윤이 마이크를 켰다.";
        if (withMinseo && "receipt".equals(outcome))
            primary="민서는 도윤 옆에 앉아 정류장 이름을 불러 줬다. 두 사람이 확인한 내용만 적어 보내고 한참을 기다린 뒤, 도윤이 휴대폰을 열었다.";
        JSONArray variants = ending.optJSONArray("alt");
        String epilogue = "";
        String variant = "default";
        for (int i = 0; i < variants.length(); i++) {
            JSONArray option = variants.optJSONArray(i);
            if (has(option.optString(0)) || "default".equals(option.optString(0))) {
                variant = option.optString(0);
                epilogue = option.optString(1);
                break;
            }
        }
        if ("together".equals(outcome) && has("memoryExit") && act() == 1) {
            variant = "memoryExit";
            epilogue = "민서가 도윤의 손목을 다시 잡았다. 이번엔 두 사람 사이에 내려올 셔터가 없었다.";
        }
        put(record, "variant", variant);
        put(record, "body", primary + "\n\n" + epilogue);
        JSONArray log = state.optJSONArray("log");
        JSONArray influences = new JSONArray();
        JSONObject lastChoice = log.optJSONObject(log.length() - 1);
        JSONObject earlier = null;
        for (int i = log.length() - 2; i >= 0; i--) {
            JSONObject entry = log.optJSONObject(i);
            if (earlier == null && entry.optBoolean("fork")) {
                earlier = entry;
            }
        }
        if (earlier != null) influences.put(earlier);
        String fact = "default".equals(variant) ? "power" : variant;
        JSONObject contributingChoice = null;
        for (int i = log.length() - 2; i >= 0; i--) {
            JSONObject entry = log.optJSONObject(i);
            if (entry == earlier || entry.optBoolean("fork")) continue;
            if (entry.optString("effect").contains(fact)) {
                contributingChoice = entry;
                break;
            }
            if (contributingChoice == null && entry.optBoolean("important")) contributingChoice = entry;
        }
        if (contributingChoice != null) influences.put(contributingChoice);
        if (lastChoice != null) influences.put(lastChoice);
        put(record, "influences", influences);
        return record;
    }
}
