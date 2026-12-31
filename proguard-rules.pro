# ============== 保留 Manifest 声明的组件 ==============
-keep public class com.jian.zero.MainActivity { public *; }
-keep public class com.jian.zero.DarkOverlayService { public *; }
-keep public class com.jian.zero.DarkAccessibilityService { public *; }
-keep public class com.jian.zero.DarkTileService { public *; }

# ============== 保留 XML 里 inflate 的自定义 View ==============
-keep public class com.jian.zero.CapsuleSlider {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public void setValue(int);
    public int getValue();
    public void setOnChange(com.jian.zero.CapsuleSlider$OnChange);
    protected void onDraw(android.graphics.Canvas);
    public boolean onTouchEvent(android.view.MotionEvent);
    protected void onMeasure(int, int);
}

-keep interface com.jian.zero.CapsuleSlider$OnChange

# ============== 保留 R 类 ==============
-keep class com.jian.zero.R { *; }
-keep class com.jian.zero.R$* { *; }

# ============== 保留 Prefs ==============
-keep public class com.jian.zero.Prefs {
    public static boolean isDimOn(android.content.Context);
    public static void setDimOn(android.content.Context, boolean);
    public static int getLevel(android.content.Context);
    public static void setLevel(android.content.Context, int);
}

# ============== 保留系统回调（被框架反射调用）==============
-keepclassmembers class * {
    public void onClick(android.view.View);
    void onCheckedChanged(android.widget.CompoundButton, boolean);
    void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent);
    void onInterrupt();
    protected void onServiceConnected();
    public void onStartListening();
    public void onDestroy();
    protected void onCreate(android.os.Bundle);
    protected void onResume();
    public int onStartCommand(android.content.Intent, int, int);
    public android.os.IBinder onBind(android.content.Intent);
}

# ============== 通用 Android 保留规则 ==============
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    void set*(***);
    *** get*();
}

-keep public class * extends android.app.Activity {
    public void *(android.view.View);
}

-keep public class * extends android.app.Service
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep public class * extends android.service.quicksettings.TileService

-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
-keep class * implements java.io.Serializable { *; }

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ============== 移除日志 ==============
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# ============== 抑制警告 ==============
-ignorewarnings
-dontwarn android.**
-dontwarn java.**
-dontwarn javax.**
-dontwarn org.**