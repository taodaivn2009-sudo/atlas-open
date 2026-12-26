package com.atlasopen.client.ui.screens

import androidx.compose.foundation.layout.*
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
import com.atlasopen.client.ui.AtlasUiState
import com.atlasopen.client.ui.AtlasViewModel
import com.atlasopen.client.ui.theme.*

@Composable
fun ShadersAndSkinsScreen(
    state: AtlasUiState,
    viewModel: AtlasViewModel
) {
    val t = viewModel.translations
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabRow(selectedTabIndex = selectedTab, containerColor = AtlasSurface) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(t.get("menu.shaders", "Shaders")) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(t.get("menu.skins", "Skins & Geometry")) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedTab == 0) {
                Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = t.get("menu.shaders_screen.load_from_packs", "Load material.bin shaders from resource packs"),
                            color = AtlasTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.bundle.settings.loadShaderPacks,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(loadShaderPacks = v) } }
                        )
                    }
                }

                if (state.shaderPacks.isEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                t.get("menu.shaders_screen.empty", "No active global resource pack has material.bin shaders."),
                                color = AtlasTextPrimary
                            )
                            Text(
                                t.get("menu.shaders_screen.footer", "Turn shader packs on or off in Settings > Global Resources."),
                                fontSize = 12.sp,
                                color = AtlasTextSecondary
                            )
                        }
                    }
                } else {
                    state.shaderPacks.forEach { pack ->
                        Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(pack.name, fontWeight = FontWeight.Bold, color = AtlasTextPrimary)
                                    Text("v${pack.version} · ${pack.materialCount} materials", fontSize = 12.sp, color = AtlasTextSecondary)
                                }
                                Text(
                                    text = pack.status.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pack.status == "working") AtlasEmerald else AtlasDanger
                                )
                            }
                        }
                    }
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = t.get("menu.skins_screen.load_custom_geometry", "Load custom geometry from skin packs"),
                            color = AtlasTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.bundle.settings.loadCustomSkinGeometry,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(loadCustomSkinGeometry = v) } }
                        )
                    }
                }

                if (state.skinPacks.isEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                t.get("menu.skins_screen.empty", "No skin packs loaded yet."),
                                color = AtlasTextPrimary
                            )
                            Text(
                                t.get("menu.skins_screen.footer", "Choose a skin in the Dressing Room."),
                                fontSize = 12.sp,
                                color = AtlasTextSecondary
                            )
                        }
                    }
                } else {
                    state.skinPacks.forEach { pack ->
                        Card(colors = CardDefaults.cardColors(containerColor = AtlasSurface), shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(pack.name, fontWeight = FontWeight.Bold, color = AtlasTextPrimary)
                                    Text(
                                        "v${pack.version} · ${pack.skinCount} skins · ${pack.customGeometryCount} 4D",
                                        fontSize = 12.sp,
                                        color = AtlasTextSecondary
                                    )
                                }
                                Text(
                                    text = if (pack.geometryEnabled) "4D" else "4D OFF",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pack.geometryEnabled) AtlasAccent else AtlasTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
