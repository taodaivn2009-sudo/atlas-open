package com.atlasopen.client.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlasopen.client.data.ModCatalog
import com.atlasopen.client.ui.AtlasUiState
import com.atlasopen.client.ui.AtlasViewModel
import com.atlasopen.client.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HudEditorScreen(
    state: AtlasUiState,
    viewModel: AtlasViewModel
) {
    val t = viewModel.translations
    val hudMods = remember(state.currentProfile.mods) {
        ModCatalog.allMods.filter { it.hasHud && viewModel.getModState(it.id).enabled }
    }
    var selectedModId by remember { mutableStateOf(hudMods.firstOrNull()?.id) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val snapEnabled = state.bundle.settings.hudSnapLines

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = t.get("menu.hud", "HUD Editor"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AtlasTextPrimary
                )
                Text(
                    text = "Drag enabled HUD widgets to position them",
                    fontSize = 12.sp,
                    color = AtlasTextSecondary
                )
            }
            FilterChip(
                selected = snapEnabled,
                onClick = { viewModel.updateSettings { it.copy(hudSnapLines = !snapEnabled) } },
                label = { Text("Snap") }
            )
        }

        // 16:9 Live Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1726))
                .border(1.dp, AtlasSurfaceHigh, RoundedCornerShape(16.dp))
                .onSizeChanged { canvasSize = it }
        ) {
            // Subtle grid & snap center lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (snapEnabled) {
                    drawLine(
                        color = AtlasAccent.copy(alpha = 0.25f),
                        start = Offset(w / 2f, 0f),
                        end = Offset(w / 2f, h),
                        strokeWidth = 1.5f
                    )
                    drawLine(
                        color = AtlasAccent.copy(alpha = 0.25f),
                        start = Offset(0f, h / 2f),
                        end = Offset(w, h / 2f),
                        strokeWidth = 1.5f
                    )
                }
            }

            if (hudMods.isEmpty()) {
                Text(
                    text = "Enable any HUD mod (FPS, CPS, Coordinates, Keystrokes...) to edit it here.",
                    color = AtlasTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }

            hudMods.forEach { mod ->
                val runtime = viewModel.getModState(mod.id)
                val isSelected = selectedModId == mod.id
                val offsetX = (runtime.hud.x * canvasSize.width).roundToInt()
                val offsetY = (runtime.hud.y * canvasSize.height).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .clip(RoundedCornerShape(runtime.hud.rounding.dp))
                        .background(Color(runtime.hud.bgColorArgb).copy(alpha = runtime.hud.opacity))
                        .border(
                            width = if (isSelected) 2.dp else if (runtime.hud.border) 1.dp else 0.dp,
                            color = if (isSelected) AtlasAccent else Color.White.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(runtime.hud.rounding.dp)
                        )
                        .pointerInput(mod.id, canvasSize, snapEnabled) {
                            detectDragGestures(
                                onDragStart = { selectedModId = mod.id },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    var nx = (runtime.hud.x + dragAmount.x / w).coerceIn(0f, 0.85f)
                                    var ny = (runtime.hud.y + dragAmount.y / h).coerceIn(0f, 0.88f)
                                    if (snapEnabled) {
                                        if (abs(nx - 0.5f) < 0.02f) nx = 0.5f
                                        if (abs(ny - 0.5f) < 0.02f) ny = 0.5f
                                    }
                                    viewModel.updateHudLayout(mod.id) { it.copy(x = nx, y = ny) }
                                }
                            )
                        }
                        .padding(
                            horizontal = (runtime.hud.paddingX * runtime.hud.scale).dp,
                            vertical = (runtime.hud.paddingY * runtime.hud.scale).dp
                        )
                ) {
                    Text(
                        text = mod.hudPreviewText.ifBlank { t.modName(mod.id) },
                        color = Color(runtime.hud.textColorArgb),
                        fontSize = (12f * runtime.hud.scale).sp,
                        fontFamily = if (runtime.hud.minecraftFont) FontFamily.Monospace else FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Selected HUD Widget Controls
        selectedModId?.let { id ->
            val runtime = viewModel.getModState(id)
            Card(
                colors = CardDefaults.cardColors(containerColor = AtlasSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.modName(id), fontWeight = FontWeight.Bold, color = AtlasAccent)
                        TextButton(onClick = { viewModel.resetMod(id) }) {
                            Text(t.get("generic.reset", "Reset"))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Scale", fontSize = 12.sp, color = AtlasTextSecondary, modifier = Modifier.width(60.dp))
                        Slider(
                            value = runtime.hud.scale,
                            onValueChange = { v -> viewModel.updateHudLayout(id) { it.copy(scale = v) } },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Opacity", fontSize = 12.sp, color = AtlasTextSecondary, modifier = Modifier.width(60.dp))
                        Slider(
                            value = runtime.hud.opacity,
                            onValueChange = { v -> viewModel.updateHudLayout(id) { it.copy(opacity = v) } },
                            valueRange = 0.1f..1.0f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
