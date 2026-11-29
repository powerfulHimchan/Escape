package com.powerfulhimchan.escape;

import org.json.JSONObject;

final class EndingArt {
    static int image(JSONObject record) {
        String body = record.optString("body");
        switch (record.optString("id")) {
            case "solo": return R.drawable.ending_solo;
            case "together": return R.drawable.ending_together;
            case "left": return R.drawable.ending_left;
            case "lost": return R.drawable.ending_lost;
            case "broadcast":
                return record.optBoolean("withJian", body.contains("지안은 방송실 문을"))
                        ? R.drawable.ending_broadcast_three : R.drawable.ending_broadcast;
            case "train":
                return record.optBoolean("withMinseo", body.contains("민서는 도윤의 옆자리를"))
                        ? R.drawable.ending_train_pair : R.drawable.ending_train;
            case "dawn":
                return record.optBoolean("outsideListener", body.contains("역 입구가 있던 벽"))
                        ? R.drawable.ending_dawn_outside : R.drawable.ending_dawn;
            case "three": return R.drawable.ending_three;
            case "safe": return R.drawable.ending_safe;
            case "stairs": return R.drawable.ending_stairs;
            case "receipt":
                return record.optBoolean("withMinseo", body.contains("민서는 도윤 옆에"))
                        ? R.drawable.ending_receipt_pair : R.drawable.ending_receipt;
            default: return android.R.drawable.ic_lock_lock;
        }
    }
}
