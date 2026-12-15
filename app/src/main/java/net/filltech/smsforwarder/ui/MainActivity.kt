package net.filltech.smsforwarder.ui

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import net.filltech.smsforwarder.ui.theme.DiscordColors
import net.filltech.smsforwarder.ui.theme.SmsForwarderTheme

private val tabs = listOf("Aturan" to Icons.AutoMirrored.Filled.Rule, "Riwayat" to Icons.Filled.History, "Pengaturan" to Icons.Filled.Settings)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.RECEIVE_SMS)
        setContent {
            SmsForwarderTheme {
                var tab by rememberSaveable { mutableIntStateOf(1) }
                Scaffold(
                    containerColor = DiscordColors.Background,
                    bottomBar = {
                        NavigationBar(containerColor = DiscordColors.Bar) {
                            tabs.forEachIndexed { index, (label, icon) ->
                                NavigationBarItem(
                                    selected = tab == index,
                                    onClick = { tab = index },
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
                    Box(Modifier.padding(padding)) {
                        when (tab) {
                            0 -> RulesScreen()
                            1 -> HistoryScreen()
                            else -> SettingsScreen()
                        }
                    }
                }
            }
        }
    }
}
