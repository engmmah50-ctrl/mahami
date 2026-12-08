package com.mahami.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

final class Alarms {
    private static final String PREFS = "alarms";
    private static final String K_LIST = "list";
    private static final String K_IDS = "ids";
    private static final int MAX = 400;

    private Alarms() {
    }

    static synchronized void replaceAll(Context c, String json) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        for (String s : sp.getString(K_IDS, "").split(",")) {
            if (s.isEmpty()) continue;
            try {
                PendingIntent old = pending(c, Integer.parseInt(s), null, null);
                am.cancel(old);
                old.cancel();
            } catch (Exception ignored) {
            }
        }

        StringBuilder ids = new StringBuilder();
        try {
            JSONArray a = new JSONArray(json);
            long now = System.currentTimeMillis();
            int n = 0;
            for (int i = 0; i < a.length() && n < MAX; i++) {
                JSONObject o = a.getJSONObject(i);
                long at = o.getLong("at");
                if (at <= now) continue;
                int rc = o.getString("key").hashCode();
                PendingIntent p = pending(c, rc, o.optString("title", "مهامي"), o.optString("body", ""));
                set(am, at, p);
                if (ids.length() > 0) ids.append(',');
                ids.append(rc);
                n++;
            }
        } catch (Exception ignored) {
        }
        sp.edit().putString(K_IDS, ids.toString()).putString(K_LIST, json).apply();
    }

    static void restore(Context c) {
        replaceAll(c, c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_LIST, "[]"));
    }

    private static PendingIntent pending(Context c, int rc, String title, String body) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction("com.mahami.app.REMIND." + rc);
        if (title != null) {
            i.putExtra("id", rc);
            i.putExtra("title", title);
            i.putExtra("body", body);
        }
        return PendingIntent.getBroadcast(c, rc, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void set(AlarmManager am, long at, PendingIntent p) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        }
    }
}
