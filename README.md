# 音量面板 A17（Vol17A17）

![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)
![Version](https://img.shields.io/badge/version-2.2.1-green)
![Platform](https://img.shields.io/badge/Android-12%2B-brightgreen)

下载：[最新 Release](../../releases/latest) · [问题反馈](../../issues) · [创意工坊示例](docs/examples/vol17-workshop-example.json)

复刻 Android 17 音量面板的独立 Android 应用：紧凑胶囊 + 完整面板，支持系统实时模糊、动态取色、Shizuku 自动化、双界面风格和本地创意工坊样式。

- 包名：`io.github.vol17a17`
- 当前版本：`2.2.1`（versionCode 5）
- 最低系统：Android 12（API 31）；编译 SDK 37 / 目标 36
- 项目自身许可：**GPL-3.0-only**

> 本项目不是系统应用，无法替换系统音量键面板本身；它通过无障碍服务监听音量键并显示自定义音量界面。普通应用权限限制详见 `docs/` 与下文“已知限制”。


## 截图

| 主页 | 创意工坊 | 设置 |
| --- | --- | --- |
| ![主页](docs/screenshots/home.jpg) | ![创意工坊](docs/screenshots/workshop.jpg) | ![设置](docs/screenshots/settings.jpg) |

| 完整面板 | 紧凑胶囊 |
| --- | --- |
| ![完整面板](docs/screenshots/full-panel.jpg) | ![紧凑胶囊](docs/screenshots/capsule.jpg) |

## 功能

- **A17 音量面板**：紧凑胶囊、完整面板、铃声模式抽屉、手势/返回、预测返回、横竖屏布局。
- **系统实时模糊**：通过隐藏的 `BackgroundBlurDrawable` 实现胶囊/大面板实时背景模糊，失败时自动回退截图模糊；Android 12 默认关闭模糊。
- **颜色**：内置 A17 Spec 2026 TONAL_SPOT 动态色生成，也支持 Material 3 Expressive / Miuix 双 UI。
- **音量键行为**：首次按键预览胶囊、后续调节音量；消费/不消费、自动隐藏时间、AndVM/虚拟机前台白名单交接。
- **Shizuku**：后台保活；缺失无障碍时在 Shizuku 已授权的前提下自动补开（最多 5 次，每次间隔 200ms）。
- **快捷开关**：控制中心磁贴控制保活。
- **创意工坊**：本地导入多个 JSON 样式配置，每项有名称和简介两行，可查看、编辑名称/简介/JSON token、启用、停用、删除；配置改乱时可生成新的 Android 17 默认配置。已导入配置列表 → 导入 → 默认配置。
- **设置界面**：参考 InstallerX Revived 移植的底栏框架（主页 / 创意工坊 / 设置）、Material 3 Expressive 与 Miuix 双风格、主题设置、预测返回动画、实验室与权限页。

## 安装

从 GitHub Releases 下载 `Vol17A17-2.2.1-release.apk` 安装。发布页同时提供 `SHA256SUMS.txt`。

> 2.2.0 起应用包名改为 `io.github.vol17a17`（旧版为 `com.dsh.vol17.a17`）。由于 Android 包名变更，不能覆盖安装旧版，请先卸载旧版再安装 2.2.1（旧版数据不会自动迁移）。

首次使用需要在系统设置中开启“音量面板 A17”无障碍服务；如需后台保活/自动开启无障碍，还需安装并授权 Shizuku。应用内主页会显示缺失的权限。

## 创意工坊 JSON

导入示例：`docs/examples/vol17-workshop-example.json`。字段缺失或非法时逐项回退 A17 默认值，不会因一个坏字段丢弃整份配置。

已接入渲染的 token：

- `light` / `dark`：Material 与 A17 颜色角色（`primary`、`surface`、`surfaceContainer**`、`outline` 等），以及 `surfaceEffect0`、`surfaceEffect0Fallback`
- `shape`：`capsuleWidthDp`、`capsuleCornerRadiusDp`、`sliderWidthDp`、`sliderHeightDp`、`panelCornerRadiusDp`
- `blur`：`enabled`、`radiusDp`

当前工坊样式作用于音量面板/胶囊/预览；设置框架本身继续使用其主题设置。单 JSON 文件导入已支持；`.vol17style` ZIP 尚未实现。

## 构建

需要 JDK 21、Android SDK 37（build-tools 37.0.0）和 Gradle 9.9.4。

```bash
./gradlew :app:assembleDebug   # 如使用本机 Gradle：gradle :app:assembleDebug
./gradlew :app:assembleRelease
```

本项目原开发机使用本地 Gradle 9.9.4：

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64 ./.tooling/gradle-9.9.4/bin/gradle \
  :app:assembleDebug --console=plain
```

Release 签名从仓库外（或本地未提交的）`keystore.properties` 读取：

```properties
storeFile=keystore/vol17a17.jks
storePassword=...
keyAlias=...
keyPassword=...
```

没有该文件时 `assembleRelease` 仍会生成未签名 APK。**仓库不包含发布 keystore 与密码。**

## 开发文档

- [开发复盘手册](docs/AI-DEVELOPMENT-HANDBOOK.md)
- [UI 壳移植说明](docs/UI-SHELL-PORT.md)
- [交付说明](docs/DELIVERY.md)

## 已知限制

- 普通应用无法完全阻止 HyperOS 系统面板叠加，具体取决于消费音量键模式。
- Android 12（API 31/32）禁用实时模糊。
- 工坊样式目前不接管设置界面主题；ZIP 样式包、图标包、图片背景尚未实现。
- 未在所有厂商系统/平板上验证；设置界面宽屏暂未提供 NavigationRail。
- 发布包使用自身签名，与旧调试签名 APK 不能直接覆盖安装；切换时需先卸载或另行打包。

## 许可与致谢

- 本项目：GPL-3.0-only，见 [LICENSE](LICENSE)。应用内“设置 → 关于 → 开源许可”也内置 GPL-3.0、第三方声明与 Apache-2.0 全文。
- UI 框架/设置壳、颜色引擎、底栏、预测返回等改编自 [InstallerX Revived](https://github.com/wxxsfxyzm/InstallerX-Revived)（GPL-3.0-only），保留原始 SPDX/版权头。
- Miuix（top.yukonga.miuix.kmp）、AOSP/AndroidX/Material3、Material Color Utilities、Shizuku、Lottie 等依赖；详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 `docs/licenses/`。
