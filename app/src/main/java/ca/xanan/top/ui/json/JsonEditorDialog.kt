package ca.xanan.top.ui.json

import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import ca.xanan.top.R
import ca.xanan.top.databinding.PanelOverlayBinding
import ca.xanan.top.databinding.commandInput
import ca.xanan.top.json.CommandLibrary
import ca.xanan.top.json.CommandSpec
import ca.xanan.top.json.ComponentLibrary
import ca.xanan.top.json.ParamType
import ca.xanan.top.json.TextComponent
import ca.xanan.top.ui.screen.JsonEditorScreen
import ca.xanan.top.ui.screen.JsonUiState
import ca.xanan.top.ui.theme.CaTheme
import ca.xanan.top.util.ClipboardUtil

/**
 * 代码栏（JSON 命令生成器）。
 *
 * 对应 CA 菜单里的「显示样式代码栏」。
 *
 * ── 它解决什么 ──────────────────────────────────────────────────────────────
 * 带 JSON 参数的命令（`titleraw` / `tellraw` / `give … {…}` / `structure`）手写极易出错：
 * 少一层括号游戏就报「语法错误」，且报错指向整条命令、不告诉你是哪一段。
 * 这里按参数类型生成输入框，实时拼出完整命令并在上面预览 ——
 * 能看见成品的命令，写起来才不慌。
 *
 * ── 界面 ────────────────────────────────────────────────────────────────────
 * 界面走 Compose（[JsonEditorScreen]）。所有参数值统一存在 `values` 里，
 * 不再维护 `LinkedHashMap<String, View>` —— 那套在做预览重算时要遍历 View 树，
 * 改成数据后 [refresh] 只算字符串。
 */
object JsonEditorDialog {

    /** `give` / `replaceitem` 的组件参数键。这两个命令要额外给「组件速插」。 */
    private const val COMPONENTS_PARAM_KEY = "components"

    /**
     * 弹出代码栏。
     *
     * 注意这里**不创建任何 Dialog**：内容直接挂在面板窗口内部的 `dialogHost` 里。
     * 面板跑在 Service 的悬浮窗中，`Dialog.show()` 会因为拿不到窗口令牌抛
     * BadTokenException 把进程杀掉（踩过一次，详见
     * [ca.xanan.top.ui.dialog.OverlayDialogs] 的说明）。
     */
    fun show(hostBinding: PanelOverlayBinding) {
        val anchor = hostBinding.commandInput
        val context = ca.xanan.top.ui.dialog.OverlayDialogs.contextFor(anchor)

        val specs = CommandLibrary.all

        // 默认选第一条命令，否则面板一进来是空的，玩家不知道要做什么。
        val initialSpec = specs.firstOrNull()
        val state = mutableStateOf(
            JsonUiState(
                specIndex = 0,
                values = initialSpec?.params?.associate { it.key to it.defaultValue }.orEmpty(),
            )
        )
        // 预览区与错误行单独存，避免和输入状态互相触发重组。
        val previewState = mutableStateOf("")
        val errorState = mutableStateOf("")

        /** 重新算预览与错误提示。任何一处改动都要走它。 */
        fun refresh() {
            val cur = state.value
            val spec = specs.getOrNull(cur.specIndex)
            if (spec == null) {
                previewState.value = ""
                errorState.value = ""
                return
            }

            val missing = spec.missingRequired(cur.values)
            if (missing.isNotEmpty()) {
                previewState.value = context.getString(R.string.json_empty_preview)
                errorState.value = context.getString(
                    R.string.json_missing_params,
                    missing.joinToString("、") { it.label }
                )
                return
            }

            // JSON 参数先校验格式：与其生成一条游戏里报错的命令，不如当场拦住。
            spec.params.filter { it.type == ParamType.JSON }.forEach { param ->
                val raw = cur.values[param.key]
                if (!raw.isNullOrBlank()) {
                    val error = TextComponent.validate(raw)
                    if (error != null) {
                        previewState.value = context.getString(R.string.json_empty_preview)
                        errorState.value = context.getString(R.string.json_invalid_json, error)
                        return
                    }
                }
            }

            errorState.value = ""
            previewState.value = spec.build(cur.values) ?: context.getString(R.string.json_empty_preview)
        }

        /** 生成命令；缺必填或 JSON 非法时返回 null。 */
        fun buildCommand(): String? {
            val cur = state.value
            val spec = specs.getOrNull(cur.specIndex) ?: return null
            if (spec.missingRequired(cur.values).isNotEmpty()) return null
            spec.params.filter { it.type == ParamType.JSON }.forEach { param ->
                val raw = cur.values[param.key]
                if (!raw.isNullOrBlank() && TextComponent.validate(raw) != null) return null
            }
            return spec.build(cur.values)
        }

        refresh()

        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CaTheme {
                    JsonEditorScreen(
                        state = state.value,
                        specs = specs,
                        preview = previewState.value,
                        errorText = errorState.value,
                        onSpecChange = { index ->
                            val spec = specs.getOrNull(index)
                            state.value = JsonUiState(
                                specIndex = index,
                                values = spec?.params?.associate { it.key to it.defaultValue }.orEmpty(),
                            )
                            refresh()
                        },
                        onValueChange = { key, value ->
                            state.value = state.value.copy(values = state.value.values + (key to value))
                            refresh()
                        },
                        onQuickComponent = { key, id ->
                            insertComponent(state.value.values[key].orEmpty(), id)?.let { merged ->
                                state.value = state.value.copy(values = state.value.values + (key to merged))
                                refresh()
                            }
                        },
                        onQuickSelector = { key, value ->
                            state.value = state.value.copy(values = state.value.values + (key to value))
                            refresh()
                        },
                        onTogglePicking = {
                            state.value = state.value.copy(
                                picking = !state.value.picking,
                                query = "",
                            )
                        },
                        onQueryChange = { state.value = state.value.copy(query = it) },
                        onFormat = {
                            // 「格式化」：把 JSON 参数压成紧凑形式。
                            // 基岩版对空白不敏感，但聊天框输入长度有限，压掉空白能多塞几个组件。
                            var changed = false
                            val values = state.value.values.toMutableMap()
                            specs.getOrNull(state.value.specIndex)?.params
                                ?.filter { it.type == ParamType.JSON }
                                ?.forEach { param ->
                                    val raw = values[param.key].orEmpty()
                                    if (raw.isNotBlank() && TextComponent.validate(raw) == null) {
                                        val compact = TextComponent.compact(raw)
                                        if (compact != raw) {
                                            values[param.key] = compact
                                            changed = true
                                        }
                                    }
                                }
                            if (!changed) {
                                Toast.makeText(context, R.string.json_format_done, Toast.LENGTH_SHORT).show()
                            } else {
                                state.value = state.value.copy(values = values)
                                refresh()
                            }
                        },
                        onCopy = {
                            val command = buildCommand()
                            if (command == null) {
                                Toast.makeText(context, R.string.json_empty_preview, Toast.LENGTH_SHORT).show()
                            } else {
                                ClipboardUtil.copy(context, command)
                                ca.xanan.top.ui.dialog.OverlayDialogs.dismiss(hostBinding)
                            }
                        },
                        onInsert = {
                            val command = buildCommand()
                            if (command == null) {
                                Toast.makeText(context, R.string.json_empty_preview, Toast.LENGTH_SHORT).show()
                            } else {
                                hostBinding.commandInput.setText(command)
                                hostBinding.commandInput.setSelection(command.length)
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

    /**
     * 把组件模板追加到已有的 JSON 内容后面。
     *
     * 规则（与旧的「组件速插」按钮一致）：
     *  * 已经写过组件就补一个逗号；只有 `{` 或空气的时候不补；
     *  * 输入框原本可能带着玩家自己打的 `{`，追加到它后面；
     *  * 模板里的 `<占位>` 是留给玩家的，这里不动内容，只保证拼出来的 JSON 合法。
     *
     * @return 合并后的文本；找不到组件时返回 null
     */
    private fun insertComponent(current: String, componentId: String): String? {
        val component = ComponentLibrary.find(componentId) ?: return null
        val text = current.trim()
        val needComma = text.isNotEmpty() && !text.endsWith("{") && !text.endsWith(",")
        val piece = (if (needComma) "," else "") + component.template
        val base = if (text.isEmpty()) "{" else text
        return base + piece
    }
}
