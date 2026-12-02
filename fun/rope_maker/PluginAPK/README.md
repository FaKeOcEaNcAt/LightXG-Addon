# 掌上电击枪 · 独立 Android 版

| 项目 | 值 |
|---|---|
| 文件 | `rope_maker-v1.2.0.apk` |
| 版本 | 1.2.0（versionCode 3） |
| 应用 ID | `com.profans.pulseprank.palm` |
| 最低版本 | Android 9（API 28） |
| 目标版本 | Android 16（API 36） |
| APK SHA-256 | `d9846f74268abac852f602d3a4cf2cd5a437bafa13b2929f974ea97545413e9f` |
| 构建源码 | 发布包内 `android/`，本次本地源码标签 `rope_maker-v1.2.0-source`（`f6b8928a2dbeefbddddd3b36a9945778217fed34`） |

应用可独立安装，与此前的写实版并存。点按产生一次放电反馈，长按持续，松手或退到后台停止。震动强度 0–100%，脉冲频次 1–32 Hz。音效默认开启，闪光灯默认关闭。开启后置闪光灯后，闪烁频率单独限制为每秒最多两闪。

## 权限

| 功能 | 权限或接口 | 用途、触发与降级 |
|---|---|---|
| 手机震动 | `android.permission.VIBRATE` | Android 普通权限，安装时授予，无运行时弹窗。用户按下放电时触发。强度为 0 或没有震动马达时继续播放其余效果 |
| 后置闪光灯 | Camera2 Torch API | 由用户先开启闪光灯开关，再按下放电。无闪光灯时禁用控制，系统占用或限制时继续播放其余效果。该功能不拍摄、录制或读取相机画面 |

最终清单的全部 `uses-permission` 为 `android.permission.VIBRATE`。应用离线运行，震动强度、频次和音效开关保存在应用自己的设置中。

## 从源码构建

在 Linux 环境准备 JDK 21、Python 3、Bash、zip、Android SDK Platform 36（r02）、Android SDK Build-Tools 36.0.0 与 Eclipse Compiler for Java 3.42.0。

从插件目录运行下面的命令。SDK 路径按实际安装位置填写。

```bash
export ANDROID_PLATFORM_JAR="/path/to/android-sdk/platforms/android-36/android.jar"
export ANDROID_BUILD_TOOLS="/path/to/android-sdk/build-tools/36.0.0"
export ANDROID_ECJ_JAR="/path/to/ecj-3.42.0.jar"
bash android/build.sh ./rope_maker-v1.2.0-unsigned.apk
```

如需生成可安装包，构建前将 `SIGNING_KEYSTORE` 和 `SIGNING_ALIAS` 指向自己的签名密钥，并设置 `ARC_SIGNING_PASSWORD` 环境变量。发布包的签名密钥是独立的，源码包不含私钥。包的 SHA-256 适用于随附的原始签名 APK。
