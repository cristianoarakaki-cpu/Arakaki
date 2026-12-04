package br.com.onda;

import android.content.Context;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class ChapterFavorites {
    private static final String PREF = "chapter_favorites";

    static JSONArray read(Context context) throws JSONException {
        return new JSONArray(context.getSharedPreferences(PREF, 0).getString("clips", "[]"));
    }

    static void save(Context context, JSONArray clips) {
        context.getSharedPreferences(PREF, 0).edit().putString("clips", clips.toString()).apply();
    }

    static int find(JSONArray clips, Uri source, String stamp, long start, long end) {
        for (int i = 0; i < clips.length(); i++) {
            JSONObject item = clips.optJSONObject(i);
            if (item != null && source.toString().equals(item.optString("uri"))
                    && stamp.equals(item.optString("stamp")) && start == item.optLong("start")
                    && end == item.optLong("end")) return i;
        }
        return -1;
    }

    static void toggle(Context context, Uri source, String stamp, String label, long start, long end)
            throws JSONException {
        JSONArray clips = read(context);
        int index = find(clips, source, stamp, start, end);
        if (index >= 0) clips.remove(index);
        else clips.put(new JSONObject().put("uri", source.toString()).put("stamp", stamp)
                .put("label", label).put("start", start).put("end", end));
        save(context, clips);
    }

    private ChapterFavorites() {}
}
