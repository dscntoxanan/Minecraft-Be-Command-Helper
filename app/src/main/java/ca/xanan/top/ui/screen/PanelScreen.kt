package ca.xanan.top.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.xanan.top.R
import ca.xanan.top.data.CommandEntry
import ca.xanan.top.ui.theme.CaColors
import ca.xanan.top.ui.theme.CaDimens

/**
 * 悬浮面板的三种下半屏形态。
 *
 * `Help` 里塞的是**已有的 View 实现**（[ca.xanan.top.ui.CompletionPanel] 直接往
 * LinearLayout 里塞候选行），迁移期间用 AndroidView 桥接，不重写它 ——
 * 那一块的排版与 `CommandCompletion` 的返回结构强耦合，重写收益低、风险高。
 */
enum class PanelBody { List, Empty, Help }

/**
 * 悬浮面板的全部可观察状态。
 *
 * 由 [ca.xanan.top.service.PanelService] 持有；Compose 侧只读它，并通过回调回传意图。
 *
 * 之所以把 `TextFieldValue` 整个放进来而不是只放 `String`：光标位置、
 * 选区、输入法未上屏的组合文本都在这一个对象里，
 * 只传 String 会让中文输入法的候选状态每次重组都丢一次。
 */
data class PanelUiState(
    val headerTitle: String = "",
    val entries: List<CommandEntry> = emptyList(),
    val body: PanelBody = PanelBody.List,
)

/**
 * 悬浮面板界面。
 *
 * ```
 * ┌─────────────────────────────┐
 * │ 历史                  (小球) │  <- 标题栏，浅灰；整条可拖动窗口
 * ├─────────────────────────────┤
 * │ 命令列表 / 空态 / 候选面板    │
 * ├─────────────────────────────┤
 * │ CA   +  [命令      ]    关闭 │  <- 底部输入栏
 * └─────────────────────────────┘
 * ```
 *
 * @param onHeaderDragBy 标题栏拖动回调，参数是本次的垂直位移（px）。
 *       窗口位置由 Service 改 `WindowManager.LayoutParams.y`，
 *       Compose 这边只负责把手指位移报上去。
 * @param helpContent 下半屏为 [PanelBody.Help] 时渲染的内容（AndroidView 桥接）。
 */
@Composable
fun PanelScreen(
    state: PanelUiState,
    onHeaderClick: () -> Unit,
    onBubbleClick: () -> Unit,
    onHeaderDragBy: (Float) -> Unit,
    onEntryClick: (CommandEntry) -> Unit,
    onEntryCopy: (CommandEntry) -> Unit,
    onEntryLongPress: (CommandEntry) -> Unit,
    onCaClick: () -> Unit,
    onAddClick: () -> Unit,
    onCloseClick: () -> Unit,
    onCloseLongClick: () -> Unit,
    helpContent: @Composable () -> Unit,
    inputField: @Composable () -> Unit,
    keyboardOpen: Boolean = false,
) {
    Column(modifier = Modifier.fillMaxSize()) {

        // ── 标题栏 ──────────────────────────────────────────────────────
        // 整条都是拖动把手：只抓右边小球很难点中，实测手感很差。
        //
        // ⚠️ 键盘弹出时**不画标题栏**。悬浮窗在键盘弹起时会被系统压到键盘上方，
        // 横屏下只剩约 347px；标题栏(48dp≈163px) + 输入栏(52dp≈176px) = 339px，
        // 再留着标题栏，候选区就只剩 8px —— 打字时候选全被挤没，等于不能用。
        // 收起键盘后标题栏会立刻回来，不影响拖动。
        if (!keyboardOpen) Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CaDimens.HeaderHeight)
                .background(CaColors.PanelHeader)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onHeaderDragBy(dragAmount.y)
                    }
                }
                .padding(horizontal = CaDimens.HeaderHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.headerTitle,
                modifier = Modifier
                    .weight(1f)
                    // 点标题在「历史 / 收藏」之间切换
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onHeaderClick() })
                    },
                color = CaColors.TextPrimary,
                fontSize = CaDimens.HeaderTextSize,
                fontWeight = FontWeight.Medium,
            )
            Box(
                modifier = Modifier
                    .size(CaDimens.ListIconSize)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onBubbleClick() })
                    },
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_bubble_round),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        if (!keyboardOpen) HorizontalDivider()

        // ── 中段 ────────────────────────────────────────────────────────
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (state.body) {
                PanelBody.List -> CommandList(
                    entries = state.entries,
                    onClick = onEntryClick,
                    onCopy = onEntryCopy,
                    onLongPress = onEntryLongPress,
                )

                PanelBody.Empty -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CaColors.PanelBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.panel_empty),
                        color = CaColors.TextDisabled,
                        fontSize = 15.sp,
                    )
                }

                PanelBody.Help -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CaColors.PanelBackground),
                ) {
                    helpContent()
                }
            }
        }

        HorizontalDivider()

        // ── 底部输入栏 ──────────────────────────────────────────────────
        InputBar(
            inputField = inputField,
            onCaClick = onCaClick,
            onAddClick = onAddClick,
            onCloseClick = onCloseClick,
            onCloseLongClick = onCloseLongClick,
        )
    }
}

/** 1dp 分隔线。三处都要用，抽出来省得每处写一遍 `Box + background`。 */
@Composable
private fun HorizontalDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(CaColors.PanelDivider),
    )
}

/**
 * 命令列表。
 *
 * 单行结构与原 `item_command.xml` 一致：左边命令文本（最多 3 行，超出省略），
 * 右边固定一个剪贴板图标。用 weight 保证图标永远贴右，不因为命令太长被挤出屏幕。
 */
@Composable
private fun CommandList(
    entries: List<CommandEntry>,
    onClick: (CommandEntry) -> Unit,
    onCopy: (CommandEntry) -> Unit,
    onLongPress: (CommandEntry) -> Unit,
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(CaColors.PanelBackground),
        // 与原 RecyclerView 一致：底部留 4dp，最后一行不贴边
        contentPadding = PaddingValues(bottom = 4.dp),
    ) {
        items(entries, key = { entry -> entry.createdAt to entry.text }) { entry ->
            CommandRow(
                entry = entry,
                onClick = { onClick(entry) },
                onCopy = { onCopy(entry) },
                onLongPress = { onLongPress(entry) },
            )
        }
    }
}

/** 列表单行。 */
@Composable
private fun CommandRow(
    entry: CommandEntry,
    onClick: () -> Unit,
    onCopy: () -> Unit,
    onLongPress: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 行高下限 48dp：命令只有一行时也保证可点区域够大
            .heightIn(min = CaDimens.ListItemMinHeight)
            .pointerInput(entry) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongPress() },
                )
            }
            .padding(
                start = CaDimens.ListItemPaddingHorizontal,
                top = CaDimens.ListItemPaddingVertical,
                end = 6.dp,
                bottom = CaDimens.ListItemPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = entry.text,
            modifier = Modifier.weight(1f),
            color = CaColors.TextPrimary,
            fontSize = CaDimens.ListItemTextSize,
            lineHeight = 22.sp, // 原 lineSpacingExtra=2dp，17sp+2dp 折合约 22sp
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .pointerInput(entry) {
                    detectTapGestures(onTap = { onCopy() })
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_clipboard),
                contentDescription = stringResource(R.string.panel_copy),
                modifier = Modifier.size(22.dp),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

/**
 * 底部输入栏：CA / + / 输入框 / 关闭。
 *
 * 输入框刻意固定单行（`singleLine = true`）：
 * 它是常驻控件，一旦被长命令撑高，整个面板会往上顶，
 * 把 CA / 关闭 两个按钮推离原位（实测踩过：粘一条三行命令后菜单点不中）。
 */
@Composable
private fun InputBar(
    inputField: @Composable () -> Unit,
    onCaClick: () -> Unit,
    onAddClick: () -> Unit,
    onCloseClick: () -> Unit,
    onCloseLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(CaDimens.InputBarHeight)
            .background(CaColors.InputBarBackground),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // CA：打开菜单
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(56.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { onCaClick() }) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.panel_ca),
                color = CaColors.InputBarText,
                fontSize = CaDimens.InputBarActionTextSize,
            )
        }

        // +：空输入时从剪贴板读，非空时存进历史并清空
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(48.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { onAddClick() }) },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.ca_insert),
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit,
            )
        }

        // 输入框：EditText 由 Service 通过 AndroidView 插进来。
        //
        // 这里刻意**不**用 BasicTextField：补全面板 CompletionPanel 的点击补全要调
        // EditText 的 setSelection / getText，TextWatcher 与 IME 的 actionSend
        // 也都挂在 EditText 上；换成 BasicTextField 等于把一块已验证工作的逻辑
        // 全部重写，风险远大于收益。
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            inputField()
        }

        // 关闭：点 = 发送并收起；长按 = 复制
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(64.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onCloseClick() },
                        onLongPress = { onCloseLongClick() },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.panel_close),
                color = CaColors.InputBarText,
                fontSize = CaDimens.InputBarActionTextSize,
            )
        }
    }
}
