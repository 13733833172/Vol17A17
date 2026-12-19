# 贡献指南

感谢愿意改进 Vol17A17。

## 开发环境

- JDK 21
- Android SDK 37 / build-tools 37.0.0
- Gradle Wrapper（`./gradlew`）

```bash
./gradlew :app:assembleDebug --console=plain
```

发布签名从本地 `keystore.properties` 读取，**不要提交** `keystore.properties`、`keystore/` 或任何密钥。

## 提交 Issue

请使用仓库的 Bug / Feature 模板，并附上：

- 应用版本、设备与 Android 版本；
- 是否使用 Shizuku / root；
- 可复现步骤与实际结果；
- 必要的 logcat（去掉隐私信息）。

## 提交 PR

- 一次 PR 聚焦一个主题；
- 保持原有 GPL-3.0 许可头和第三方版权头；
- UI 改动说明视觉风格（Material 3 / Miuix）与真机验证情况；
- 涉及音量面板、无障碍、Shizuku 的改动请重点测试回退路径；
- 不提交构建产物、签名文件、个人配置。

## 创意工坊样式

新样式可直接以 JSON 形式在本机导入测试；请使用 `docs/examples/vol17-workshop-example.json` 作为起点。新增 token 时同步更新 `WorkshopStore.kt` 白名单、渲染代码和 README。
