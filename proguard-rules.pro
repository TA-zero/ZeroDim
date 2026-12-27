# ============== 保留 Manifest 声明的组件 ==============
-keep public class com.jian.zero.MainActivity { public *; }
-keep public class com.jian.zero.DarkOverlayService { public *; }
-keep public class com.jian.zero.DarkAccessibilityService { public *; }
-keep public class com.jian.zero.DarkTileService { public *; }

# ============== 保留 XML 里 inflate 的自定义 View ==============
# CapsuleSlider 通过 XML 引用，反射实例化，必须保留构造方法
-keep public class com.jian.zero.CapsuleSlider {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public void setValue(int);
    public int getValue();
    public void setOnChange(com.jian.zero.CapsuleSlider$OnChange);
    protected void onDraw(android.graphics.Canvas);
    public boolean onTouchEvent(android.view.MotionEvent);
}

# 内部接口（OnChange 被外部匿名内部类实现）
-keep interface com.jian.zero.CapsuleSlider$OnChange

# ============== 保留 R 类 ==============
# 资源 ID 在代码里被直接引用，混淆 R 类会导致资源找不到
-keep class com.jian.zero.R { *; }
-keep class com.jian.zero.R$* { *; }

# ============== 保留 Prefs（全 public 静态方法，跨类调用）==============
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
# View 子类的 setter/getter（XML 属性依赖）
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    void set*(***);
    *** get*();
}

# Activity 的 onXxx 回调
-keep public class * extends android.app.Activity {
    public void *(android.view.View);
}

# Service
-keep public class * extends android.app.Service
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep public class * extends android.service.quicksettings.TileService

# Parcelable / Serializable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
-keep class * implements java.io.Serializable { *; }

# 枚举
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ============== 移除日志（可选，减小体积）==============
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