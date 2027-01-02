package com.local.youtubefocus;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String PREFS_NAME = "youtube_focus_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_KEEP_ALIVE_NOTIF = "keep_alive_notif";

    private Prefs() {
    }

    private static SharedPreferences get(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return get(context).getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(Context context, boolean value) {
        get(context).edit().putBoolean(KEY_ENABLED, value).apply();
    }

    public static boolean isKeepAliveNotification(Context context) {
        return get(context).getBoolean(KEY_KEEP_ALIVE_NOTIF, false);
    }

    public static void setKeepAliveNotification(Context context, boolean value) {
        get(context).edit().putBoolean(KEY_KEEP_ALIVE_NOTIF, value).apply();
    }
}
