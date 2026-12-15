package net.filltech.smsforwarder.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import net.filltech.smsforwarder.ui.theme.DiscordColors
import net.filltech.smsforwarder.ui.theme.SmsForwarderTheme

private val tabs = listOf("Aturan" to Icons.AutoMirrored.Filled.Rule, "Riwayat" to Icons.Filled.History, "Pengaturan" to Icons.Filled.Settings)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighestRefreshRate()
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.RECEIVE_SMS)
        setContent {
            SmsForwarderTheme {
                val pager = rememberPagerState(initialPage = 1) { tabs.size }
                val scope = rememberCoroutineScope()
                Scaffold(
                    containerColor = DiscordColors.Background,
                    bottomBar = {
                        NavigationBar(containerColor = DiscordColors.Bar) {
                            tabs.forEachIndexed { index, (label, icon) ->
                                NavigationBarItem(
                                    selected = pager.currentPage == index,
                                    onClick = { scope.launch { pager.animateScrollToPage(index) } },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DiscordColors.Title,
                                        selectedTextColor = DiscordColors.Title,
                                        unselectedIconColor = DiscordColors.Muted,
                                        unselectedTextColor = DiscordColors.Muted,
                                        indicatorColor = Color.Transparent,
                                    ),
                                )
                            }
                        }
                    },
                ) { padding ->
                    HorizontalPager(pager, Modifier.padding(padding)) { page ->
                        when (page) {
                            0 -> RulesScreen()
                            1 -> HistoryScreen()
                            else -> SettingsScreen()
                        }
                    }
                }
            }
        }
    }

    // Android picks 60 Hz by default on many phones; ask for the fastest mode at the current resolution (90/120 Hz where supported).
    private fun requestHighestRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val display = display ?: return
        val current = display.mode
        val fastest = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = fastest.modeId }
    }
}
