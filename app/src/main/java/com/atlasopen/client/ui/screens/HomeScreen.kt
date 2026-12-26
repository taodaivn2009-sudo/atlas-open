package com.atlasopen.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.atlasopen.client.data.ModCatalog
import com.atlasopen.client.ui.AtlasUiState
import com.atlasopen.client.ui.AtlasViewModel
import com.atlasopen.client.ui.theme.*

@Composable
fun HomeScreen(
    state: AtlasUiState,
    viewModel: AtlasViewModel,
    onNavigate: (String) -> Unit
) {
    val t = viewModel.translations
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-refresh Minecraft & Overlay permission status when returning to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshEnvironment()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Launch Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0F2537), Color(0xFF1A1F38))
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ATLAS OPEN",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AtlasAccent,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "100% Free · No Premium · No Ads",
                            fontSize = 12.sp,
                            color = AtlasEmerald,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Surface(
                        color = AtlasSurfaceHigh,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "v${state.engineVersion}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 11.sp,
                            color = AtlasTextSecondary
                        )
                    }
                }

                // Minecraft status
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (state.mcInfo.installed) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (state.mcInfo.installed) AtlasEmerald else AtlasDanger,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (state.mcInfo.installed) {
                            "Minecraft Bedrock ${state.mcInfo.versionName} (${if (state.mcInfo.supportsArm64) "ARM64" else "OK"})"
                        } else {
                            "Minecraft Bedrock (com.mojang.minecraftpe) not detected"
                        },
                        fontSize = 13.sp,
                        color = AtlasTextPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.launchMinecraft() },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AtlasAccent)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "PLAY MINECRAFT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { viewModel.refreshEnvironment() },
                        modifier = Modifier.size(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            }
        }

        // In-Game Floating Overlay Permission Card
        if (!state.overlayGranted) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A233A)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, tint = AtlasAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bật HUD & Menu nổi trong game", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AtlasTextPrimary)
                        Text("Cấp quyền hiển thị trên ứng dụng khác để hiện FPS, Clock và nút Atlas khi vào Minecraft.", fontSize = 11.sp, color = AtlasTextSecondary)
                    }
                    Button(
                        onClick = { viewModel.requestOverlayPermission() },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Cấp quyền", fontSize = 12.sp)
                    }
                }
            }
        }

        // Status Banner if present
        state.statusBanner?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = AtlasSurfaceHigh),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, fontSize = 13.sp, color = AtlasTextPrimary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearBanner() }) {
                        Text(t.get("generic.ok", "OK"))
                    }
                }
            }
        }

        // Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = t.get("menu.profiles", "Profiles"),
                value = state.currentProfile.name,
                subtitle = "${state.bundle.profiles.size} saved",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("profiles") }
            )
            StatCard(
                title = "Mods Active",
                value = "${state.enabledModCount} / ${ModCatalog.allMods.size}",
                subtitle = "All unlocked",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("mods") }
            )
        }

        // Apply Visual Mods (.mcpack) directly to Minecraft 1.26.71.1
        Card(
            colors = CardDefaults.cardColors(containerColor = AtlasSurface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AtlasAccent)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gói Full Mod Pack (.mcaddon)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AtlasTextPrimary)
                    Text("Xuất RP + Script Engine (Fullbright, XYZ, Speed, Combo, Reach, TNT Timer, Item Counter, Death Waypoint) vào MC 1.26.71.1.", fontSize = 11.sp, color = AtlasTextSecondary)
                }
                FilledTonalButton(
                    onClick = { viewModel.applyVisualMcpack() },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Cài Pack", fontSize = 12.sp)
                }
            }
        }

        // Safe Mode Toggle
        Card(
            colors = CardDefaults.cardColors(containerColor = AtlasSurface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Safe Mode", fontWeight = FontWeight.SemiBold, color = AtlasTextPrimary)
                    Text(
                        t.get("message.safe_mode", "Disable native memory hooks if Minecraft updated recently."),
                        fontSize = 12.sp,
                        color = AtlasTextSecondary
                    )
                }
                Switch(
                    checked = state.bundle.settings.safeMode,
                    onCheckedChange = { checked ->
                        viewModel.updateSettings { it.copy(safeMode = checked) }
                    }
                )
            }
        }

        // Quick Actions Grid
        Text(
            text = "Quick Access",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = AtlasTextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Default.DashboardCustomize,
                label = t.get("menu.hud", "HUD Editor"),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("hud") }
            )
            QuickTile(
                icon = Icons.Default.AutoAwesome,
                label = t.get("menu.shaders", "Shaders"),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("packs") }
            )
            QuickTile(
                icon = Icons.Default.Face,
                label = t.get("menu.skins", "Skins 4D"),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("packs") }
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AtlasSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 12.sp, color = AtlasTextSecondary)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AtlasTextPrimary)
            Text(subtitle, fontSize = 11.sp, color = AtlasAccent)
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AtlasSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = AtlasAccent)
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AtlasTextPrimary, maxLines = 1)
        }
    }
}
