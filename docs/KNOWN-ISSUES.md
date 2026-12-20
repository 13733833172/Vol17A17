# 已知问题与修复方案

## KI-001（高优先级）：胶囊首次预览期间长按音量键完全不调音量

**状态：** 已实现（长按 repeat 提升为调整），待真机验收。
**影响：** 首次按音量键只弹出预览胶囊时，如果用户一直长按，音量在整个长按期间不变化，直到胶囊超时退出。长按通常是紧急场景，优先级高。

### 复现

1. 胶囊隐藏。
2. 按住音量加/减键不放。
3. 观察：首次按键只显示胶囊，预览成功；但后续长按重复事件没有调整音量，直到自动隐藏超时。

### 根因（当前实现）

`VolumeAccessibilityService.onKeyEvent` 的顺序是：

```kotlin
if (event.action == KeyEvent.ACTION_DOWN) {
    if (event.repeatCount > 0) return true   // 先无条件吞掉 repeat
    val capsuleShown = capsuleRoot != null && capsuleVisible.value
    if (!capsuleShown) {
        previewKeyOnly = true
        showCapsule()
        scheduleHide()
        stopRepeat()
        return true                           // 首次只预览，不调整
    }
    adjustByKey(key)
    ...
    startRepeat(key)
}
```

Android 长按重复事件是 `ACTION_DOWN` + `repeatCount > 0`。首次 DOWN 进入预览后，`previewKeyOnly=true` 且没有启动 `startRepeat`；后续 repeat 在函数开头被直接 `return true`，因此永远到不了调整分支。`ACTION_UP` 只重置 `previewKeyOnly` 并停止 repeat，不会补调音量。

### 修复方案

在 `ACTION_DOWN` 且 `event.repeatCount > 0` 时，先判断是否处于“首次预览等待长按”的状态：

1. 新增状态 `previewKeyCode`（或由 `previewKeyOnly + key` 判断）。
2. 首次按下、胶囊未显示时：
   - 记录 `previewKeyOnly = true`、`previewKeyCode = key`；
   - 仍然只显示胶囊预览、不调音量；
   - `scheduleHide()`，但不调用 `adjustByKey()`。
3. 收到同一个键的 `ACTION_DOWN` 且 `repeatCount > 0`：
   - 若 `previewKeyOnly && key == previewKeyCode`：
     - 清除 `previewKeyOnly`；
     - 确保胶囊可见；
     - 调用一次 `adjustByKey(key)`（长按真正开始调音量）；
     - 触发 haptic、`scheduleHide()`；
     - 启动 `startRepeat(key)`，之后沿用现有 `repeatRunnable` 连续调节；
     - `return true`。
   - 若不在预览等待状态，保持现有“忽略硬件 repeat、由 `repeatRunnable` 驱动”的逻辑，避免双倍步进。
4. 收到 `ACTION_UP`：
   - 停止 repeat，清空 `previewKeyOnly` / `previewKeyCode`；
   - 如果尚未进入调整（短按仅预览），音量保持不变——保留 A17 首次按键预览行为。
5. 胶囊因超时隐藏时也清空预览状态。

### 为什么这样改

- 保留“首次短按只预览、不改音量”的现有 A17 行为；
- 长按由 Android 标准 repeat 事件触发，达到长按阈值后才开始调音量，不会让普通短按误调；
- 进入调整后使用现有 `repeatRunnable` 连续步进，避免硬件 repeat 和定时 repeat 同时驱动造成双倍速度；
- 紧急场景下无需等胶囊超时或松手再按第二次。

### 验收用例

- [ ] 胶囊隐藏，短按音量键：只显示胶囊，音量不变，松手后正常超时。
- [ ] 胶囊隐藏，长按音量加/减：过系统长按阈值后开始连续调整音量，并有触感；直到松手/到达上下限。
- [ ] 胶囊已显示，短按/长按：保持原有调节和连续调节。
- [ ] 静音键（如 ROM 支持长按）不出现异常双步进。
- [ ] 长按过程中胶囊超时/隐藏、来电、切后台、锁屏，不残留 `repeatHeld` 或错误调整。
- [ ] 不消费音量键模式、AndVM 白名单模式不受影响。
