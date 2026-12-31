package com.jian.zero;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {

    private View btnAccessibility;
    private View btnOverlay;
    private TextView statusAccessibility;
    private TextView statusOverlay;
    private View checkAccessibility;
    private View checkOverlay;
    private ImageView checkAccessibilityIcon;
    private ImageView checkOverlayIcon;

    private View expandTrigger;
    private View expandHint;
    private ImageView arrowIcon;
    private TextView hintText;
    private View btnCopy;

    private Switch mainToggle;
    private View brightnessSection;
    private TextView toggleSubText;
    private TextView brightnessValue;
    private CapsuleSlider slider;

    private boolean suppressToggle = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        bindViews();
        setupListeners();
        applyPermissionsState();
        applyDimState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        autoEnableAccessibility();
        applyPermissionsState();
        applyDimState();
    }

    private void bindViews() {
        btnAccessibility = findViewById(R.id.btnAccessibility);
        btnOverlay = findViewById(R.id.btnOverlay);
        statusAccessibility = (TextView) findViewById(R.id.statusAccessibility);
        statusOverlay = (TextView) findViewById(R.id.statusOverlay);
        checkAccessibility = findViewById(R.id.checkAccessibility);
        checkOverlay = findViewById(R.id.checkOverlay);
        checkAccessibilityIcon = (ImageView) findViewById(R.id.checkAccessibilityIcon);
        checkOverlayIcon = (ImageView) findViewById(R.id.checkOverlayIcon);

        expandTrigger = findViewById(R.id.expandTrigger);
        expandHint = findViewById(R.id.expandHint);
        arrowIcon = (ImageView) findViewById(R.id.arrowIcon);
        hintText = (TextView) findViewById(R.id.hintText);
        btnCopy = findViewById(R.id.btnCopy);

        mainToggle = (Switch) findViewById(R.id.mainToggle);
        brightnessSection = findViewById(R.id.brightnessSection);
        toggleSubText = (TextView) findViewById(R.id.toggleSubText);
        brightnessValue = (TextView) findViewById(R.id.brightnessValue);
        slider = (CapsuleSlider) findViewById(R.id.capsuleSlider);
    }

    private void setupListeners() {
        btnAccessibility.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                } catch (Throwable e) {
                    showSnackbar("无法打开无障碍设置");
                }
            }
        });

        btnOverlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Throwable e) {
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
                    } catch (Throwable e2) {
                        showSnackbar("无法打开悬浮窗设置");
                    }
                }
            }
        });

        expandTrigger.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean show = expandHint.getVisibility() != View.VISIBLE;
                expandHint.setVisibility(show ? View.VISIBLE : View.GONE);
                arrowIcon.setRotation(show ? 180f : 0f);
            }
        });

        btnCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("极暗命令", currentCmd()));
                    showSnackbar("已复制到剪贴板");
                } catch (Throwable e) {
                    showSnackbar("复制失败");
                }
            }
        });

        mainToggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (suppressToggle) return;
                onToggleDim(isChecked);
            }
        });

        slider.setOnChange(new CapsuleSlider.OnChange() {
            @Override
            public void onChanged(int v) {
                brightnessValue.setText(v + "%");
                Prefs.setLevel(MainActivity.this, v);

                // 无障碍已连接：直接刷新覆盖层，不依赖 Intent，最实时
                if (DarkAccessibilityService.isConnected()) {
                    DarkAccessibilityService.applyLevelStatic();
                }

                // 残血版：发 Intent 给 OverlayService，不限 running
                if (Prefs.isDimOn(MainActivity.this)) {
                    try {
                        Intent i = new Intent(MainActivity.this, DarkOverlayService.class);
                        i.setAction(DarkOverlayService.ACTION_LEVEL);
                        i.putExtra(DarkOverlayService.EXTRA_LEVEL, v);
                        startForegroundServiceCompat(i);
                    } catch (Throwable t) {
                    }
                }
            }
        });
    }

    private void onToggleDim(boolean on) {
        try {
            if (on) {
                if (!canOverlay()) {
                    showSnackbar("请先授予悬浮窗权限");
                    suppressToggle = true;
                    mainToggle.setChecked(false);
                    suppressToggle = false;
                    return;
                }
                Prefs.setDimOn(this, true);
                Intent i = new Intent(this, DarkOverlayService.class);
                i.setAction(DarkOverlayService.ACTION_START);
                startDimService(i);
                toggleSubText.setText("已开启");
                brightnessSection.setAlpha(1f);
                slider.setEnabled(true);
            } else {
                Prefs.setDimOn(this, false);
                Intent i = new Intent(this, DarkOverlayService.class);
                i.setAction(DarkOverlayService.ACTION_STOP);
                startDimService(i);
                toggleSubText.setText("已关闭");
                brightnessSection.setAlpha(0.3f);
                slider.setEnabled(false);
            }
        } catch (Throwable t) {
            showSnackbar("操作失败：" + t.getClass().getSimpleName());
        }
    }

    private void startDimService(Intent i) {
        startForegroundServiceCompat(i);
    }

    private void startForegroundServiceCompat(Intent i) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Throwable t) {
            try {
                startService(i);
            } catch (Throwable t2) {
            }
        }
    }

    private boolean canOverlay() {
        if (Build.VERSION.SDK_INT >= 23) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    private boolean hasWriteSecureSettings() {
        if (Build.VERSION.SDK_INT < 23) return false;
        return checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isAccessibilityEnabled() {
        try {
            int enabled = Settings.Secure.getInt(getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED);
            if (enabled != 1) return false;

            String list = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (list == null) return false;

            String[] parts = list.split(":");
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].startsWith(getPackageName() + "/")) return true;
            }
        } catch (Throwable e) {
        }
        return false;
    }

    private void autoEnableAccessibility() {
        if (!hasWriteSecureSettings()) return;
        if (isAccessibilityEnabled()) return;

        try {
            String enabled = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            String me = getPackageName() + "/" + DarkAccessibilityService.class.getName();

            String newVal;
            if (enabled == null || enabled.isEmpty()) {
                newVal = me;
            } else if (enabled.contains(me)) {
                return;
            } else {
                newVal = enabled + ":" + me;
            }

            Settings.Secure.putString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, newVal);
            Settings.Secure.putInt(getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED, 1);
        } catch (Throwable e) {
        }
    }

    private String currentCmd() {
        if (hasWriteSecureSettings()) {
            return "adb shell pm revoke " + getPackageName()
                    + " android.permission.WRITE_SECURE_SETTINGS";
        } else {
            return "adb shell pm grant " + getPackageName()
                    + " android.permission.WRITE_SECURE_SETTINGS";
        }
    }

    private void applyPermissionsState() {
        boolean acc = isAccessibilityEnabled();
        applyItem(btnAccessibility, statusAccessibility, checkAccessibility,
                checkAccessibilityIcon, acc);

        boolean ov = canOverlay();
        applyItem(btnOverlay, statusOverlay, checkOverlay, checkOverlayIcon, ov);

        updateHint();
    }

    private void applyItem(View btn, TextView status, View check, ImageView checkIcon,
                           boolean granted) {
        if (granted) {
            status.setText("已授予");
            status.setTextColor(0xFF4ADE80);
            check.setBackgroundResource(R.drawable.bg_check_on);
            checkIcon.setAlpha(1f);
        } else {
            status.setText("未授予");
            status.setTextColor(0xFF49454F);
            check.setBackgroundResource(R.drawable.bg_check_off);
            checkIcon.setAlpha(0f);
        }
    }

    private void updateHint() {
        if (hasWriteSecureSettings()) {
            hintText.setText("想要撤销永久无障碍权限？\n请执行："
                    + currentCmd());
        } else {
            hintText.setText("想要设置永久无障碍权限？\n请执行："
                    + currentCmd());
        }
    }

    private void applyDimState() {
        boolean on = Prefs.isDimOn(this);

        suppressToggle = true;
        mainToggle.setChecked(on);
        suppressToggle = false;

        toggleSubText.setText(on ? "已开启" : "已关闭");
        brightnessSection.setAlpha(on ? 1f : 0.3f);
        slider.setEnabled(on);

        int lv = Prefs.getLevel(this);
        slider.setValue(lv);
        brightnessValue.setText(lv + "%");
    }

    private final Runnable hideSnack = new Runnable() {
        @Override
        public void run() {
            final TextView s = (TextView) findViewById(R.id.snackbar);
            if (s == null) return;
            s.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                @Override
                public void run() {
                    s.setVisibility(View.GONE);
                }
            }).start();
        }
    };

    private void showSnackbar(String msg) {
        TextView s = (TextView) findViewById(R.id.snackbar);
        if (s == null) return;
        s.removeCallbacks(hideSnack);
        s.setText(msg);
        s.setVisibility(View.VISIBLE);
        s.setAlpha(0f);
        s.animate().alpha(1f).setDuration(200).start();
        s.postDelayed(hideSnack, 2000);
    }
}