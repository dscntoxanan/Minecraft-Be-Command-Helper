package ca.xanan.top.ui.widget

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout

/**
 * 悬浮面板的底板。
 *
 * 它只做一件事：**决定自己有多高**。
 *
 * 原版的悬浮面板不是"铺满屏幕"，而是从屏幕底部往上占大约四分之三，留出上方一块
 * 能看见游戏画面的区域 —— 这个比例是刻意的，玩家要一边看游戏一边选命令。
 * 全屏形态时则由调用方把窗口高度直接设成 MATCH_PARENT，这里不再干预。
 *
 * 用自定义 View 而不是在 XML 里写死 dp 高度，是因为不同机型的屏幕高度差异很大：
 * 写死会在小屏上顶到状态栏、在大屏上留一大片空白。
 */
class FixedRatioPanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    /** 面板高度占可用高度的比例（原版观感约为 76%）。 */
    var heightRatio: Float = DEFAULT_RATIO

    /** 全屏模式：此时交给窗口决定大小，View 不再按比例算高。 */
    var fullscreen: Boolean = false

    init {
        orientation = VERTICAL
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (fullscreen) {
            // ⚠️ 这里**必须**把父给的可用高度当 EXACTLY 用，不能直接把它传下去。
            //
            // `panel` 在 panel_overlay.xml 里是 `wrap_content` + `gravity="bottom"`，
            // 所以 FrameLayout 给下来的是 **AT_MOST**；AT_MOST 下 LinearLayout 只按
            // 内容高度量自己，内容不满屏就**不铺满**——表现就是"点了全屏但面板还是
            // 一小条"，只有窗口高度自己也变成 MATCH_PARENT 的那一瞬间才正常。
            // 实测踩过：本机 1080x2340 上全屏后 panel 仍是 ~1200px。
            val available = contentSpace(heightMeasureSpec)
            if (available > 0 && MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
                super.onMeasure(
                    widthMeasureSpec,
                    MeasureSpec.makeMeasureSpec(available, MeasureSpec.EXACTLY)
                )
            } else {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
            return
        }

        val available = contentSpace(heightMeasureSpec)

        // ★ 键盘弹出时**不按比例**，直接铺满剩下的可用高度。
        //
        // 为什么：`applyWindowGeometry` 用 `paddingBottom = 键盘高度` 来避让键盘，
        // 面板于是只剩 `屏幕高 - 键盘高` 这么点地方。横屏 1080 - 700 = 380，
        // 再乘以 0.52 就只剩 197px —— 连标题栏(48dp≈163px)加输入栏(52dp≈176px)
        // 都放不下，整块面板塌成一条白边，打字时候选完全看不见。
        //
        // 判断"键盘开着"用 `paddingBottom > 0` 而不是去读 IME 状态：这个 padding
        // 本来就是 PanelService 专为键盘设的，是同一份事实的唯一来源。
        val keyboardOpen = paddingBottom > 0

        val ratio = when (MeasureSpec.getMode(heightMeasureSpec)) {
            // 父容器给了确定高度才按比例算；UNSPECIFIED 时不用管，正常测量即可。
            MeasureSpec.EXACTLY, MeasureSpec.AT_MOST -> {
                if (available > 0) available else resources.displayMetrics.heightPixels
            }

            else -> resources.displayMetrics.heightPixels
        }

        val target = if (keyboardOpen) {
            ratio
        } else {
            (ratio * heightRatio).toInt().coerceAtLeast(dp(MIN_HEIGHT_DP))
        }.coerceAtMost(available)

        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(target, MeasureSpec.EXACTLY)
        )
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    /**
     * 父容器给的可用高度**减去自身上下内边距**。
     *
     * ⚠️ 这一步不能省。悬浮窗现在是「窗口恒定满屏 + 用 `paddingBottom` 避让键盘」
     * （见 [ca.xanan.top.service.PanelService.applyWindowGeometry]），键盘弹出时
     * `panel` 会被塞进 700px 左右的底部内边距 —— 而 measureSpec 里的高度仍是整屏。
     *
     * 直接拿整屏高度算比例的话：`1080 × 0.52 = 562`，可内容区只剩
     * `562 - 700 = -138`，整个面板塌成一条，标题栏和输入框全看不见
     * （实测：横屏打字时候选面板消失、只剩一条白边）。
     */
    private fun contentSpace(heightMeasureSpec: Int): Int =
        (MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom).coerceAtLeast(0)

    private companion object {
        /**
         * 面板高度比例（XML 里没设 heightRatio 时的兜底值）。
         *
         * ⚠️ 必须与 [ca.xanan.top.data.SettingsStore.DEFAULT_RATIO] 保持一致：
         * 面板实际用的比例是 SettingsStore 推过来的，这个常量只在"还没收到设置"时生效。
         * 两处不一致会导致刚打开面板的那一瞬间高度跳一下。
         */
        const val DEFAULT_RATIO = 0.52f

        /** 最小高度：保证列表至少能露出两三行，否则面板没有使用价值。 */
        const val MIN_HEIGHT_DP = 200
    }
}
