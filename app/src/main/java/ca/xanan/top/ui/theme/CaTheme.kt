package ca.xanan.top.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 命令助手的 Compose 配色。
 *
 * 颜色值与原 `res/values/colors.xml` 一一对应 —— 迁移期间两套界面并存，
 * 必须保证同一个色号，否则切换到 Compose 界面时会看到明显色差。
 */
object CaColors {
    /** 面板底色：原版是纯白 */
    val PanelBackground = Color(0xFFFFFFFF)

    /** 标题栏与列表之间的浅灰 */
    val PanelHeader = Color(0xFFF2F2F2)

    /** 分隔线 */
    val PanelDivider = Color(0xFFE0E0E0)

    /** 底部输入栏底色（比面板略灰，让输入区有层次） */
    val InputBarBackground = Color(0xFFF7F7F7)

    /** 输入栏里的文字（CA / 关闭 按钮与输入内容） */
    val InputBarText = Color(0xFF212121)

    /** 输入框占位提示 */
    val InputBarHint = Color(0xFF9E9E9E)

    val TextPrimary = Color(0xFF212121)
    val TextSecondary = Color(0xFF757575)
    val TextDisabled = Color(0xFFBDBDBD)

    /** 主色：原版输入光标与「+」按钮附近是青绿色 */
    val BrandTeal = Color(0xFF009688)
    val BrandTealDark = Color(0xFF00796B)
    val BrandTealLight = Color(0xFFB2DFDB)

    /** 选中项高亮（列表行被按下、候选被选中） */
    val SelectedItem = Color(0xFFE0F2F1)

    /** 弹层遮罩 */
    val Scrim = Color(0x66000000)

    /** 错误提示（原版「价格不是整数」那一行的红字） */
    val ErrorRed = Color(0xFFE53935)

    val DialogBackground = Color(0xFFFFFFFF)
    val DialogItemPressed = Color(0xFFF5F5F5)
    val DialogDivider = Color(0xFFEEEEEE)

    /** 卡片底色（权限卡、官方群卡）：比面板白略暗一档，靠 1dp 边框区分层次 */
    val CardSurface = Color(0xFFFAFAFA)
}

/**
 * 尺寸常量。与原 `res/values/dimens.xml` 对应。
 *
 * 用 object 常量而不是 CompositionLocal：这台设备只有一个密度，
 * 不需要“换主题换尺寸”，多一层 CompositionLocal 只会让调用点更啰嗦。
 */
object CaDimens {
    val PanelCornerRadius = 12.dp

    val HeaderHeight = 48.dp
    val HeaderHorizontalPadding = 16.dp
    val HeaderTextSize = 15.sp

    val ListItemMinHeight = 48.dp
    val ListItemTextSize = 17.sp
    val ListItemPaddingHorizontal = 14.dp
    val ListItemPaddingVertical = 10.dp
    val ListIconSize = 22.dp

    val InputBarHeight = 52.dp
    val InputBarActionTextSize = 16.sp
    val InputBarFieldTextSize = 16.sp

    val DialogHorizontalMargin = 24.dp
    val DialogItemHeight = 56.dp
    val DialogItemTextSize = 17.sp
    val DialogItemPaddingHorizontal = 24.dp

    val BubbleSize = 48.dp
}

/** 浅色方案：本应用刻意只做浅色（原版就是浅色调），不提供深色主题。 */
private val CaColorScheme = lightColorScheme(
    primary = CaColors.BrandTeal,
    onPrimary = Color.White,
    primaryContainer = CaColors.BrandTealLight,
    onPrimaryContainer = CaColors.BrandTealDark,
    secondary = CaColors.BrandTealDark,
    onSecondary = Color.White,
    background = CaColors.PanelBackground,
    onBackground = CaColors.TextPrimary,
    surface = CaColors.PanelBackground,
    onSurface = CaColors.TextPrimary,
    surfaceVariant = CaColors.PanelHeader,
    onSurfaceVariant = CaColors.TextSecondary,
    error = CaColors.ErrorRed,
    onError = Color.White,
    outline = CaColors.PanelDivider,
    scrim = CaColors.Scrim,
)

/**
 * 字号阶梯。
 *
 * Material 默认的 bodyLarge 是 16sp，与本应用列表行（17sp）、
 * 输入框（16sp）都对不上，所以整张表按原 dimens.xml 重写一遍。
 */
private val CaTypography = Typography(
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = CaDimens.ListItemTextSize),
    bodyMedium = TextStyle(fontSize = CaDimens.InputBarFieldTextSize),
    labelLarge = TextStyle(fontSize = CaDimens.DialogItemTextSize),
    labelSmall = TextStyle(fontSize = 12.sp),
)

/** 圆角：卡片与弹层用 12dp，与 `panel_corner_radius` 一致。 */
private val CaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(CaDimens.PanelCornerRadius),
    large = RoundedCornerShape(CaDimens.PanelCornerRadius),
    extraLarge = RoundedCornerShape(16.dp),
)

/**
 * 应用主题。所有 Compose 界面都包在这一层里。
 *
 * 不接 `isSystemInDarkTheme()`：主界面底色跟原版一致固定为白色，
 * 跟随系统深色会让悬浮面板在游戏里变成黑底，与游戏画面不协调。
 */
@Composable
fun CaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CaColorScheme,
        typography = CaTypography,
        shapes = CaShapes,
        content = content,
    )
}
