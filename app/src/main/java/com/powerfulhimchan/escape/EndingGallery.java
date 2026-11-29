package com.powerfulhimchan.escape;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

final class EndingGallery extends FrameLayout {
    interface Caption { String get(JSONObject record); }

    private final ScrollView shelf;
    private final ScrollView detail;
    private final Caption caption;
    private final String title;
    private AlertDialog dialog;

    EndingGallery(Context context, Story story, JSONObject archive, Caption caption) {
        super(context);
        this.caption = caption;
        shelf = new ScrollView(context);
        detail = new ScrollView(context);
        addView(shelf);
        addView(detail);
        detail.setVisibility(GONE);
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(3);
        grid.setPadding(dp(6), dp(6), dp(6), dp(10));
        shelf.addView(grid);
        int index = 0;
        int found = 0;
        for (JSONObject ending : story.endings.values()) {
            JSONArray records = archive.optJSONArray(ending.optString("id"));
            boolean known = records != null && records.length() > 0;
            if (known) found++;
            LinearLayout card = column();
            card.setPadding(dp(3), dp(3), dp(3), dp(3));
            GradientDrawable paper = new GradientDrawable();
            paper.setColor(known ? 0xfff5e8d3 : 0xffe0d6c8);
            paper.setCornerRadius(dp(4));
            card.setBackground(paper);
            ImageView image = new ImageView(context);
            if (known) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = 4;
                image.setImageBitmap(BitmapFactory.decodeResource(getResources(),
                        EndingArt.image(records.optJSONObject(0)), options));
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.setOnClickListener(v -> openRecord(records, 0));
                card.setFocusable(true);
            } else {
                image.setImageResource(android.R.drawable.ic_lock_lock);
                image.setColorFilter(0xff877769);
                image.setScaleType(ImageView.ScaleType.CENTER);
            }
            card.addView(image, new LinearLayout.LayoutParams(-1, dp(74)));
            String name = known ? ending.optString("title") : "미발견";
            TextView label = text(name, 13);
            label.setGravity(Gravity.CENTER);
            label.setMinLines(2);
            card.addView(label);
            card.setContentDescription(name);
            GridLayout.LayoutParams cell = new GridLayout.LayoutParams(
                    GridLayout.spec(index / 3), GridLayout.spec(index % 3, 1f));
            cell.width = 0;
            cell.setMargins(dp(3), dp(3), dp(3), dp(3));
            grid.addView(card, cell);
            index++;
        }
        title = "엔딩 모아보기  " + found + "/" + index;
    }

    String title() { return title; }

    void attach(AlertDialog dialog) {
        this.dialog = dialog;
        dialog.getWindow().setLayout(-1, -1);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (detail.getVisibility() == VISIBLE) showShelf();
            else dialog.dismiss();
        });
        dialog.setOnKeyListener((d, key, event) -> {
            if (key != KeyEvent.KEYCODE_BACK || detail.getVisibility() != VISIBLE) return false;
            if (event.getAction() == KeyEvent.ACTION_UP) showShelf();
            return true;
        });
    }

    private void showShelf() {
        detail.removeAllViews();
        detail.setVisibility(GONE);
        shelf.setVisibility(VISIBLE);
        dialog.setTitle(title);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText("닫기");
    }

    private void openRecord(JSONArray records, int index) {
        JSONObject record = records.optJSONObject(index);
        String name = record.optString("title");
        LinearLayout page = column();
        page.setPadding(dp(12), dp(8), dp(12), dp(16));
        ImageView full = new ImageView(getContext());
        full.setImageResource(EndingArt.image(record));
        full.setScaleType(ImageView.ScaleType.FIT_CENTER);
        full.setAdjustViewBounds(true);
        full.setContentDescription(name);
        page.addView(full, new LinearLayout.LayoutParams(-1, -2));
        if (records.length() > 1) {
            Button change = new Button(getContext());
            change.setText("발견 기록 " + (index + 1) + "/" + records.length() + " · 다음 기록");
            change.setOnClickListener(v -> openRecord(records, (index + 1) % records.length()));
            page.addView(change);
        }
        TextView body = text(caption.get(record), 17);
        body.setPadding(dp(6), dp(14), dp(6), 0);
        body.setLineSpacing(dp(3), 1f);
        page.addView(body);
        shelf.setVisibility(INVISIBLE);
        detail.removeAllViews();
        detail.addView(page);
        detail.setVisibility(VISIBLE);
        detail.scrollTo(0, 0);
        dialog.setTitle(name);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText("목록으로");
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(getContext());
        view.setTextColor(0xff402e25);
        view.setTextSize(size);
        view.setText(value);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
