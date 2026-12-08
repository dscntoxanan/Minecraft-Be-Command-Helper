package ca.xanan.top.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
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
import ca.xanan.top.ui.theme.CaColors
import ca.xanan.top.ui.theme.CaDimens

/**
 * 批量生成模板的界面状态。
 *
 * @property template 模板正文（含 `{占位符}`）
 * @property values 每个占位符当前填的取值串（英文逗号分隔），键是占位符名
 * @property names 模板里解析出的占位符名，按出现顺序、已去重
 * @property countText 生成条数的说明文字（空串表示还没算）
 */
data class BatchUiState(
    val template: String = "",
    val values: Map<String, String> = emptyMap(),
    val names: List<String> = emptyList(),
    val countText: String = "",
)

/**
 * 批量生成模板界面。
 *
 * 布局与旧的 `dialog_batch_template.xml` 一一对应：
 * 标题 → 「模板」小标题 → 多行模板输入框 → 「每个占位符的取值」小标题 →
 * 逐个占位符的「名字 = 取值」行 → 条数说明 → 分隔线 → 底部四个按钮。
 *
 * ⚠️ 输入框用 [BasicTextField] 而不是 Material 的 `TextField`：
 * 后者自带 56dp 最小高度、内边距和浮动标签，在这个原本就很紧的弹层里
 * 会把参数区挤没。BasicTextField 只给"能打字的一块区域"，尺寸完全由外层决定。
 *
 * ⚠️ 模板框**不加** `verticalScroll`：BasicTextField 自己就会把内容滚动到光标处，
 * 再套一层手势容器会和文本选择、滚动打架（试过）。超长时由 `heightIn(max)` 截断。
 */
@Composable
fun BatchTemplateScreen(
    state: BatchUiState,
    onTemplateChange: (String) -> Unit,
    onValueChange: (name: String, values: String) -> Unit,
    onPreview: () -> Unit,
    onCopyAll: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
) {
    val codeShape = RoundedCornerShape(6.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CaColors.DialogBackground)
            .padding(top = 12.dp, bottom = 8.dp),
    ) {
        Text(
            text = "批量生成模板",
            color = CaColors.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = CaDimens.DialogItemPaddingHorizontal,
                end = CaDimens.DialogItemPaddingHorizontal,
                bottom = 8.dp,
            ),
        )

        Text(
            text = "模板（用 {名字} 写占位符）",
            color = CaColors.TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(
                start = CaDimens.DialogItemPaddingHorizontal,
                end = CaDimens.DialogItemPaddingHorizontal,
                bottom = 4.dp,
            ),
        )

        // 中间区（模板框 + 取值 + 条数）可滚动。
        // ⚠️ 不能用 weight(1f)：这个 Column 的高度是 wrap_content，
        // 父容器没有确定高度时 weight 会把子项压成 0，内容整块消失（实测过）。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState()),
        ) {
        BasicTextField(
            value = state.template,
            onValueChange = onTemplateChange,
            textStyle = LocalTextStyle.current.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = CaColors.TextPrimary,
            ),
            cursorBrush = SolidColor(CaColors.BrandTeal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .heightIn(min = 72.dp, max = 140.dp)
                .background(CaColors.InputBarBackground, codeShape)
                .border(1.dp, CaColors.PanelDivider, codeShape)
                .padding(8.dp),
            decorationBox = { inner ->
                if (state.template.isEmpty()) {
                    Text(
                        text = "如 give @s diamond_sword {数量}",
                        color = CaColors.TextDisabled,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                inner()
            },
        )

        Text(
            text = "每个占位符的取值",
            color = CaColors.TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(
                start = CaDimens.DialogItemPaddingHorizontal,
                end = CaDimens.DialogItemPaddingHorizontal,
                top = 12.dp,
                bottom = 4.dp,
            ),
        )

        // 取值区：占位符多了也要能滚，给个上限免得把按钮顶出屏幕。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = CaDimens.DialogItemPaddingHorizontal,
                    end = CaDimens.DialogItemPaddingHorizontal,
                ),
        ) {
            if (state.names.isEmpty()) {
                Text(
                    text = "模板里还没有 {占位符}，先在上面写一个",
                    color = CaColors.TextDisabled,
                    fontSize = 11.sp,
                )
            } else {
                state.names.forEach { name ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "{$name} =",
                            color = CaColors.TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        BasicTextField(
                            value = state.values[name].orEmpty(),
                            onValueChange = { onValueChange(name, it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                color = CaColors.TextPrimary,
                            ),
                            cursorBrush = SolidColor(CaColors.BrandTeal),
                            modifier = Modifier
                                .weight(1f)
                                .background(CaColors.InputBarBackground, codeShape)
                                .border(1.dp, CaColors.PanelDivider, codeShape)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            decorationBox = { inner ->
                                if (state.values[name].isNullOrEmpty()) {
                                    Text(
                                        text = "1,2,3",
                                        color = CaColors.TextDisabled,
                                        fontSize = 13.sp,
                                    )
                                }
                                inner()
                            },
                        )
                    }
                }
            }
        }

        if (state.countText.isNotEmpty()) {
            Text(
                text = state.countText,
                color = CaColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(
                    start = CaDimens.DialogItemPaddingHorizontal,
                    end = CaDimens.DialogItemPaddingHorizontal,
                    top = 10.dp,
                ),
            )
        }

        }  // 中间可滚动区结束

        HorizontalDivider(
            color = CaColors.DialogDivider,
            thickness = 1.dp,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BatchAction("关闭", CaColors.TextSecondary, onClose)
            BatchAction("预览", CaColors.BrandTeal, onPreview)
            BatchAction("存进命令库", CaColors.BrandTeal, onSave)
            BatchAction("复制全部", CaColors.BrandTeal, onCopyAll)
        }
    }
}

/** 底部一个文字按钮。48dp 高，左右各 16dp 内边距，与原 XML 一致。 */
@Composable
private fun BatchAction(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text = text,
        color = color,
        fontSize = 14.sp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}
