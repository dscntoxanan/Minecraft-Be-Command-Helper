package ca.xanan.top.ui.json

import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import ca.xanan.top.R
import ca.xanan.top.data.CommandStore
import ca.xanan.top.databinding.PanelOverlayBinding
import ca.xanan.top.databinding.commandInput
import ca.xanan.top.ui.screen.BatchTemplateScreen
import ca.xanan.top.ui.screen.BatchUiState
import ca.xanan.top.ui.theme.CaTheme
import ca.xanan.top.util.ClipboardUtil

/**
 * 批量生成模板。
 *
 * 对应 CA 菜单里的「创建批量生成模板」。
 *
 * ── 解决的问题 ──────────────────────────────────────────────────────────────
 * 服主/地图作者经常要一次生成几十条几乎相同的命令，例如给 10 个玩家每人发一把
 * 不同附魔等级的剑，或者给 5 个关卡各写一条标题。逐条改数字非常枯燥，也容易漏。
 *
 * ── 用法 ────────────────────────────────────────────────────────────────────
 * 模板里用花括号写占位符：
 * ```
 * give @s diamond_sword {数量} {"enchantments":[{"id":"sharpness","lvl":{等级}}]}
 * ```
 * 下面每个占位符填一行取值（英文逗号分隔）：
 * ```
 * {数量} = 1,2,3
 * {等级} = 1,2,3
 * ```
 * 生成时会做**笛卡尔积**（3 × 3 = 9 条），并自动跳过重复的占位符。
 *
 * 生成结果可以整体复制，也可以一次性全部存进命令库 —— 后者是这个功能最实用的地方：
 * 生成完直接躺在历史里，游戏里一条条点就行。
 *
 * ── 界面 ────────────────────────────────────────────────────────────────────
 * 界面走 Compose（[BatchTemplateScreen]），逻辑状态放在 [state] 里，
 * 任何一处改动都通过 `state.value = …` 触发重组，不再手工 addView/removeAllViews。
 */
object BatchTemplateDialog {

    /** 匹配 `{名字}` 形式的占位符。名字允许中文、字母、数字、下划线。 */
    // 收尾的 } 必须转义成 \} —— 单独一个 } 在 Java 正则里会被当成量词边界，
    // 抛 PatternSyntaxException（实测在真机上直接 ExceptionInInitializerError 崩掉）。
    private val PLACEHOLDER_REGEX = Regex("\\{([\\p{IsHan}A-Za-z0-9_]+)\\}")

    /**
     * 弹出批量生成模板。
     *
     * 和代码栏一样，这里**不用 Dialog**：内容直接挂在面板窗口内部的 `dialogHost`。
     * Service 的悬浮窗里创建独立对话框窗口会抛 BadTokenException 并杀进程，
     * 详见 [ca.xanan.top.ui.dialog.OverlayDialogs]。
     */
    fun show(hostBinding: PanelOverlayBinding) {
        val anchor = hostBinding.commandInput
        val dialogContext = ca.xanan.top.ui.dialog.OverlayDialogs.contextFor(anchor)

        // 默认给一个能直接跑通的示例，比空模板好懂得多。
        val sample = dialogContext.getString(R.string.batch_sample_template)
        val state = mutableStateOf(
            BatchUiState(
                template = sample,
                names = placeholderNames(sample),
                countText = countText(dialogContext, generate(sample, emptyMap())),
            )
        )

        /**
         * 把 state 里当前的模板与取值重新算一遍，顺便刷新条数说明。
         *
         * 以前这段逻辑散在 TextWatcher 与每个输入框的回调里，现在统一成一个函数，
         * 任何改动（改模板、改取值）都走它，不会出现"改了模板但条数没更新"。
         */
        fun refresh() {
            val cur = state.value
            val names = placeholderNames(cur.template)
            // 只保留还存在于模板里的占位符取值，其余丢弃
            val values = cur.values.filterKeys { it in names }
            val commands = generate(cur.template, values)
            state.value = cur.copy(
                names = names,
                values = values,
                countText = if (commands.isEmpty()) "" else countText(dialogContext, commands),
            )
        }

        fun currentCommands(): List<String> = generate(state.value.template, state.value.values)

        val view = ComposeView(dialogContext).apply {
            // 离开窗口时直接释放组合，避免复用旧状态
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CaTheme {
                    BatchTemplateScreen(
                        state = state.value,
                        onTemplateChange = { text ->
                            state.value = state.value.copy(template = text)
                            refresh()
                        },
                        onValueChange = { name, values ->
                            state.value = state.value.copy(
                                values = state.value.values + (name to values)
                            )
                            refresh()
                        },
                        onPreview = {
                            val commands = currentCommands()
                            if (commands.isEmpty()) {
                                Toast.makeText(dialogContext, R.string.batch_empty, Toast.LENGTH_SHORT).show()
                            } else {
                                showPreview(hostBinding, commands)
                            }
                        },
                        onCopyAll = {
                            val commands = currentCommands()
                            if (commands.isEmpty()) {
                                Toast.makeText(dialogContext, R.string.batch_empty, Toast.LENGTH_SHORT).show()
                            } else {
                                ClipboardUtil.copy(
                                    dialogContext,
                                    commands.joinToString("\n"),
                                    "批量命令 ${commands.size} 条"
                                )
                                ca.xanan.top.ui.dialog.OverlayDialogs.dismiss(hostBinding)
                            }
                        },
                        onSave = {
                            val commands = currentCommands()
                            if (commands.isEmpty()) {
                                Toast.makeText(dialogContext, R.string.batch_empty, Toast.LENGTH_SHORT).show()
                            } else {
                                commands.forEach { CommandStore.record(it) }
                                Toast.makeText(
                                    dialogContext,
                                    dialogContext.getString(R.string.batch_saved, commands.size),
                                    Toast.LENGTH_SHORT
                                ).show()
                                ca.xanan.top.ui.dialog.OverlayDialogs.dismiss(hostBinding)
                            }
                        },
                        onClose = { ca.xanan.top.ui.dialog.OverlayDialogs.dismiss(hostBinding) },
                    )
                }
            }
        }

        ca.xanan.top.ui.dialog.OverlayDialogs.showCustom(hostBinding, view)
    }

    // =======================================================================
    // 占位符与取值
    // =======================================================================

    /** 按出现顺序取出模板里的占位符名（已去重）。 */
    private fun placeholderNames(template: String): List<String> =
        PLACEHOLDER_REGEX.findAll(template).map { it.groupValues[1] }.distinct().toList()

    /**
     * 条数说明文字。
     *
     * 只有一条时说"将生成 1 条"，多条时额外提醒是笛卡尔积的结果；
     * 一条都不生成（模板为空）时返回空串，界面上不显示这一行。
     */
    private fun countText(context: android.content.Context, commands: List<String>): String {
        if (commands.isEmpty()) return ""
        return if (commands.size == 1) {
            "将生成 1 条"
        } else {
            "将生成 ${commands.size} 条（各占位符取值的组合）"
        }
    }

    /**
     * 按取值生成全部命令（笛卡尔积）。
     *
     * 例：`n` 有 3 个取值、`i` 有 2 个，则生成 6 条。
     * 某个占位符没填取值时，模板里的 `{名字}` 原样保留 —— 这样用户能立刻看出漏了哪个。
     *
     * @param template 模板正文
     * @param values 占位符名 → 取值串（英文逗号分隔）
     */
    private fun generate(template: String, values: Map<String, String>): List<String> {
        val text = template.trim()
        if (text.isEmpty()) return emptyList()

        val names = placeholderNames(text)

        // 收集每个占位符的取值列表
        val valueMap = LinkedHashMap<String, List<String>>()
        names.forEach { name ->
            val raw = values[name].orEmpty()
            val list = raw.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }
            if (list.isNotEmpty()) valueMap[name] = list
        }

        // 没有任何取值时，把模板本身当一条命令返回更符合直觉。
        if (valueMap.isEmpty()) return listOf(text)

        var results = listOf(text)
        valueMap.forEach { (name, list) ->
            results = results.flatMap { command ->
                list.map { value -> command.replace("{$name}", value) }
            }
        }

        // 去重并限制规模：几百条以上既没法看也没法用。
        return results.distinct().take(MAX_BATCH)
    }

    /** 预览：把生成结果列出来给用户看一眼再决定。 */
    private fun showPreview(hostBinding: PanelOverlayBinding, commands: List<String>) {
        val preview = if (commands.size > PREVIEW_LIMIT) {
            commands.take(PREVIEW_LIMIT).joinToString("\n") +
                "\n…（还有 ${commands.size - PREVIEW_LIMIT} 条）"
        } else {
            commands.joinToString("\n")
        }

        val context = ca.xanan.top.ui.dialog.OverlayDialogs.contextFor(hostBinding.commandInput)
        ca.xanan.top.ui.dialog.OverlayDialogs.showMessage(
            binding = hostBinding,
            title = context.getString(R.string.batch_preview_title, commands.size),
            message = preview
        )
    }

    /** 生成上限：再多也不适合用手点，属于脚本的领域了。 */
    private const val MAX_BATCH = 200

    /** 预览里最多列几条，避免对话框无限长。 */
    private const val PREVIEW_LIMIT = 20
}
