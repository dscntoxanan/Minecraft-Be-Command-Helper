package ca.xanan.top.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import ca.xanan.top.R
import ca.xanan.top.data.CommandStore
import ca.xanan.top.service.PanelService
import ca.xanan.top.service.PasteAccessibilityService
import ca.xanan.top.ui.screen.MainScreen
import ca.xanan.top.ui.screen.PermissionUiState
import ca.xanan.top.ui.theme.CaTheme
import ca.xanan.top.util.ClipboardUtil
import kotlinx.coroutines.launch

/**
 * 主界面（设置与引导页）。界面部分已完全 Compose 化，见 [MainScreen]。
 *
 * 这个 App 的「主界面」其实不是命令面板 —— 面板是悬浮窗，不归 Activity 管。
 * Activity 负责的是**把用户送进面板所需的三件事**：
 *
 *  1. 悬浮窗权限（Android 6+ 的 `SYSTEM_ALERT_WINDOW` 是特殊权限，必须跳设置页手动开）；
 *  2. 通知权限（Android 13+，前台服务常驻通知需要）；
 *  3. 无障碍服务（可选，开了才能一键粘进游戏）。
 *
 * 外加一个「立即启动面板」的按钮和历史统计。这样设计的好处是：权限没给全时，
 * 用户在这里能看到**缺什么、为什么缺**，而不是点一下按钮毫无反应。
 *
 * ## 为什么权限状态用 `mutableStateOf` 而不是 `remember`
 *
 * 权限判定的结果来自系统（`Settings.canDrawOverlays` / `checkSelfPermission`），
 * 只有 Activity 能可靠地重新查询（`onResume` 时用户可能刚从设置页回来）。
 * Compose 侧只负责**显示**，所以状态提升到 Activity，用可变 State 反向驱动重组。
 */
class MainActivity : AppCompatActivity() {

    /** 三项权限状态 + 历史统计。Compose 观察这几个 State 自动重组。 */
    private var uiState by mutableStateOf(PermissionUiState())

    /** 历史条数与收藏条数文案，`CommandStore` 每次变更都会推新值。 */
    private var statsText by mutableStateOf("")

    /** 悬浮窗权限结果回调：用户从设置页回来后立刻刷新状态。 */
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshPermissionState()
    }

    /** 通知权限请求（Android 13+）。 */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, R.string.hint_notification_denied, Toast.LENGTH_LONG).show()
        }
        refreshPermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 统计文案先给个初值，避免首帧闪一下空串。
        statsText = getString(R.string.stats_format, 0, 0)

        setContent {
            CaTheme {
                MainScreen(
                    state = uiState,
                    statsText = statsText,
                    onOverlayCardClick = { requestOverlayPermission() },
                    onAccessibilityCardClick = { openAccessibilitySettings() },
                    onStartPanelClick = { startPanelOrAskPermission() },
                    onStopPanelClick = { stopPanel() },
                    onQqGroupClick = { copyQqGroup() },
                )
            }
        }

        observeStats()
        requestNotificationPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        // 从系统设置页回到本页时，权限状态可能已经变了。
        refreshPermissionState()
    }

    /** 历史条数与收藏条数实时更新。 */
    private fun observeStats() {
        lifecycleScope.launch {
            CommandStore.entries.collect { list ->
                val favorites = list.count { it.favorite }
                statsText = getString(R.string.stats_format, list.size, favorites)
            }
        }
    }

    /**
     * 启动悬浮面板。
     *
     * 没有悬浮窗权限就直接引导去开，**不做「点了没反应」**——
     * 那是用户最常报的问题之一。
     */
    private fun startPanelOrAskPermission() {
        if (canDrawOverlays()) {
            PanelService.start(this, PanelService.ACTION_SHOW_PANEL)
            // 面板已经浮在屏幕上了，把 Activity 退到后台，别挡着游戏。
            moveTaskToBack(true)
        } else {
            Toast.makeText(this, R.string.toast_overlay_permission_required, Toast.LENGTH_LONG).show()
            requestOverlayPermission()
        }
    }

    private fun stopPanel() {
        PanelService.stop(this)
        Toast.makeText(this, R.string.hint_panel_stopped, Toast.LENGTH_SHORT).show()
    }

    /** 官方群：点一下把群号复制走，省得用户对着屏幕手抄十位数字。 */
    private fun copyQqGroup() {
        val group = getString(R.string.qq_group_number)
        ClipboardUtil.copy(this, group, getString(R.string.qq_group_title))
        Toast.makeText(this, getString(R.string.qq_group_copied, group), Toast.LENGTH_SHORT).show()
    }

    /**
     * 请求悬浮窗权限。
     *
     * 注意不能用 `requestPermissions` —— `SYSTEM_ALERT_WINDOW` 属于「特殊权限」，
     * 只能通过 `ACTION_MANAGE_OVERLAY_PERMISSION` 跳到系统设置页由用户手动开启。
     */
    private fun requestOverlayPermission() {
        if (canDrawOverlays()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            runCatching { overlayPermissionLauncher.launch(intent) }
                .onFailure {
                    // 个别定制 ROM 没有这个 Activity，退回应用详情页。
                    runCatching {
                        startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:$packageName")
                            )
                        )
                    }
                }
        }
    }

    private fun canDrawOverlays(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }.onFailure {
            Toast.makeText(this, R.string.hint_open_accessibility_failed, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Android 13+ 需要显式申请通知权限。
     *
     * 不给也不影响面板工作（前台服务仍会启动），但用户就看不到那条常驻通知，
     * 在部分 ROM 上会让服务更容易被清理，所以要主动问一次。
     */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** 把三项权限/服务的当前状态重新算一遍，推给 Compose。 */
    private fun refreshPermissionState() {
        uiState = PermissionUiState(
            overlayGranted = canDrawOverlays(),
            accessibilityReady = PasteAccessibilityService.isReady(),
            notificationGranted = notificationGranted(),
        )
    }

    private fun notificationGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}
