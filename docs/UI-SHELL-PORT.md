# 设置界面（InstallerX Revived 风格）移植说明

本文件记录 Vol17A17 设置界面重构用到的 InstallerX Revived 框架代码与后续 TODO。

## 结构

- 底部导航：`HOME / CREATIVE WORKSHOP / SETTINGS` 三页，使用 InstallerX 的
  `FloatingBottomBar`（可关闭，退回 M3 `ShortNavigationBar` / Miuix `NavigationBar`）。
- 双 UI 风格：Material 3 Expressive 与 Miuix，可在「设置 → 主题设置」即时切换。
- 导航：`miuix-nav` 的 `NavDisplay` + InstallerX 的预测性返回转场
  （None / AOSP / Miuix / Scale / Classic），API 34+ 可在主题设置中选择。
- 主题：M3 Expressive / Miuix、深浅模式、动态取色、配色风格（Material Color
  Utilities 6.1.0 Spec 2021/2025/2026）、种子色、AMOLED、模糊、悬浮底栏。
- HOME：工作状态卡、权限授权统计、工坊配置统计、快捷开关（面板、后台保活、
  Shizuku、模糊、从多任务隐藏）、权限状态、设备与当前样式。
- 创意工坊：一次可导入多个本地 JSON 样式配置；每个配置条目显示独立的
  名称行与描述行；可切换当前生效配置、删除配置、恢复 Android 17 默认样式。
  元数据保存在 `workshop` 私有 SharedPreferences，原始 JSON 保存在
  `filesDir/workshop/<id>.json`。
- 设置：主题设置、面板行为/自动收起/面板外观、权限与服务、实验室（仅调试构建）、关于。
- 音量面板手势/核心结构未改动；`A17AppTheme` / `A17VolumeColors` 现在会把激活的创意工坊颜色覆盖到 A17 Spec 2026 方案上，胶囊/面板读取形状与模糊 token，缺失字段回退 A17 默认。

## 许可证与归属

移植文件保留了原始 SPDX 头与版权声明；详见根目录 `THIRD_PARTY_NOTICES.md`。
InstallerX Revived 为 GPL-3.0-only，本项目整体以 GPL-3.0-only 发布。

## TODO

1. **创意工坊主题引擎落地**：目前 `WorkshopStyleResolver` 已完成字段白名单、范围
   校验与逐项回退语义（`light`/`dark` 颜色角色、`shape` 尺寸、`blur` 参数），
   并把有效字段数/回退字段数显示在界面；音量面板尚未消费这些覆盖值。
   后续把 `WorkshopStore.readConfigText` + `WorkshopStyleResolver.resolve` 接入
   `A17AppTheme`、`VolumeCapsule`、`FullPanel` 的颜色/几何/模糊参数，保持缺省
   字段回退内置 Android 17 默认值，且不回归现有面板外观。
2. **ZIP 样式包**（`.vol17style`）：当前只接受 JSON 单文件。
3. **宽屏布局**：目前统一使用底部导航；平板/横屏可按 InstallerX 的 840dp
   断点接入 NavigationRail。
4. **Miuix OS4 玻璃样式**：未引入 `miuix-glass`，当前使用 Miuix 标准组件 + 模糊。
5. **主题设置预览**：可增加配色预览色板与样式导入实时预览。
