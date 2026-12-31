package com.jian.zero;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String NAME = "jian_prefs";

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static boolean isDimOn(Context c) {
        return sp(c).getBoolean("dim_on", false);
    }

    public static void setDimOn(Context c, boolean v) {
        sp(c).edit().putBoolean("dim_on", v).apply();
    }

    public static int getLevel(Context c) {
        return sp(c).getInt("dim_level", 0);
    }

    public static void setLevel(Context c, int v) {
        if (v < 0) v = 0;
        if (v > 100) v = 100;
        sp(c).edit().putInt("dim_level", v).apply();
    }
}