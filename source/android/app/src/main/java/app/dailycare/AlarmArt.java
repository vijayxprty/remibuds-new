package app.dailycare;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Rect;
import android.os.Build;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Local illustrations for the native alarm. The alarm's actions and sound are independent of its artwork. */
enum AlarmArt {
    // Columns, rows and horizontal silhouette centers in the 512-pixel cells of alarms/vms.png.
    WATER("water", 0, 0, 282),
    MEAL("meal", 1, 0, 239),
    WALK("walk", 2, 0, 245),
    MEDICINE("medicine", 0, 1, 292),
    EXERCISE("exercise", 1, 1, 250),
    REST("rest", 2, 1, 266),
    HELLO("hello", -1, -1, 0);

    final String id;
    private final int column, row, center;

    AlarmArt(String id, int column, int row, int center) {
        this.id = id;
        this.column = column;
        this.row = row;
        this.center = center;
    }

    static AlarmArt forRoutine(String type, String art) {
        switch (type) {
            case "tablet": case "capsule": case "liquid": case "drops":
            case "cream": case "gel": case "spray": case "inhaler":
            case "injection": case "patch": case "other": case "medicine":
                return MEDICINE;
            case "water": return WATER;
            case "meal": return MEAL;
            case "walk": return WALK;
            case "custom": case "outing":
                // These routine types use the activity chosen in the illustration picker.
                switch (art) {
                    case "gym": case "cycling": return EXERCISE;
                    case "rest": case "sleep": return REST;
                    case "water": return WATER;
                    case "meal": return MEAL;
                    case "walk": return WALK;
                    default: return HELLO;
                }
            default: return HELLO;
        }
    }

    static AlarmArt forAlarm(JSONObject state, JSONObject entry, Set<String> done, long now) {
        JSONArray members = entry.optJSONArray("occurrences");
        if (members == null || members.length() == 0) return forRoutine(entry.optString("type"), "");
        JSONObject snoozes = state.optJSONObject("snoozes");
        AlarmArt shared = null;
        for (int i = 0; i < members.length(); i++) {
            String key = members.optString(i);
            if (done.contains(key) || (snoozes != null && snoozes.optLong(key) > now)) continue;
            AlarmArt art = forOccurrence(state, key, entry.optString("type"));
            // A mixed group should never suggest that every member is a medicine.
            if (shared != null && shared != art) return HELLO;
            shared = art;
        }
        return shared == null ? HELLO : shared;
    }

    private static AlarmArt forOccurrence(JSONObject state, String key, String fallback) {
        if (key.startsWith("__water__|")) return WATER;
        String[] fields = key.split("\\|");
        if (fields.length == 3) {
            try {
                JSONObject routine = ReminderActions.routine(state, fields[0]);
                if (routine != null) {
                    JSONObject current = Plan.snapshot(routine, fields[1]);
                    return forRoutine(current.optString("type", fallback), current.optString("art"));
                }
            } catch (Exception ignored) {
                // An older saved reminder may only contain the notification's type.
            }
        }
        return forRoutine(fallback, "");
    }

    Bitmap load(AssetManager assets) {
        try (InputStream input = assets.open(this == HELLO ? "web/art/buddy/hello.png" : "alarms/vms.png")) {
            if (this == HELLO) return BitmapFactory.decodeStream(input);
            // Decode only one pose, without allocating the entire sheet on the lock screen.
            BitmapRegionDecoder decoder = Build.VERSION.SDK_INT >= 31
                    ? BitmapRegionDecoder.newInstance(input)
                    : BitmapRegionDecoder.newInstance(input, false);
            if (decoder == null) return null;
            try {
                int width = decoder.getWidth() / 3, height = decoder.getHeight() / 2;
                int x = center * width / 512;
                int radius = Math.min(x, width - x);
                int at = column * width + x;
                return decoder.decodeRegion(new Rect(at - radius, row * height,
                        at + radius, (row + 1) * height), null);
            } finally {
                decoder.recycle();
            }
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }
}
