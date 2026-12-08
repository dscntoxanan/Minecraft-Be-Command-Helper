package ca.xanan.top.databinding

import android.widget.EditText
import android.widget.LinearLayout
import ca.xanan.top.R

/**
 * 把「面板里的输入框 / 候选容器」重新接回 ViewBinding 上。
 *
 * ## 为什么需要这层
 *
 * 面板内容已经 Compose 化，`panel_overlay.xml` 里不再有 `@+id/commandInput` 与
 * `@+id/helpContainer` —— 这两个 View 改由 `PanelService` 在 `AndroidView`
 * 的 factory 里创建，并显式设上同名 id（id 在 `res/values/ids.xml` 里单独声明）。
 *
 * 但三个弹层（`CaMenuDialog` / `OverlayDialogs` / `RecipeLibraryDialog`）仍然写
 * `binding.commandInput` 来插入文本、取 Context。生成类 `PanelOverlayBinding`
 * 已经没有这个属性了，编译会失败。
 *
 * 与其去改三个弹层里十几种调用点（还容易改漏），不如**在这里补上同名的扩展属性**：
 * 对调用方来说 `binding.commandInput` 依然可用，只是实现从「字段」变成「findViewById」。
 * 弹层代码一行都没动。
 *
 * ## 为什么可以非空断言
 *
 * `findViewById` 在 View 还没挂到树上时返回 null。但这两个 View 由 Compose 在
 * 首次组合时就创建（`AndroidView` 的 factory 立即执行），而弹层只可能在面板已经
 * 显示、用户点了 CA 之后才被打开 —— 那时它们一定存在。
 * 真出现 null 说明面板根本没起来，那种情况下更早就会在别处炸，这里 `!!`
 * 反而是最诚实的失败方式（比静默丢事件好排查）。
 */
val PanelOverlayBinding.commandInput: EditText
    get() = root.findViewById<EditText>(R.id.commandInput)
        ?: error("panel commandInput 还没创建：Compose 内容尚未组合")

val PanelOverlayBinding.helpContainer: LinearLayout
    get() = root.findViewById<LinearLayout>(R.id.helpContainer)
        ?: error("panel helpContainer 还没创建：Compose 内容尚未组合")
