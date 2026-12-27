# ZeroDim

> 极暗 · Extreme dim for Android

当系统不给极暗，就自己盖一层。ZeroDim 用可调透明度的黑色悬浮层覆盖全屏，把屏幕压到系统最低亮度之下。覆盖层不拦截触摸，操作正常穿透。

## Features

- **极暗覆盖层**：亮度 0%–100%，最高压到 90% 深色（不会全黑，随时能调回来）
- **触摸穿透**：`FLAG_NOT_TOUCHABLE`，所有点击直达下层应用
- **无障碍权限**：可手动授予，也可通过 `adb` 授予 `WRITE_SECURE_SETTINGS` 后自动开启
- **控制中心磁贴**：一键唤出迷你面板，调开关和亮度不用回桌面
- **零依赖**：纯 Java，无 AndroidX、无 Kotlin、无 Gradle

## Build

要求 Termux，工具链手动安装：

```bash
pkg install openjdk-21 aapt2 aapt apksigner d8 python3
```

R8 单独下载到 ~/r8/r8.jar：

```bash
mkdir -p ~/r8 && cd ~/r8
wget https://storage.googleapis.com/r8-releases/raw/main/r8lib.jar -O r8.jar
```

然后：

```bash
chmod +x build.sh && ./build.sh
# => build/app.apk
```

构建流水线：aapt2 compile → aapt2 link → javac → R8 → inject dex → zipalign → apksigner

签名用工程内固定 keystore（keystore.jks），首次运行自动生成，之后复用，保证每次出包签名一致，可覆盖安装。

Permissions

权限 用途 授予方式
SYSTEM_ALERT_WINDOW 悬浮窗覆盖层 + 磁贴面板 设置里手动开
WRITE_SECURE_SETTINGS 自动开无障碍（可选） adb shell pm grant com.jian.zero android.permission.WRITE_SECURE_SETTINGS
FOREGROUND_SERVICE 前台服务防杀 自动
POST_NOTIFICATIONS Android 13+ 前台通知 自动请求
EXPAND_STATUS_BAR 点磁贴后自动收控制中心 自动

Limitations

· 只支持纯 Java 源码 + XML 资源 + Manifest，不支持 AAR / AndroidX / Kotlin / Compose
· 不使用 lambda（android.jar 的 bootclasspath 里没有 LambdaMetafactory），全部匿名内部类
· 新 API 走反射，compileSdk 34 的 android.jar 里没有的类只能运行期调

Author

by TAzero

License

MIT