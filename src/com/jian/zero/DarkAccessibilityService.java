package com.jian.zero;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

public class DarkAccessibilityService extends AccessibilityService {

    public static volatile boolean connected = false;
    private static volatile DarkAccessibilityService instance;

    private WindowManager wm;
    private View dimView;
    private ColorDrawable dimDrawable;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        connected = true;
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        if (Prefs.isDimOn(this)) {
            try {
                Intent i = new Intent(this, DarkOverlayService.class);
                i.setAction(DarkOverlayService.ACTION_START);
                startService(i);
            } catch (Exception e) {
            }
            syncStateInternal();
        }
    }

    @Override
    public void onDestroy() {
        connected = false;
        instance = null;
        hideOverlay();

        if (Prefs.isDimOn(this)) {
            try {
                Intent i = new Intent(this, DarkOverlayService.class);
                i.setAction(DarkOverlayService.ACTION_START);
                startService(i);
            } catch (Exception e) {
            }
        }
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    // ---------- 静态接口 ----------

    public static boolean isConnected() {
        return connected && instance != null;
    }

    public static void syncState() {
        if (instance != null) {
            instance.syncStateInternal();
        }
    }

    public static void hideOverlayStatic() {
        if (instance != null) {
            instance.hideOverlay();
        }
    }

    public static void applyLevelStatic() {
        if (instance != null) {
            instance.applyLevel();
        }
    }

    // ---------- 内部 ----------

    private void syncStateInternal() {
        if (Prefs.isDimOn(this)) {
            showOverlay();
        } else {
            hideOverlay();
        }
    }

    private void showOverlay() {
        if (dimView != null) {
            applyLevel();
            return;
        }
        if (wm == null) {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (wm == null) return;
        }

        dimDrawable = new ColorDrawable(0);
        dimView = new View(this);
        dimView.setBackground(dimDrawable);

        dimView.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(0, 0, 0, 0);
                return insets;
            }
        });

        // 状态栏高度
        int statusBarHeight = 0;
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) {
            statusBarHeight = getResources().getDimensionPixelSize(resId);
        }

        // 导航栏高度
        int navBarHeight = 0;
        int navId = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        if (navId > 0) {
            navBarHeight = getResources().getDimensionPixelSize(navId);
        }

        // 屏幕真实高度（带空保护）
        int screenHeight;
        boolean gotHeight = false;
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                WindowManager.LayoutParams ignored = null;
                android.view.WindowMetrics m = wm.getCurrentWindowMetrics();
                if (m != null && m.getBounds() != null && m.getBounds().height() > 0) {
                    screenHeight = m.getBounds().height();
                    gotHeight = true;
                } else {
                    screenHeight = 0;
                }
            } catch (Throwable t) {
                screenHeight = 0;
            }
        } else {
            screenHeight = 0;
        }
        if (!gotHeight) {
            screenHeight = getResources().getDisplayMetrics().heightPixels + navBarHeight;
        }

        // 窗口总高度：屏幕 + 状态栏 + 导航栏，向上偏移状态栏高度
        int totalHeight = screenHeight + statusBarHeight + navBarHeight;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                totalHeight,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.y = -statusBarHeight;

        if (Build.VERSION.SDK_INT >= 30) {
            try {
                lp.setFitInsetsTypes(0);
                lp.setFitInsetsSides(0);
            } catch (Throwable t) {
            }
        }

        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        try {
            wm.addView(dimView, lp);
        } catch (Throwable e) {
            dimView = null;
            dimDrawable = null;
            return;
        }
        applyLevel();
    }

    private void hideOverlay() {
        if (dimView != null) {
            try {
                wm.removeView(dimView);
            } catch (Throwable e) {
            }
            dimView = null;
            dimDrawable = null;
        }
    }

    private void applyLevel() {
        if (dimDrawable == null) return;
        int level = Prefs.getLevel(this);
        float ratio = level / 100f * 0.9f;
        int a = (int) (ratio * 255f);
        if (a > 229) a = 229;
        if (a < 0) a = 0;
        dimDrawable.setColor(Color.argb(a, 0, 0, 0));
    }
}