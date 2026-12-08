package ca.xanan.top.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.xanan.top.R
import ca.xanan.top.ui.theme.CaColors
import ca.xanan.top.ui.theme.CaDimens

/**
 * 三项权限/服务的状态快照。
 *
 * 由 [ca.xanan.top.ui.MainActivity] 在 `onResume` 与权限回调里重新计算后推下来，
 * Compose 只负责显示 —— 状态提升到 Activity 是因为这些值只能由 Activity 查询系统。
 */
data class PermissionUiState(
    val overlayGranted: Boolean = false,
    val accessibilityReady: Boolean = false,
    val notificationGranted: Boolean = false,
)

/**
 * 主界面：权限与引导页。
 *
 * 这一页只干一件事：把用户送进悬浮面板。所以排版顺序是
 * 「标题 → 三张权限卡 → 启动按钮 → 官方群 → 用法说明」，
 * 悬浮窗权限没给时启动按钮直接置灰，不让用户点了没反应。
 *
 * 所有文案都走 `stringResource`，与迁移前的 `activity_main.xml` 逐字一致。
 */
@Composable
fun MainScreen(
    state: PermissionUiState,
    statsText: String,
    onOverlayCardClick: () -> Unit,
    onAccessibilityCardClick: () -> Unit,
    onStartPanelClick: () -> Unit,
    onStopPanelClick: () -> Unit,
    onQqGroupClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CaColors.PanelBackground)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 28.dp, end = 20.dp, bottom = 32.dp),
    ) {
        // ── 标题 ────────────────────────────────────────────────────────
        Text(
            text = stringResource(R.string.main_title),
            color = CaColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.main_subtitle),
            modifier = Modifier.padding(top = 4.dp),
            color = CaColors.TextSecondary,
            fontSize = 13.sp,
        )
        Text(
            text = statsText,
            modifier = Modifier.padding(top = 8.dp),
            color = CaColors.BrandTeal,
            fontSize = 13.sp,
        )

        // ── 权限区 ──────────────────────────────────────────────────────
        SectionLabel(R.string.section_permissions, topPadding = 24.dp)

        PermissionCard(
            title = stringResource(R.string.permission_overlay_title),
            desc = stringResource(R.string.permission_overlay_desc),
            // 悬浮窗是硬性前提：已开启显示「已开启」，否则显示「未开启 · 必填」
            stateText = stringResource(
                if (state.overlayGranted) R.string.state_granted else R.string.state_required
            ),
            stateHighlighted = state.overlayGranted,
            topPadding = 8.dp,
            onClick = onOverlayCardClick,
        )

        PermissionCard(
            title = stringResource(R.string.permission_accessibility_title),
            desc = stringResource(R.string.permission_accessibility_desc),
            // 无障碍是可选的，没开只提示「可选」，不用红的催
            stateText = stringResource(
                if (state.accessibilityReady) R.string.state_enabled else R.string.state_optional
            ),
            stateHighlighted = state.accessibilityReady,
            topPadding = 10.dp,
            onClick = onAccessibilityCardClick,
        )

        // 通知权限不可点（没有可跳的设置页入口，系统会自己弹），所以只显示不响应
        PermissionCard(
            title = stringResource(R.string.permission_notification_title),
            desc = stringResource(R.string.permission_notification_desc),
            stateText = stringResource(
                if (state.notificationGranted) R.string.state_granted else R.string.state_recommended
            ),
            stateHighlighted = state.notificationGranted,
            topPadding = 10.dp,
            onClick = null,
        )

        // ── 操作按钮 ────────────────────────────────────────────────────
        StartPanelButton(
            enabled = state.overlayGranted,
            onClick = onStartPanelClick,
            modifier = Modifier.padding(top = 22.dp),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onStopPanelClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.action_stop_panel),
                color = CaColors.TextSecondary,
                fontSize = 14.sp,
            )
        }

        // ── 官方交流群 ──────────────────────────────────────────────────
        // 放在「怎么用」之前：用户更早看到群号，找人也更快。
        SectionLabel(R.string.section_community, topPadding = 26.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CaColors.CardSurface)
                .border(1.dp, CaColors.PanelDivider, RoundedCornerShape(8.dp))
                .clickable(onClick = onQqGroupClick)
                .padding(14.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.qq_group_title),
                        modifier = Modifier.weight(1f),
                        color = CaColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.qq_group_number),
                        color = CaColors.BrandTeal,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = stringResource(R.string.qq_group_desc),
                    modifier = Modifier.padding(top = 4.dp),
                    color = CaColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        // ── 用法说明 ────────────────────────────────────────────────────
        SectionLabel(R.string.section_usage, topPadding = 26.dp)

        Text(
            text = stringResource(R.string.usage_body),
            modifier = Modifier.padding(top = 8.dp),
            color = CaColors.TextPrimary,
            fontSize = 13.sp,
            lineHeight = 21.sp, // 原 XML 是 lineSpacingExtra=4dp，13sp+4dp 折合约 21sp 行高
        )
    }
}

/** 小标题（「运行前需要准备」「官方交流群」「怎么用」），统一样式避免三处各写一遍。 */
@Composable
private fun SectionLabel(resId: Int, topPadding: androidx.compose.ui.unit.Dp) {
    Spacer(Modifier.height(topPadding))
    Text(
        text = stringResource(resId),
        color = CaColors.TextSecondary,
        fontSize = 13.sp,
    )
}

/**
 * 权限卡片：浅灰底 + 1dp 细边框 + 8dp 圆角，整张卡可点。
 *
 * [onClick] 为 null 时只展示不响应（通知权限那张卡就是这种）。
 */
@Composable
private fun PermissionCard(
    title: String,
    desc: String,
    stateText: String,
    stateHighlighted: Boolean,
    topPadding: androidx.compose.ui.unit.Dp,
    onClick: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding)
            .clip(shape)
            .background(CaColors.CardSurface)
            .border(1.dp, CaColors.PanelDivider, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                color = CaColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stateText,
                color = if (stateHighlighted) CaColors.BrandTeal else CaColors.TextSecondary,
                fontSize = 13.sp,
            )
        }
        Text(
            text = desc,
            color = CaColors.TextSecondary,
            fontSize = 12.sp,
        )
    }
}

/**
 * 主按钮：主色青绿圆角，禁用时变灰 —— 与迁移前的 `bg_primary_button.xml` 三态一致
 * （enabled=#009688 / pressed=#00796B / disabled=#BDBDBD）。
 *
 * 不用 Material 的 `Button`：它自带 elevation、最小宽度与内容内边距，
 * 会把 52dp 的固定高度和整行宽度挤掉，得写一堆 `ButtonDefaults` 才能还原，
 * 不如直接画一个 Box。
 */
@Composable
private fun StartPanelButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(if (enabled) CaColors.BrandTeal else CaColors.TextDisabled)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.action_start_panel),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
