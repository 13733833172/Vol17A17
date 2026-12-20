# 音量面板 A17（Vol17A17）交付说明

- 包名：`io.github.vol17a17`
- 应用名：音量面板 A17
- 版本：2.3.0（versionCode 6）
- 最低系统：Android 12（API 31）；编译 SDK 37 / 目标 36
- 2.2.1 起包名为 `io.github.vol17a17`；与旧版 `com.dsh.vol17.a17` 不兼容覆盖，需卸载旧版

## GitHub 发布产物

- `Vol17A17-2.3.0-release.apk`：已签名发布版（R8 + 资源收缩）。
- `Vol17A17-2.3.0-source.zip`：公开源码，不含 keystore、本地属性和构建产物。
- `README.md`、`CHANGELOG.md`、`LICENSE`、`THIRD_PARTY_NOTICES.md`。

## 构建

需要 JDK 21、Android SDK 37 / build-tools 37.0.0、Gradle 9.9.4。

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64 ./.tooling/gradle-9.9.4/bin/gradle :app:assembleDebug --console=plain
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64 ./.tooling/gradle-9.9.4/bin/gradle :app:assembleRelease --console=plain
```

Release 签名从本地 `keystore.properties` 读取；该文件与 keystore 不随源码发布。没有该文件时生成未签名 release APK。

## 验证状态

- 主机侧：debug 与 release（R8）均编译成功；release 签名与版本已用 apksigner/aapt2 检查。
- 设备侧：早期核心面板/实时模糊/手势/Shizuku/保活/磁贴/白名单已由用户验证；2.3.0 的模糊取色、长按预览调节、竖屏位置、媒体页不关闭（Activity 宿主）、首页启动与自定义返回手势修复已由用户实机确认；全屏悬浮窗模式下媒体页仍会关闭。
- 未验证的项不要视为已验证；以用户最终真机校验为准。

## 设计限制（第三方应用）

- 小米音量面板是系统签名插件（`miui.systemui.plugin`），没有第三方可用的自定义音量 API。
- AOSP 音量键会同时调整系统、显示系统面板，并把按键继续传给前台应用。`消费音量键` 打开时独占按键是旧行为；关闭后本应用无法压掉系统面板，HyperOS 上会看到系统面板与本应用叠加。
- 普通应用无法像系统组件那样完全替换系统音量面板；这是权限限制，不是缺少接口。
