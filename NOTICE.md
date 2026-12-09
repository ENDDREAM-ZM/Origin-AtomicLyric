# 第三方代码声明

本模块以 GNU General Public License v3.0 发布。以下文件派生自 [KernelSU](https://github.com/tiann/KernelSU)（GPL-3.0），
版权归 KernelSU 作者所有，本模块对其做了适配与精简。

## 派生文件

| 本模块文件 | 上游文件 |
| --- | --- |
| `app/src/main/java/com/enddream/atomiclyric/glass/DampedDragAnimation.kt` | `manager/app/src/main/java/me/weishu/kernelsu/ui/component/miuix/animation/DampedDragAnimation.kt` |
| `app/src/main/java/com/enddream/atomiclyric/glass/InteractiveHighlight.kt` | `manager/app/src/main/java/me/weishu/kernelsu/ui/component/miuix/animation/InteractiveHighlight.kt` |
| `app/src/main/java/com/enddream/atomiclyric/glass/DragGestures.kt` | `manager/app/src/main/java/me/weishu/kernelsu/ui/component/miuix/modifier/DragGestureInspector.kt` |
| `app/src/main/java/com/enddream/atomiclyric/glass/FloatingBar.kt` | `manager/app/src/main/java/me/weishu/kernelsu/ui/component/miuix/` 浮动条实现 |

## 修改说明

- 包名改为 `com.enddream.atomiclyric.glass`，类可见性改为 `internal`
- 移除对上游 Miuix 扩展模块的依赖，拖动识别内联到 `DragGestures.kt`
- 调整默认参数与排版，未改变动画曲线与交互逻辑

## 其他参考

- [HyperIsland](https://github.com/1812z/HyperIsland)：关于页彩色渐变背景的配色与实现参考
