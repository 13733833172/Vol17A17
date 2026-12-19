# Vol17A17 最终校准清单

> 状态：大开发批次已写完并仅做了主机编译；按用户要求，**暂未在真机校验、未安装新批次**。
> 旧软件与变更前快照备份：`/sdcard/MT2/mcp/SystemUI_work/backup/old_software_20261219_025429/`

## 构建

```bash
cd /root/workspace/SystemUI_work/Vol17A17
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64 ./.tooling/gradle-9.9.4/bin/gradle :app:assembleDebug --console=plain
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64 ./.tooling/gradle-9.9.4/bin/gradle :app:assembleRelease --console=plain
```

- 调试包：`app/build/outputs/apk/debug/app-debug.apk`
- 发布包：`app/build/outputs/apk/release/app-release.apk`（已开启 R8 压缩/资源收缩，约 2.6 MB）
- 发布签名：`keystore/vol17a17.jks`，alias `vol17a17`，密码 `vol17a17`
- 版本：versionCode 2 / versionName 2.0，包名 `io.github.vol17a17`，应用名「音量面板 A17」

## 开发开关（设置 → 开发选项，仅 debuggable 构建显示）

| 开关 | 默认 | 关闭后的后果 / 回档效果 |
| --- | --- | --- |
| 媒体播放监听 | 开 | 回退到 `AudioManager.isMusicActive`，Lottie 音频条可能不如媒体会话准确 |
| 自适应尺寸 | 开 | 回到旧的固定 176×466dp 布局；横屏可能出屏，用于回档对比 |
| 消费音量键 | 开 | 关闭后无障碍服务只观察、不消费按键；系统面板、前台应用和虚拟机会同时收到音量键，本应用自动叠加 A17 面板 |
| 返回手势修复 | 开 | 关闭自定义边缘手势转交；悬浮窗两侧的系统返回手势可能重新被挡住 |
| 音量极限回弹 | 开 | 关闭 AOSP 风格 56dp 极限拖拽/回弹 |
| 背景模糊 | 开 | 完整面板不启用跨窗口模糊，恢复不透明表面 |

所有开关均会立即生效（服务在每次按键/轮询时读取 Prefs；blur、overscroll 等窗口属性在重建面板时读取）。

## 真机校准项目

1. 安装调试包并保持无障碍服务启用；授予通知使用权。
2. 竖屏紧凑胶囊：出现/隐藏动画、音量拖拽、短按静音/按键长按连续步进、15 步进、自动隐藏、主页/锁屏/静音模式。
3. 紧凑胶囊铃声抽屉：竖屏向上展开；可用高度不足时（当前横屏就是）向左横向展开；选中/取消；三档铃声模式。
4. 媒体播放：播放/暂停时胶囊底部 tuner/音频条 Lottie 切换；通知使用权未授权时回退音乐活跃判断。
5. 横屏紧凑胶囊：全高窗口、滑块缩短并居中、不超出屏幕；进入/退出横屏后服务窗口自适应。
6. 完整面板（竖屏/横屏）：五路滑块、标题「媒体播放设备：」、设置/完成、弹窗返回、系统返回键与边缘返回手势；横屏双栏卡片位于底部。
7. 连接设备：完整面板头部 → 媒体输出弹窗 → 连接设备，确认真正打开蓝牙设置（失败 fallback 无线设置）。
8. 背景模糊：`Window.setBackgroundBlurRadius` / `FLAG_BLUR_BEHIND` 是否生效；若不生效，再决定是否把静态模糊底图打进包内。
9. 极限回弹：在最大/最小处继续拖拽，胶囊整体上下移动（最大约 56dp），松手回弹。
10. 返回手势：紧凑胶囊右侧、完整面板两侧边缘滑动，确认不被悬浮窗吞掉且能正确返回/关闭。
11. 消费开关关闭：用 AndVM 虚拟机和普通应用测试音量键；确认系统面板与我们的面板叠加情况是否可接受，检查 `performGlobalAction(BACK)` 的返回行为。
12. 旧软件共存：老包 `com.dsh.vol17` 与新版包 `io.github.vol17a17` 同时安装；旧无障碍服务不被启用。
13. 发布包：R8 后服务组件、通知监听、Lottie 动画仍工作；调试广播接收器在 release 不注册；无崩溃。
14. 最终交付：把 release APK 与源码归档复制到 `/sdcard/MT2/mcp/SystemUI_work/`，更新目标/时间线/设备账本。

## 调试命令

```bash
ADB=/usr/lib/android-sdk/platform-tools/adb
$ADB shell am broadcast -a io.github.vol17a17.DEBUG_COMPACT -p io.github.vol17a17
$ADB shell am broadcast -a io.github.vol17a17.DEBUG_PANEL -p io.github.vol17a17
$ADB shell am broadcast -a io.github.vol17a17.DEBUG_HIDE -p io.github.vol17a17
$ADB shell cmd notification allow_listener io.github.vol17a17/io.github.vol17a17.MediaNotificationListenerService
```

上述 DEBUG 广播只在 debuggable 构建中注册；发布包请用真实音量键验证。
