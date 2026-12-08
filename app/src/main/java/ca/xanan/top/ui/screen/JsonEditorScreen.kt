package ca.xanan.top.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.xanan.top.json.CommandSpec
import ca.xanan.top.json.ParamType
import ca.xanan.top.ui.theme.CaColors
import ca.xanan.top.ui.theme.CaDimens

/**
 * 代码栏的界面状态。
 *
 * @property specIndex 当前选中的命令在 [specs] 里的下标；-1 表示还没选
 * @property values 参数 key → 当前填的值
 * @property picking 是否正在展开"选命令"的列表
 * @property query 选命令列表里的搜索词
 */
data class JsonUiState(
    val specIndex: Int = -1,
    val values: Map<String, String> = emptyMap(),
    val picking: Boolean = false,
    val query: String = "",
)

/**
 * 代码栏（JSON 命令生成器）。
 *
 * 布局与旧的 `dialog_json_editor.xml` 一致，从上到下：
 * 标题 → 命令选择 → 实时预览 → 错误提示 → 分隔线 →
 * **参数区（可滚动）** → 分隔线 → 底部四个按钮。
 *
 * ── 与 XML 版的两点不同 ────────────────────────────────────────────────────
 * 1. **命令选择从 Spinner 换成"点开一个带搜索的列表"**：98 条命令铺成下拉框，
 *    手机上调不到想要的项；带搜索框可以直接打 `titleraw` 定位。
 * 2. **参数控件全部用 Compose**：`CHOICE` 用一排 chip、`BOOLEAN` 用 Switch、
 *    其余用 [BasicTextField]。原来 `collectValues()` 要遍历 View 树取值，
 *    现在值直接躺在 `state.values` 里。
 */
@Composable
fun JsonEditorScreen(
    state: JsonUiState,
    specs: List<CommandSpec>,
    preview: String,
    errorText: String,
    onSpecChange: (Int) -> Unit,
    onValueChange: (key: String, value: String) -> Unit,
    onQuickComponent: (key: String, template: String) -> Unit,
    onQuickSelector: (key: String, value: String) -> Unit,
    onTogglePicking: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFormat: () -> Unit,
    onCopy: () -> Unit,
    onInsert: () -> Unit,
    onClose: () -> Unit,
) {
    val codeShape = RoundedCornerShape(6.dp)
    val spec = specs.getOrNull(state.specIndex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CaColors.DialogBackground)
            .padding(top = 12.dp, bottom = 8.dp),
    ) {
        Text(
            text = "生成 JSON 命令",
            color = CaColors.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = CaDimens.DialogItemPaddingHorizontal,
                end = CaDimens.DialogItemPaddingHorizontal,
                bottom = 8.dp,
            ),
        )

        // ── 命令选择 ──────────────────────────────────────────────────────
        if (state.picking) {
            // 展开态：搜索框 + 可滚动的命令列表
            BasicTextField(
                value = state.query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = CaColors.TextPrimary),
                cursorBrush = SolidColor(CaColors.BrandTeal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(CaColors.InputBarBackground, codeShape)
                    .border(1.dp, CaColors.PanelDivider, codeShape)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                decorationBox = { inner ->
                    if (state.query.isEmpty()) {
                        Text(text = "搜索命令，如 titleraw", color = CaColors.TextDisabled, fontSize = 13.sp)
                    }
                    inner()
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                val q = state.query.trim()
                specs.forEachIndexed { index, s ->
                    val label = "${s.category} · ${s.keyword}"
                    if (q.isEmpty() || label.contains(q, ignoreCase = true)) {
                        Text(
                            text = label,
                            color = if (index == state.specIndex) CaColors.BrandTeal else CaColors.TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSpecChange(index) }
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        } else {
            Text(
                text = spec?.let { "${it.category} · ${it.keyword}" } ?: "点这里选一条命令",
                color = CaColors.BrandTeal,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(CaColors.InputBarBackground, codeShape)
                    .border(1.dp, CaColors.PanelDivider, codeShape)
                    .clickable(onClick = onTogglePicking)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }

        // ── 实时预览 ──────────────────────────────────────────────────────
        Text(
            text = "实时预览",
            color = CaColors.TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(
                start = CaDimens.DialogItemPaddingHorizontal,
                end = CaDimens.DialogItemPaddingHorizontal,
                top = 10.dp,
            ),
        )
        Text(
            text = preview,
            color = CaColors.TextPrimary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .heightIn(min = 56.dp, max = 120.dp)
                .background(CaColors.InputBarBackground, codeShape)
                .border(1.dp, CaColors.PanelDivider, codeShape)
                .verticalScroll(rememberScrollState())
                .padding(8.dp),
        )

        if (errorText.isNotEmpty()) {
            Text(
                text = errorText,
                color = CaColors.ErrorRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(
                    start = CaDimens.DialogItemPaddingHorizontal,
                    end = CaDimens.DialogItemPaddingHorizontal,
                    top = 4.dp,
                ),
            )
        }

        HorizontalDivider(
            color = CaColors.DialogDivider,
            thickness = 1.dp,
            modifier = Modifier.padding(top = 8.dp),
        )

        // ── 参数区 ────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 300.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = CaDimens.DialogItemPaddingHorizontal,
                    vertical = 8.dp,
                ),
        ) {
            if (spec == null) {
                Text(
                    text = "先选一条命令",
                    color = CaColors.TextDisabled,
                    fontSize = 12.sp,
                )
            } else {
                spec.params.forEach { param ->
                    Text(
                        text = if (param.required) "${param.label} *" else param.label,
                        color = CaColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    )

                    val current = state.values[param.key] ?: param.defaultValue

                    when (param.type) {
                        ParamType.BOOLEAN -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Switch(
                                checked = current == "true",
                                onCheckedChange = { onValueChange(param.key, if (it) "true" else "false") },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = CaColors.BrandTeal,
                                ),
                                modifier = Modifier.size(width = 44.dp, height = 26.dp),
                            )
                            Text(
                                text = if (current == "true") "是" else "否",
                                color = CaColors.TextPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }

                        ParamType.CHOICE -> {
                            val choices = param.choices.ifEmpty { listOf(param.defaultValue) }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                choices.forEachIndexed { i, value ->
                                    val label = param.suggestionLabels.getOrNull(i) ?: value
                                    val selected = current == value
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else CaColors.BrandTeal,
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .background(
                                                if (selected) CaColors.BrandTeal else CaColors.SelectedItem,
                                                codeShape,
                                            )
                                            .clickable { onValueChange(param.key, value) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        ParamType.JSON -> BasicTextField(
                            value = current,
                            onValueChange = { onValueChange(param.key, it) },
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = CaColors.TextPrimary,
                            ),
                            cursorBrush = SolidColor(CaColors.BrandTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp, max = 140.dp)
                                .background(CaColors.InputBarBackground, codeShape)
                                .border(1.dp, CaColors.PanelDivider, codeShape)
                                .padding(8.dp),
                            decorationBox = { inner ->
                                if (current.isEmpty()) {
                                    Text(
                                        text = param.hint.ifEmpty { "{\"rawtext\":[{\"text\":\"你好\"}]}" },
                                        color = CaColors.TextDisabled,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                inner()
                            },
                        )

                        else -> BasicTextField(
                            value = current,
                            onValueChange = { onValueChange(param.key, it) },
                            singleLine = param.type != ParamType.LONG_TEXT,
                            textStyle = TextStyle(fontSize = 13.sp, color = CaColors.TextPrimary),
                            cursorBrush = SolidColor(CaColors.BrandTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CaColors.InputBarBackground, codeShape)
                                .border(1.dp, CaColors.PanelDivider, codeShape)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            decorationBox = { inner ->
                                if (current.isEmpty() && param.hint.isNotEmpty()) {
                                    Text(
                                        text = param.hint,
                                        color = CaColors.TextDisabled,
                                        fontSize = 13.sp,
                                    )
                                }
                                inner()
                            },
                        )
                    }

                    // 物品组件参数额外给一排「组件速插」
                    if (param.key == "components" && param.type == ParamType.JSON) {
                        QuickRow(
                            items = COMPONENT_QUICK.map { id ->
                                id to id.substringAfter(':').replace('_', ' ')
                            },
                            onPick = { id -> onQuickComponent(param.key, id) },
                        )
                    }
                }

                // 目标选择器快捷值
                if (spec.params.any { it.type == ParamType.SELECTOR }) {
                    val selectorKey = spec.params.first { it.type == ParamType.SELECTOR }.key
                    QuickRow(
                        items = listOf("@a", "@p", "@s", "@r", "@e").map { it to it },
                        onPick = { value -> onQuickSelector(selectorKey, value) },
                    )
                }
            }
        }

        HorizontalDivider(color = CaColors.DialogDivider, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JsonAction("关闭", CaColors.TextSecondary, onClose)
            JsonAction("格式化", CaColors.BrandTeal, onFormat)
            JsonAction("复制", CaColors.BrandTeal, onCopy)
            JsonAction("插入", CaColors.BrandTeal, onInsert)
        }
    }
}

/** 一排横向可滚的快捷 chip。 */
@Composable
private fun QuickRow(items: List<Pair<String, String>>, onPick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { (id, label) ->
            Box(
                modifier = Modifier
                    .background(CaColors.SelectedItem, RoundedCornerShape(6.dp))
                    .clickable { onPick(id) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(text = label, color = CaColors.BrandTeal, fontSize = 12.sp)
            }
        }
    }
}

/** 底部一个文字按钮。 */
@Composable
private fun JsonAction(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text = text,
        color = color,
        fontSize = 14.sp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

/** 组件速插里放哪几个 —— 只放最常用的，完整 22 个靠输入框补全。 */
private val COMPONENT_QUICK = listOf(
    "item_name",
    "lore",
    "enchantments",
    "minecraft:can_place_on",
    "minecraft:can_destroy",
    "minecraft:item_lock",
    "minecraft:keep_on_death",
)
