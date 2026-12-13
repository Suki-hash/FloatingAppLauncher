# FloatingAppLauncher

Android 悬浮应用启动器项目。

## 项目内容

当前仓库将 Android Studio 项目源码以 ZIP 归档形式保存。GitHub Actions 会解压 `FloatingAppLauncher (1).zip`，使用 JDK 17 和 Gradle 8.7 构建 Debug APK，并将 APK 作为 Workflow Artifact 上传。

## GitHub Actions 构建

1. 打开仓库的 **Actions** 页面。
2. 运行 **Build Debug APK** 工作流，或向仓库推送提交。
3. 在成功的工作流运行记录底部下载 `FloatingAppLauncher-debug-apk` Artifact。

## 本地构建

需要 JDK 17、Gradle 8.7 和 Android SDK。解压工作流使用的源码归档后，在项目根目录执行：

```bash
unzip -o "FloatingAppLauncher (1).zip"
gradle assembleDebug --no-daemon
```

生成文件通常位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 维护说明

仓库目前同时保存了 `FloatingAppLauncher.zip` 和 `FloatingAppLauncher (1).zip` 两份归档。它们的文件大小略有差异；在逐项核对归档内容前，不应直接删除其中任何一份。当前 CI 明确使用带 `(1)` 的归档。
