# FloatingAppLauncher

一个 Android 悬浮应用启动器。悬浮窗可拖动、调整大小，并在点击后返回桌面，按设定延迟启动目标应用。

## 项目结构

```
.
├── app/
│   └── src/main/
│       ├── java/com/example/floatinglauncher/
│       │   ├── MainActivity.kt
│       │   ├── FloatingWindowService.kt
│       │   └── PrefsHelper.kt
│       ├── res/
│       └── AndroidManifest.xml
├── .github/workflows/build.yml
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## 构建环境

- JDK 17
- Gradle 8.7
- Android SDK，compileSdk 34

仓库目前保留原始源码 ZIP 作为备份。首次运行构建工作流时，会从 `FloatingAppLauncher (1).zip` 展开项目文件并提交到仓库；后续构建直接使用已展开的源码。

## GitHub Actions

推送到 `main` / `master` 或手动运行 **Build Debug APK** 工作流，即可构建 Debug APK。成功后从运行记录的 Artifacts 下载 `FloatingAppLauncher-debug-apk`。

## 本地构建

在 Android Studio 中打开仓库根目录，或在配置好 Android SDK 的环境中执行：

```bash
gradle assembleDebug --no-daemon
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`。

## 主要功能

- 配置目标应用包名，也可以从已安装应用列表中选择。
- 设置返回桌面后启动目标应用的延迟。
- 开启、关闭悬浮窗服务。
- 拖动悬浮窗并调整宽高，位置和尺寸会保存。
