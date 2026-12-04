package com.powerfulhimchan.escape;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.widget.ImageView;
import android.widget.GridLayout;
import android.view.ViewGroup;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xFFE5CFAE;
    private static final int PAPER = 0xFFF6EAD5;
    private static final int INK = 0xFF402E25;
    private static final int NOTE = 0xFF963F2D;
    private static final int BORDER = 0xFFA47D64;
    private static final String SAVE = "story.save";
    private static final String ARCHIVE = "story.archive";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Story story;
    private Game game;
    private SharedPreferences preferences;
    private JSONObject archive = new JSONObject();
    private boolean home = true;
    private boolean moving;
    private boolean resumed;
    private boolean hasSave;
    private long clockEnd = -1;
    private long clockDuration;
    private int lastTickSecond = -1;
    private AlertDialog dialog;

    private Typeface regularFont;
    private Typeface boldFont;
    private TextView brand;
    private View seam;
    private Button rewind;
    private Button inventory;
    private Button collection;
    private StationArt art;
    private ImageView illustration;
    private ScrollView scroll;
    private TextView chapter;
    private TextView title;
    private TextView body;
    private TextView note;
    private TextView timerText;
    private ProgressBar timerBar;
    private Button left;
    private Button right;
    private final Runnable tick = this::tickClock;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        regularFont = Typeface.createFromAsset(getAssets(), "fonts/noto_sans_kr_regular.ttf");
        boldFont = Typeface.createFromAsset(getAssets(), "fonts/noto_sans_kr_bold.ttf");
        preferences = getSharedPreferences("escape", MODE_PRIVATE);
        try {
            story = new Story(this);
            archive = readArchive(preferences.getString(ARCHIVE, "{}"));
        } catch (Exception error) {
            TextView failure = label("이야기 파일을 열지 못했습니다.", 18, true);
            failure.setPadding(dp(24), dp(36), dp(24), dp(24));
            setContentView(failure);
            return;
        }
        hasSave = preferences.contains(SAVE);
        boolean debugRewind = (getApplicationInfo().flags
                & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        game = new Game(story, preferences.getString(SAVE, ""), debugRewind);
        home = savedInstanceState == null || savedInstanceState.getBoolean("home", true);
        buildLayout();
        render();
    }

    private static JSONObject readArchive(String json) {
        try {
            return new JSONObject(json);
        } catch (Exception invalidArchive) {
            return new JSONObject();
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("home", home);
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (game != null) startClock();
    }

    @Override protected void onPause() {
        resumed = false;
        if (game != null) pauseClock();
        super.onPause();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (dialog != null) {
            dialog.setOnDismissListener(null);
            dialog.dismiss();
        }
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (game == null || home) {
            super.onBackPressed();
        } else {
            goHome();
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        return list;
    }

    private TextView label(String value, float size, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(INK);
        text.setTypeface(bold ? boldFont : regularFont);
        text.setIncludeFontPadding(false);
        return text;
    }

    private GradientDrawable paper(int color, int stroke, int radius) {
        GradientDrawable box = new GradientDrawable();
        box.setColor(color);
        box.setCornerRadius(dp(radius));
        if (stroke != 0) box.setStroke(dp(1), stroke);
        return box;
    }

    private RippleDrawable paperButton(int fill, boolean stripe) {
        GradientDrawable surface = paper(fill, BORDER, 3);
        if (!stripe) {
            return new RippleDrawable(ColorStateList.valueOf(0x25963F2D), surface, null);
        }
        GradientDrawable edge = new GradientDrawable();
        float radius = dp(3);
        edge.setCornerRadii(new float[]{radius, radius, 0, 0, 0, 0, radius, radius});
        edge.setColor(NOTE);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{surface, edge});
        layers.setLayerWidth(1, dp(5));
        layers.setLayerGravity(1, Gravity.START | Gravity.FILL_VERTICAL);
        return new RippleDrawable(ColorStateList.valueOf(0x25963F2D), layers, null);
    }

    private Button button(float size, boolean compact) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(size);
        button.setTypeface(boldFont);
        button.setIncludeFontPadding(false);
        button.setTextColor(INK);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(compact ? 48 : 54));
        button.setMinimumHeight(dp(compact ? 48 : 54));
        button.setPadding(dp(compact ? 10 : 16), dp(8), dp(compact ? 10 : 16), dp(8));
        button.setGravity(compact ? Gravity.CENTER : Gravity.CENTER_VERTICAL | Gravity.START);
        button.setBackground(paperButton(compact ? 0xFFEEDBC0 : 0xFFF9ECD7, !compact));
        return button;
    }

    private void add(LinearLayout parent, View child, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(gap);
        parent.addView(child, params);
    }

    @SuppressWarnings("deprecation")
    private void buildLayout() {
        FrameLayout outer = new FrameLayout(this);
        outer.setBackgroundColor(BACKGROUND);
        // Install the decor view before calling Android's window inset APIs.
        setContentView(outer);

        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            outer.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                WindowInsetsController controller = view.getWindowInsetsController();
                if (controller != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(mask, mask);
                }
                return insets;
            });
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        outer.requestApplyInsets();

        LinearLayout layout = column();
        layout.setPadding(dp(16), 0, dp(16), 0);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(600));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(width, -1, Gravity.CENTER_HORIZONTAL);
        outer.addView(layout, layoutParams);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        brand = label("막차가 떠난 뒤", 25, true);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setMinHeight(dp(48));
        brand.setContentDescription("막차가 떠난 뒤, 제목 화면");
        brand.setOnClickListener(v -> goHome());
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        collection = button(14, true);
        collection.setText("엔딩");
        collection.setOnClickListener(v -> showArchive());
        header.addView(collection, new LinearLayout.LayoutParams(-2, -2));
        inventory = button(14, true);
        inventory.setText("소지품");
        inventory.setOnClickListener(v -> showInventory());
        LinearLayout.LayoutParams inventoryParams = new LinearLayout.LayoutParams(-2, -2);
        inventoryParams.setMarginStart(dp(6));
        header.addView(inventory, inventoryParams);
        add(layout, header, 10);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout contents = column();
        contents.setPadding(0, 0, 0, dp(12));
        scroll.addView(contents, new ScrollView.LayoutParams(-1, -2));

        rewind = button(14, true);
        rewind.setText("이전 선택으로");
        rewind.setOnClickListener(v -> rewindChoice());
        add(contents, rewind, 8);

        FrameLayout picture = new FrameLayout(this);
        picture.setBackground(paper(PAPER, BORDER, 3));
        picture.setPadding(dp(5), dp(5), dp(5), dp(5));
        picture.setElevation(dp(2));
        picture.setRotation(-1.2f);
        art = new StationArt(this);
        int pictureHeight = (width - dp(48)) / 2;
        picture.addView(art, new FrameLayout.LayoutParams(-1, pictureHeight));
        illustration = new ImageView(this);
        illustration.setAdjustViewBounds(true);
        illustration.setScaleType(ImageView.ScaleType.FIT_CENTER);
        picture.addView(illustration, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams photo = new LinearLayout.LayoutParams(-1, -2);
        photo.setMargins(dp(3), dp(14), dp(3), 0);
        contents.addView(picture, photo);

        LinearLayout card = column();
        card.setPadding(dp(22), dp(12), dp(14), dp(14));
        chapter = label("", 13, true);
        chapter.setTextColor(NOTE);
        add(card, chapter, 0);
        title = label("", 24, true);
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        add(card, title, 4);
        body = label("", 18, false);
        body.setLineSpacing(dp(6), 1f);
        add(card, body, 10);
        note = label("", 14, false);
        note.setTextColor(NOTE);
        note.setLineSpacing(dp(4), 1f);
        add(card, note, 12);
        FrameLayout page = new FrameLayout(this);
        page.setBackground(paper(PAPER, BORDER, 3));
        page.setElevation(dp(2));
        page.addView(card, new FrameLayout.LayoutParams(-1, -2));
        seam = new View(this);
        GradientDrawable stitching = new GradientDrawable();
        stitching.setStroke(dp(1), BORDER, dp(2), dp(2));
        seam.setBackground(stitching);
        FrameLayout.LayoutParams seamPosition = new FrameLayout.LayoutParams(dp(1), -1, Gravity.START);
        seamPosition.setMargins(dp(10), dp(12), 0, dp(12));
        page.addView(seam, seamPosition);
        ImageView bookmark = new ImageView(this);
        bookmark.setImageResource(R.drawable.journal_bookmark);
        bookmark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams tab = new FrameLayout.LayoutParams(dp(14), dp(23), Gravity.TOP | Gravity.END);
        tab.setMarginEnd(dp(17));
        page.addView(bookmark, tab);
        add(contents, page, 14);

        LinearLayout footer = column();
        footer.setPadding(0, dp(4), 0, dp(10));
        timerText = label("", 13, true);
        timerText.setTextColor(NOTE);
        timerText.setGravity(Gravity.END);
        add(footer, timerText, 0);
        timerBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        timerBar.setMax(1000);
        timerBar.setProgressTintList(ColorStateList.valueOf(NOTE));
        timerBar.setProgressBackgroundTintList(ColorStateList.valueOf(BORDER));
        timerBar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        footer.addView(timerBar, new LinearLayout.LayoutParams(-1, dp(6)));
        left = button(16, false);
        right = button(16, false);
        add(footer, left, 0);
        add(footer, right, 8);
        add(layout, footer, 0);
    }

    private void bind(Button target, String text, Runnable action) {
        boolean visible = action != null;
        target.setVisibility(visible ? View.VISIBLE : View.GONE);
        target.setEnabled(visible);
        if (visible) {
            target.setText(text);
            target.setOnClickListener(v -> action.run());
        }
    }

    private void resetVisualClock() {
        timerText.setVisibility(View.GONE);
        timerBar.setVisibility(View.GONE);
        art.countdown(-1, 1, false);
    }

    private void showText(String phase, String heading, String text, String details) {
        brand.setVisibility(home ? View.INVISIBLE : View.VISIBLE);
        seam.setVisibility(home ? View.GONE : View.VISIBLE);
        title.setTextSize(home ? 30 : 24);
        title.setGravity(home ? Gravity.CENTER : Gravity.START);
        body.setGravity(home ? Gravity.CENTER : Gravity.START);
        chapter.setVisibility(home ? View.GONE : View.VISIBLE);
        chapter.setText(phase);
        title.setText(heading);
        body.setText(text);
        note.setText(details);
        note.setVisibility(details.isEmpty() ? View.GONE : View.VISIBLE);
        scroll.scrollTo(0, 0);
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private void render() {
        resetVisualClock();
        illustration.setVisibility(View.GONE);
        illustration.setImageDrawable(null);
        art.setVisibility(View.VISIBLE);
        collection.setContentDescription("엔딩 모아보기");
        inventory.setVisibility(home ? View.GONE : View.VISIBLE);
        rewind.setVisibility(!home && game.canRewind() ? View.VISIBLE : View.GONE);
        rewind.setEnabled(!moving);
        if (home) {
            art.configure(6, true, false, false, false, false, false);
            art.focusOn("nightRide");
            showText("선택형 탈출 이야기", getString(R.string.app_name),
                    "도윤은 막차에 올라 창가에 앉았다.\n\n"
                            + "집까지는 두 정거장. 창밖으로 터널의 불빛이 하나씩 지나갔다.", "");
            if (hasSave) {
                bind(left, "이어하기", () -> {
                    home = false;
                    render();
                });
                bind(right, "새 이야기", this::confirmNewStory);
            } else {
                bind(left, "이야기 시작", this::newStory);
                bind(right, "", null);
            }
            return;
        }
        JSONObject shot=game.currentShot();
        if (shot!=null) {
            int act=shot.optInt("act",game.act());
            art.showShot(shot,game.has("poweredLamp"),game.has("cupMeasured") && game.step()<9,!game.has("radio"));
            art.resumeStage(game.state.optJSONObject("staging"));
            if ("exitMemory".equals(shot.optString("focus")))
                showIllustration(R.drawable.ending_exit_memory,"셔터 반대편의 두 사람");
            showText(act+"막 · "+Story.ACT_TITLES[act-1],shot.optString("title"),shot.optString("text"),"");
            bind(left,"계속",this::continueScene);
            bind(right,"",null);
            return;
        }
        if ("ending".equals(game.page())) {
            showEnding(game.endingRecord());
            return;
        }
        JSONObject current = game.chapter();
        int currentAct = game.act();
        String phase = currentAct + "막 · " + Story.ACT_TITLES[currentAct - 1];
        String route = current.optString("key");
        boolean intro = "intro".equals(game.page());
        int scene = intro ? current.optInt("setting") : game.beat().optInt("setting");
        JSONObject linkView=game.linkView();
        if (linkView!=null) scene=linkView.optInt("setting",scene);
        boolean closeUp = scene == 1 || route.equals("hall") && game.step() == 0;
        boolean nearby = currentAct >= 3 && !route.equals("trainSolo") && !route.equals("change")
                && !route.equals("retrieve") && !route.equals("partial") && !route.equals("climb")
                && !route.equals("correct") && !(route.equals("oldstairs") && game.step() > 0)
                && !route.equals("voice") && !(route.equals("records") && intro);
        boolean rider = route.equals("gather") || route.equals("retrieve")
                || route.equals("rider") && game.step() > 0;
        if (route.equals("converge") || route.equals("sync") || route.equals("keep") ||
                route.equals("firstAcross") || route.equals("handover") || route.equals("glass"))
            nearby=false;
        if (route.equals("retrieve")) rider=game.step()>=2;
        boolean start = route.equals("start");
        boolean choice = game.page().equals("choice");
        int step = game.step();
        boolean timedShutter = start && choice && step == 1;
        boolean timed = choice && game.beat().optInt("seconds") > 0;
        boolean trainThreshold = choice && (route.equals("train") && step==11
                || (route.equals("trainBoth") || route.equals("trainSolo")) && step==8);
        if (timed || trainThreshold) closeUp = true;
        int panel = -1;
        if (start && !intro) {
            if (choice && step == 0) panel = 0;
            else if (step == 1) panel = 1;
            else if (step == 4) panel = choice ? 2 : 10;
            else if (step == 2) panel = 4;
            else if (step == 3) panel = 5;
            else if (step == 5) panel = 6;
            else if (step == 6) panel = game.has("speaker") ? 6 : 10;
            else if (step == 7) panel = 3;
        }
        if (scene == 8 && (route.equals("oldstairs") || route.equals("climb"))) {
            int fork = route.equals("oldstairs") ? 11 : 8;
            if (step == fork || route.equals("oldstairs") && step == 1 && choice) panel = 10;
            else if (route.equals("climb") && intro || step == 2 && !choice) panel = 7;
        }
        if (route.equals("correct") && intro) closeUp = true;
        boolean cup=scene==2 && (route.equals("office") || route.equals("voice") || route.equals("records") && intro);
        boolean farMinseo=route.equals("voice") && step==1 && choice;
        JSONObject previous=game.state.optJSONObject("staging");
        if(previous!=null && panel<0 && previous.optInt("view",-1)==scene+12) closeUp=true;
        if (cup || farMinseo) closeUp=true;
        art.configure(scene, closeUp, nearby, rider, !game.has("radio"),
                game.has("poweredLamp"), true);
        art.stage(start && intro, route.equals("train") && intro,
                (currentAct < 4 || route.equals("rider")) && scene == 0, timed, timedShutter, panel == 3 || scene == 2, panel,
                route.equals("trainBoth") || route.equals("dawn"));
        art.storyDetails(cup, cup && route.equals("office") && game.has("cupMeasured") && step<9,
                cup && route.equals("office") && choice && step==2, farMinseo || scene==4 && (route.equals("handover") || route.equals("glass") || route.equals("keep") || route.equals("sync")));
        boolean hallDoor = route.equals("hall") && step <= 1 && (choice || intro);
        boolean resetRoute=route.equals("hall") || route.equals("office");
        boolean board="board".equals(game.page());
        art.storyTransition(hallDoor, step==0,
                resetRoute && (step==2 || route.equals("office") && step==9) && linkView!=null, board);
        if(choice) art.pickups(Story.option(game.beat(),0),Story.option(game.beat(),1));
        if (start && step==6 && game.has("speaker")) art.focusOn("pillarCover");
        if (intro && route.equals("office")) art.focusOn("officeThreshold");
        if (route.equals("office") && choice && step==5) art.focusOn("officeDoorway");
        if (route.equals("voice") && scene==2 && (step==0 || step==2))
            art.focusOn("intercom");
        art.resumeStage(previous);
        if (start && panel == 4 && !choice) art.enterKiosk();
        if (choice && game.has("memoryExit") && game.memoryBeat() != null) {
            showIllustration(R.drawable.ending_exit_memory, "셔터 바깥에서 민서에게 손을 내민 도윤");
        }
        switch (game.page()) {
            case "board":
                showText(phase,"불이 켜진 비상 안내판","건전지 덮개가 딸깍 잠겼다. 비품함에서 시작한 불빛이 3번 기둥에서 꺾였다. 기둥을 돌아 벽 뒤로 들어가면 대합실 계단으로 이어진다.", "");
                bind(left,"안내판을 보고 복도로 나간다",this::continueScene);
                bind(right,"",null);
                break;
            case "intro":
                String opening = current.optString("opening");
                if (route.equals("hall") && game.has("handprint"))
                    opening += "\n\n계단 손잡이가 끝나는 데서도 흰 손자국이 보였다. 아래층 기둥의 얼룩처럼 손가락 셋이 길게 끌려 있었다.";
                if (route.equals("records") && game.has("zeroCount"))
                    opening += "\n\n일지에도 하차 인원은 0명. 개찰구 전광판에서 본 숫자와 같았다.";
                showText(phase, current.optString("name"), opening, "");
                bind(left, "계속", this::continueScene);
                bind(right, "", null);
                break;
            case "link":
                String passage=current.optJSONObject("links").optString(String.valueOf(step));
                if (!game.resultRead() && linkView!=null && linkView.optBoolean("choiceResult")) {
                    String result=game.linkResult();
                    if (!result.isEmpty()) passage=result+"\n\n"+passage;
                } else if (linkView==null || !linkView.optBoolean("arrivalOnly")) passage=withLast(passage);
                if (step==2 && route.equals("office") && game.state.optBoolean("returnItem")) passage+="\n\n안주머니를 짚자 방금 접어 넣은 안내도가 손끝에 걸렸다.";
                if (step==2 && route.equals("hall") && game.state.optBoolean("returnItem")) passage+="\n\n가방을 열자 대합실에서 챙긴 안내도가 그대로 있었다.";
                showText(phase,linkView==null?current.optString("name"):linkView.optString("title"),passage,"");
                bind(left, "계속", this::continueScene);
                bind(right, "", null);
                break;
            default:
                showChoice(phase);
                break;
        }
    }

    private String withLast(String text) {
        if (game.resultRead() || game.last().isEmpty() || game.step() == 0 || game.chapter().optJSONObject("links").has(String.valueOf(game.step())) && !"link".equals(game.page())) {
            return text;
        }
        return game.last() + "\n\n" + text;
    }

    private void showChoice(String phase) {
        JSONObject beat = game.beat();
        int seconds = beat.optInt("seconds");
        String details = game.timerClue();
        String text = beat.optString("body");
        if ("supply".equals(beat.optString("mode")) && game.has("radio"))
            text="비품함에 건전지가 하나 있다. 무전기에 넣으면 지금 들어오는 호출을 받을 수 있다. 벽 안내판에 넣으면 숨은 통로에 불이 들어오지만 잠긴 덮개에서 건전지를 꺼낼 수 없다.";
        if ("tagReview".equals(beat.optString("mode"))) {
            String note=game.tagNote();
            if (!note.isEmpty()) text=note+"\n\n"+text;
        }
        String route=game.chapter().optString("key");
        if (route.equals("office") && game.step()==9 && game.has("cupMeasured"))
            text="책상 위 받침이 말라 있었다. 도윤이 사진을 열어 컵 옆에 댔다. 덜어 냈던 물이 사진 속 손잡이 높이까지 다시 차 있었다.\n\n"+text;
        if(route.equals("office") && game.step()==9 && game.has("notePhoto"))
            text+="\n\n도윤은 휴대폰에서 ‘승강장 끝’이라고 적힌 쪽지 사진을 다시 확인했다.";
        if (route.equals("hall") && game.step()==2 && game.has("hallWatch"))
            text="출구에서 본 건 00:16이었는데, 기둥 위 시계는 이제 00:11이었다.\n\n"+text;
        if (route.equals("hall") && game.step()==2 && game.has("hallStop"))
            text="도윤은 파란 정류장 간판을 기억하고 있었다. 이 기둥에서는 바깥이 보이지 않았다.\n\n"+text;
        if ("power".equals(beat.optString("mode"))) {
            if (game.has("poweredRadio") || game.has("poweredLamp")) {
                text = "건전지를 넣은 장비의 신호를 확인할 수 있다. 다른 장비 대신 통로에 남은 표시를 살펴볼 수도 있다.";
            } else if (!game.has("battery")) {
                text = "남은 건전지가 없다. 인터폰의 위치를 확인하거나 비상등이 비추는 방향을 기억할 수 있다.";
            }
        }
        if ("power".equals(beat.optString("mode")) && beat.optInt("setting")==2) {
            text+=" 책상 위에는 인터폰이 있고, 문밖에는 비상등이 켜져 있다.";
        } else if ("power".equals(beat.optString("mode"))) {
            text += " 인터폰과 비상등은 갈라지는 통로 양쪽에 있다. 문이 열리는 동안 한쪽으로만 건널 수 있다.";
        }
        showText(phase, beat.optString("title"), withLast(text), details);
        bind(left, game.choiceLabel(0), () -> select(0));
        bind(right, game.choiceLabel(1), () -> select(1));
        if (seconds > 0) {
            if (!game.state.has("timeLeft")) {
                Game.put(game.state, "timeLeft", seconds * 1000L);
                save();
            }
            timerText.setVisibility(View.VISIBLE);
            timerBar.setVisibility(View.VISIBLE);
            displayClock(game.state.optLong("timeLeft"), seconds * 1000L);
            startClock();
        }
    }

    private void continueScene() {
        if (moving) return;
        JSONObject shot=game.currentShot();
        if (shot!=null && "powerFlicker".equals(shot.optString("focus"))) {
            moving=true;
            left.setEnabled(false);
            rewind.setEnabled(false);
            art.play("lightsOut","hold","hold");
            handler.postDelayed(() -> { moving=false; advanceScene(); },art.actionDuration()+30);
        } else advanceScene();
    }

    private void advanceScene() {
        Game.put(game.state,"staging",art.staging());
        game.continueScene();
        if ("ending".equals(game.page())) archiveEnding(game.endingRecord());
        save();
        render();
    }

    private void rewindChoice() {
        if (home || moving || !game.canRewind()) return;
        handler.removeCallbacks(tick);
        clockEnd = -1;
        game.rewindChoice();
        save();
        render();
    }

    private void select(int index) {
        if (moving || home || !"choice".equals(game.page())) return;
        if (clockEnd >= 0 && SystemClock.elapsedRealtime() >= clockEnd) index = -1;
        handler.removeCallbacks(tick);
        clockEnd = -1;
        left.setEnabled(false);
        right.setEnabled(false);
        moving = true;
        rewind.setEnabled(false);
        JSONObject option = index < 0 ? null : Story.option(game.beat(), index);
        Game.put(game.state,"staging",art.staging());
        String motion = game.select(index, art.viewId(), art.castMask());
        art.choosePickup(index);
        art.play(motion, option == null ? (art.hasDistantCompanion()?"awayRight":"hold") : option.optString("minseoMotion", "hold"),
                option == null ? "hold" : option.optString("jianMotion", "hold"));
        if (index < 0) art.countdown(0, Math.max(1, clockDuration), false);
        if ("ending".equals(game.page())) archiveEnding(game.endingRecord());
        save();
        handler.postDelayed(() -> {
            moving = false;
            Game.put(game.state,"staging",art.staging());
            save();
            render();
        }, art.actionDuration() + 30);
    }

    private void displayClock(long remaining, long total) {
        long leftMillis = Math.max(0, remaining);
        int seconds = (int) ((leftMillis + 999) / 1000);
        if (lastTickSecond != seconds || timerText.length() == 0) {
            timerText.setText("남은 시간  " + seconds + "초");
            lastTickSecond = seconds;
        }
        timerBar.setProgress((int) (1000 * leftMillis / Math.max(1, total)));
        art.countdown(leftMillis, total, clockEnd >= 0);
    }

    private void startClock() {
        if (!resumed || moving || home || dialog != null || clockEnd >= 0
                || !"choice".equals(game.page()) || !game.state.has("timeLeft")) return;
        clockDuration = game.beat().optInt("seconds") * 1000L;
        if (clockDuration <= 0) return;
        clockEnd = SystemClock.elapsedRealtime() + game.state.optLong("timeLeft");
        tickClock();
    }

    private void tickClock() {
        if (clockEnd < 0) return;
        long remaining = clockEnd - SystemClock.elapsedRealtime();
        displayClock(remaining, clockDuration);
        if (remaining <= 0) {
            select(-1);
        } else {
            handler.postDelayed(tick, Math.min(80, remaining));
        }
    }

    private void pauseClock() {
        if (clockEnd < 0) return;
        long remaining = Math.max(0, clockEnd - SystemClock.elapsedRealtime());
        Game.put(game.state, "timeLeft", remaining);
        clockEnd = -1;
        handler.removeCallbacks(tick);
        displayClock(remaining, clockDuration);
        save();
    }

    private void save() {
        hasSave = true;
        preferences.edit().putString(SAVE, game.serialize()).apply();
    }

    private void goHome() {
        pauseClock();
        home = true;
        render();
    }

    private void newStory() {
        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        ids.add("");
        labels.add("기억 없이 시작한다");
        for (JSONObject ending : story.endings.values()) {
            String id = ending.optString("id");
            JSONArray seen = archive.optJSONArray(id);
            if (seen == null || seen.length() == 0 || !ending.has("memory")) continue;
            ids.add(id);
            labels.add(ending.optString("title") + " · " + ending.optJSONObject("memory").optString("title"));
        }
        if (ids.size() == 1) {
            startStory("");
            return;
        }
        present(new AlertDialog.Builder(this).setTitle("이번 회차에 떠올릴 엔딩의 흔적")
                .setItems(labels.toArray(new String[0]), (menu, index) -> startStory(ids.get(index)))
                .setNegativeButton("취소", null));
    }

    private void startStory(String memory) {
        moving = false;
        game.restartWithMemory(memory);
        home = false;
        save();
        render();
    }

    private void confirmNewStory() {
        present(new AlertDialog.Builder(this)
                .setTitle("새 이야기")
                .setMessage("현재 진행 기록을 지우고 처음부터 시작합니다. 모은 엔딩은 남습니다.")
                .setNegativeButton("취소", null)
                .setPositiveButton("처음부터", (whichDialog, which) -> newStory()));
    }

    private void present(AlertDialog.Builder builder) {
        pauseClock();
        dialog = builder.create();
        dialog.setOnDismissListener(dismissed -> {
            if (dialog == dismissed) dialog = null;
            startClock();
        });
        dialog.show();
        styleDialog(dialog.getWindow().getDecorView());
    }

    private void styleDialog(View view) {
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            boolean bold = view instanceof Button || text.getTypeface() != null && text.getTypeface().isBold();
            text.setTypeface(bold ? boldFont : regularFont);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i=0; i<group.getChildCount(); i++) styleDialog(group.getChildAt(i));
        }
    }

    private void showInventory() {
        LinearLayout list = column();
        list.setPadding(dp(22), dp(4), dp(22), dp(15));
        String[] keys = {"radio","battery","lamp","map"};
        String[] names = {"무전기","건전지","손전등","역 안내도"};
        String[] details = {
                game.has("poweredRadio") ? "전원이 들어와 있다. 떨어진 곳에 신호를 보낼 수 있다." : "사용하려면 건전지가 필요하다.",
                game.has("poweredLamp") ? "손전등에 장착했다." : game.has("poweredRadio") ? "무전기에 장착했다." : "장비 하나에 넣을 수 있다.",
                game.has("poweredLamp") ? "정전 통로에서 불빛으로 신호를 보낼 수 있다." : "건전지를 넣으면 어두운 통로를 비춘다.",
                "접힌 역 안내도다. 옛 출구와 통로를 확인할 수 있다."
        };
        JSONObject origins=game.state.optJSONObject("itemOrigins");
        GridLayout slots = new GridLayout(this);
        slots.setColumnCount(8);
        slots.setRowCount(8);
        add(list, slots, 0);
        TextView selected = label("",17,true);
        TextView description = label("아직 소지품이 없다.",15,false);
        add(list, selected, 10);
        add(list, description, 6);
        int nextItem = 0;
        for (int cell=0; cell<64; cell++) {
            while (nextItem<keys.length && !game.has(keys[nextItem])) nextItem++;
            View slot;
            boolean filled = nextItem<keys.length;
            if (filled) {
                int index = nextItem++;
                JSONObject origin=origins==null?null:origins.optJSONObject(keys[index]);
                View icon = art.itemPicture(keys[index],origin,false);
                icon.setContentDescription(names[index]);
                icon.setFocusable(true);
                icon.setOnClickListener(v -> {
                    selected.setText(names[index]);
                    description.setText(details[index]);
                    LinearLayout detail=column();
                    detail.setPadding(dp(20),dp(8),dp(20),dp(12));
                    View picture=art.itemPicture(keys[index],origin,true);
                    picture.setContentDescription(names[index]+" 확대");
                    detail.addView(picture,new LinearLayout.LayoutParams(-1,dp(162)));
                    add(detail,label(details[index],16,false),12);
                    AlertDialog preview=new AlertDialog.Builder(this).setTitle(names[index]).setView(detail)
                            .setPositiveButton("닫기",null).show();
                    styleDialog(preview.getWindow().getDecorView());
                });
                description.setText("아이콘을 누르면 물건을 크게 볼 수 있다.");
                slot = icon;
            } else {
                slot = new View(this);
                slot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            slot.setBackground(paper(filled ? 0xFFF9ECD7 : 0xFFF0DFC3,filled ? BORDER : 0x55A47D64,3));
            GridLayout.LayoutParams pos = new GridLayout.LayoutParams(
                    GridLayout.spec(cell/8), GridLayout.spec(cell%8,1,1f));
            pos.width = 0;
            pos.height = dp(28);
            pos.setMargins(dp(2),dp(2),dp(2),dp(2));
            slots.addView(slot,pos);
        }
        ScrollView listScroll = new ScrollView(this);
        listScroll.addView(list);
        present(new AlertDialog.Builder(this).setTitle("소지품").setView(listScroll)
                .setPositiveButton("닫기", null));
    }


    private void archiveEnding(JSONObject record) {
        String id = record.optString("id");
        JSONArray results = archive.optJSONArray(id);
        if (results == null) {
            results = new JSONArray();
            Game.put(archive, id, results);
        }
        for (int i = 0; i < results.length(); i++) {
            JSONObject existing = results.optJSONObject(i);
            if (existing.optString("body").equals(record.optString("body"))) return;
        }
        results.put(record);
        preferences.edit().putString(ARCHIVE, archive.toString()).apply();
    }

    private String endingBody(JSONObject record) {
        JSONArray influence = record.optJSONArray("influences");
        StringBuilder text = new StringBuilder(record.optString("body"));
        if (influence != null && influence.length() > 0) {
            text.append("\n\n결말에 영향을 준 선택");
            for (int i = 0; i < influence.length(); i++) {
                JSONObject entry = influence.optJSONObject(i);
                text.append("\n• ").append(entry.optInt("act")).append("막 · ")
                        .append(entry.optString("label")).append("\n  ").append(entry.optString("after"));
            }
        }
        return text.toString();
    }

    private void showEnding(JSONObject ending) {
        String category = ending.optString("type");
        showIllustration(EndingArt.image(ending), ending.optString("title"));
        showText("엔딩" + ("기존".equals(category) ? "" : " · " + category),
                ending.optString("title"), ending.optString("body"), "");
        bind(left, "원하는 막부터 다시 보기", this::chooseAct);
        bind(right, "제목으로", this::goHome);
    }

    private void showIllustration(int image, String description) {
        art.setVisibility(View.GONE);
        illustration.setImageResource(image);
        illustration.setContentDescription(description);
        illustration.setVisibility(View.VISIBLE);
    }

    private void showArchive() {
        EndingGallery gallery = new EndingGallery(this, story, archive, this::endingBody);
        present(new AlertDialog.Builder(this).setTitle(gallery.title()).setView(gallery)
                .setPositiveButton("닫기", null));
        gallery.attach(dialog);
    }

    private void chooseAct() {
        CharSequence[] names = new CharSequence[game.checkpoints.length()];
        for (int i = 0; i < names.length; i++) {
            JSONObject snapshot = game.checkpoints.optJSONObject(i);
            JSONObject route = story.chapter(i + 1, snapshot.optInt("branch"));
            names[i] = (i + 1) + "막 · " + route.optString("name");
        }
        present(new AlertDialog.Builder(this).setTitle("다시 볼 막")
                .setItems(names, (menu, index) -> {
                    if (game.replay(index + 1)) {
                        save();
                        render();
                    }
                }).setNegativeButton("닫기", null));
    }
}
