package com.atlasopen.client.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlasopen.client.jni.AtlasNativeBridge
import com.atlasopen.client.ui.AtlasUiState
import com.atlasopen.client.ui.AtlasViewModel
import com.atlasopen.client.ui.theme.*

@Composable
fun SettingsScreen(
    state: AtlasUiState,
    viewModel: AtlasViewModel
) {
    val t = viewModel.translations
    val s = state.bundle.settings
    var showVsyncWarning by remember { mutableStateOf(false) }
    var gyroResult by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = t.get("menu.client_settings", "Client Settings"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AtlasTextPrimary
        )

        // Language selector
        Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t.get("settings.language.name", "Language"), fontWeight = FontWeight.SemiBold, color = AtlasTextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(t.supportedLanguages) { (code, name) ->
                        FilterChip(
                            selected = s.language == code,
                            onClick = { viewModel.updateSettings { it.copy(language = code) } },
                            label = { Text(name) }
                        )
                    }
                }
            }
        }

        // Interface Settings
        Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Interface", fontWeight = FontWeight.SemiBold, color = AtlasAccent)

                SettingToggle(
                    label = t.get("settings.disable_watermark.name", "Disable Watermark"),
                    checked = s.disableWatermark,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(disableWatermark = v) } }
                )
                SettingToggle(
                    label = t.get("settings.menu_button.name", "Floating Menu Button"),
                    checked = s.menuButton,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(menuButton = v) } }
                )
                SettingToggle(
                    label = t.get("settings.menu_blur.name", "Menu Blur"),
                    checked = s.menuBlur,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(menuBlur = v) } }
                )
                SettingToggle(
                    label = t.get("settings.hud_snap_lines.name", "HUD Snap Lines"),
                    checked = s.hudSnapLines,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(hudSnapLines = v) } }
                )
                SettingToggle(
                    label = t.get("settings.hud_snap_modules.name", "HUD Snap Modules"),
                    checked = s.hudSnapModules,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(hudSnapModules = v) } }
                )
                SettingToggle(
                    label = t.get("settings.ui_click_sounds.name", "UI Click Sounds"),
                    checked = s.uiClickSounds,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(uiClickSounds = v) } }
                )
                SettingToggle(
                    label = t.get("settings.search_descriptions.name", "Search Descriptions"),
                    checked = s.searchDescriptions,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(searchDescriptions = v) } }
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.get("settings.ui_scale.name", "UI Scale"), color = AtlasTextPrimary)
                        Text("${"%.2f".format(s.uiScale)}x", color = AtlasAccent)
                    }
                    Slider(
                        value = s.uiScale,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(uiScale = v) } },
                        valueRange = 0.7f..1.5f
                    )
                }
            }
        }

        // Performance & Services
        Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Performance & Engine", fontWeight = FontWeight.SemiBold, color = AtlasAccent)

                SettingToggle(
                    label = t.get("settings.performance_mode.name", "Performance Mode"),
                    checked = s.performanceMode,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(performanceMode = v) } }
                )
                SettingToggle(
                    label = t.get("settings.disable_vsync.name", "Disable VSync"),
                    checked = s.disableVsync,
                    onCheckedChange = { v ->
                        if (v) showVsyncWarning = true
                        else viewModel.updateSettings { it.copy(disableVsync = false) }
                    }
                )
                SettingToggle(
                    label = t.get("services.ingame_pack_changing.name", "In-Game Resource Pack Changing"),
                    checked = s.ingamePackChanging,
                    onCheckedChange = { v -> viewModel.updateSettings { it.copy(ingamePackChanging = v) } }
                )
                OutlinedButton(
                    onClick = {
                        val ok = AtlasNativeBridge.isLoaded && AtlasNativeBridge.nativeCalibrateGyro()
                        gyroResult = if (ok) "Gyro calibrated." else "Gyro calibration saved for next launch."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(t.get("screen.gyro_calibration.title", "Calibrate Gyro"))
                }
                gyroResult?.let { Text(it, fontSize = 12.sp, color = AtlasEmerald) }
            }
        }
    }

    if (showVsyncWarning) {
        AlertDialog(
            onDismissRequest = { showVsyncWarning = false },
            title = { Text("Disable VSync?") },
            text = {
                Text(
                    t.get(
                        "message.vsync_disable_warning",
                        "Disabling VSync can unlock higher FPS but may increase battery usage and heat."
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSettings { it.copy(disableVsync = true) }
                    showVsyncWarning = false
                }) {
                    Text(t.get("generic.yes", "Yes"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showVsyncWarning = false }) {
                    Text(t.get("generic.cancel", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun SettingToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AtlasTextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
