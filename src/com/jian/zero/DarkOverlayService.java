package com.jian.zero;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;

public class DarkOverlayService extends Service {

    public static final String ACTION_START = "com.jian.zero.act.START";
    public static final String ACTION_STOP = "com.jian.zero.act.STOP";
    public static final String ACTION_LEVEL = "com.jian.zero.act.LEVEL";
    public static final String ACTION_PANEL = "com.jian.zero.act.PANEL";
    public static final String EXTRA_LEVEL = "level";

    private static final String CHANNEL = "jian_dim";
    private static final int NOTIF_ID = 1001;

    public static boolean running = false;

    private WindowManager wm;
    private View dimView;
    private ColorDrawable dimDrawable;
    private View panelView;
    private int level = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        level = Prefs.getLevel(this);
        createChannel();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, buildNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, buildNotification());
            }
        } catch (Throwable t) {
            // 某些 ROM 对 specialUse 有限制，降级重试
            try {
                startForeground(NOTIF_ID, buildNotification());
            } catch (Throwable t2) {
                stopSelf();
            }
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL, "极暗", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
    }

    private Notification buildNotification() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        b.setContentTitle("极暗")
         .setContentText("极暗模式运行中")
         .setSmallIcon(R.drawable.ic_notif)
         .setOngoing(true);
        return b.build();
    }

    private int overlayType() {
        if (Build.VERSION.SDK_INT >= 26) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
    }

    private boolean canOverlay() {
        if (Build.VERSION.SDK_INT >= 23) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;

        if (ACTION_START.equals(action)) {
            Prefs.setDimOn(this, true);
        } else if (ACTION_STOP.equals(action)) {
            Prefs.setDimOn(this, false);
        } else if (ACTION_LEVEL.equals(action)) {
            int lv = intent.getIntExtra(EXTRA_LEVEL, level);
            Prefs.setLevel(this, lv);
            level = lv;
        } else if (ACTION_PANEL.equals(action)) {
            togglePanel();
            return START_STICKY;
        }

        if (Prefs.isDimOn(this)) {
            showDim();
            applyLevel();
        } else {
            hideAllDim();
        }
        return START_STICKY;
    }

    // ========== 覆盖层路由 ==========

    private void showDim() {
        if (DarkAccessibilityService.isConnected()) {
            hideOwnDim();
            DarkAccessibilityService.syncState();
            return;
        }

        if (dimView != null) {
            applyLevel();
            return;
        }
        if (!canOverlay()) return;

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

        int statusBarHeight = 0;
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) {
            statusBarHeight = getResources().getDimensionPixelSize(resId);
        }

        int navBarHeight = 0;
        int navId = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        if (navId > 0) {
            navBarHeight = getResources().getDimensionPixelSize(navId);
        }

        int screenHeight;
        boolean gotHeight = false;
        if (Build.VERSION.SDK_INT >= 30) {
            try {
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

        int totalHeight = screenHeight + statusBarHeight + navBarHeight;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                totalHeight,
                overlayType(),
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
        }
        applyLevel();
    }

    private void hideOwnDim() {
        if (dimView != null) {
            try {
                wm.removeView(dimView);
            } catch (Throwable e) {
            }
            dimView = null;
            dimDrawable = null;
        }
    }

    private void hideAllDim() {
        hideOwnDim();
        DarkAccessibilityService.hideOverlayStatic();
    }

    private void applyLevel() {
        if (DarkAccessibilityService.isConnected()) {
            DarkAccessibilityService.applyLevelStatic();
            return;
        }
        if (dimDrawable == null) return;
        float ratio = level / 100f * 0.9f;
        int a = (int) (ratio * 255f);
        if (a > 229) a = 229;
        if (a < 0) a = 0;
        dimDrawable.setColor(Color.argb(a, 0, 0, 0));
    }

    // ========== 磁贴面板 ==========

    private void togglePanel() {
        if (panelView != null) {
            removePanel();
        } else {
            showPanel();
        }
    }

    private void showPanel() {
        if (panelView != null) return;
        if (!canOverlay()) return;

        panelView = LayoutInflater.from(this).inflate(R.layout.panel_dark, null);

        panelView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                removePanel();
            }
        });

        Switch sw = (Switch) panelView.findViewById(R.id.panelToggle);
        sw.setChecked(Prefs.isDimOn(this));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setDimOn(DarkOverlayService.this, isChecked);
                if (isChecked) {
                    showDim();
                    applyLevel();
                } else {
                    hideAllDim();
                }
            }
        });

        final TextView tv = (TextView) panelView.findViewById(R.id.panelBrightnessValue);
        final CapsuleSlider slider = (CapsuleSlider) panelView.findViewById(R.id.panelSlider);
        int lv = Prefs.getLevel(this);
        slider.setValue(lv);
        tv.setText(lv + "%");

        slider.setOnChange(new CapsuleSlider.OnChange() {
            @Override
            public void onChanged(int v) {
                tv.setText(v + "%");
                Prefs.setLevel(DarkOverlayService.this, v);
                level = v;
                applyLevel();
            }
        });

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = (int) (80 * getResources().getDisplayMetrics().density);

        try {
            wm.addView(panelView, lp);
        } catch (Throwable e) {
            panelView = null;
        }
    }

    private void removePanel() {
        if (panelView != null) {
            try {
                wm.removeView(panelView);
            } catch (Throwable e) {
            }
            panelView = null;
        }
        if (!Prefs.isDimOn(this)) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        hideOwnDim();
        if (panelView != null) {
            try {
                wm.removeView(panelView);
            } catch (Throwable e) {
            }
            panelView = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}