package com.atlasopen.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlasopen.client.data.ModCatalog
import com.atlasopen.client.model.*
import com.atlasopen.client.ui.AtlasUiState
import com.atlasopen.client.ui.AtlasViewModel
import com.atlasopen.client.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModsScreen(
    state: AtlasUiState,
    viewModel: AtlasViewModel
) {
    val t = viewModel.translations
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ModCategory.ALL) }
    var editingMod by remember { mutableStateOf<ModDefinition?>(null) }
    val isGrid = state.bundle.settings.menuLayout == "grid"

    val filteredMods = remember(searchQuery, selectedCategory, state.bundle.settings.language) {
        ModCatalog.allMods.filter { mod ->
            val catOk = selectedCategory == ModCategory.ALL || mod.category == selectedCategory
            if (!catOk) return@filter false
            if (searchQuery.isBlank()) return@filter true
            val q = searchQuery.trim().lowercase()
            val nameMatch = t.modName(mod.id).lowercase().contains(q) || mod.id.contains(q)
            val descMatch = state.bundle.settings.searchDescriptions && t.modDesc(mod.id).lowercase().contains(q)
            nameMatch || descMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search & layout toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(t.get("menu.search_modules", "Search modules")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = {
                    viewModel.updateSettings {
                        it.copy(menuLayout = if (isGrid) "list" else "grid")
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (isGrid) Icons.Default.ViewList else Icons.Default.ViewModule,
                    contentDescription = "Toggle layout"
                )
            }
        }

        // Category chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ModCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.fallbackLabel) }
                )
            }
        }

        // Mods list / grid
        if (isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredMods, key = { it.id }) { mod ->
                    val runtime = viewModel.getModState(mod.id)
                    ModCard(
                        name = t.modName(mod.id),
                        desc = t.modDesc(mod.id),
                        enabled = runtime.enabled,
                        hasSettings = mod.settings.isNotEmpty() || mod.hasHud,
                        onToggle = { viewModel.toggleMod(mod.id, it) },
                        onOpenSettings = { editingMod = mod }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredMods, key = { it.id }) { mod ->
                    val runtime = viewModel.getModState(mod.id)
                    ModCard(
                        name = t.modName(mod.id),
                        desc = t.modDesc(mod.id),
                        enabled = runtime.enabled,
                        hasSettings = mod.settings.isNotEmpty() || mod.hasHud,
                        onToggle = { viewModel.toggleMod(mod.id, it) },
                        onOpenSettings = { editingMod = mod }
                    )
                }
            }
        }
    }

    editingMod?.let { mod ->
        ModalBottomSheet(
            onDismissRequest = { editingMod = null },
            containerColor = AtlasSurface
        ) {
            ModSettingsSheet(
                mod = mod,
                runtime = viewModel.getModState(mod.id),
                viewModel = viewModel,
                onDismiss = { editingMod = null }
            )
        }
    }
}

@Composable
private fun ModCard(
    name: String,
    desc: String,
    enabled: Boolean,
    hasSettings: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    val borderColor = if (enabled) AtlasAccent.copy(alpha = 0.65f) else Color.Transparent
    Card(
        onClick = onOpenSettings,
        colors = CardDefaults.cardColors(containerColor = AtlasSurface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = AtlasTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasSettings) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Settings",
                        tint = AtlasTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    fontSize = 11.sp,
                    color = AtlasTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (enabled) "ON" else "OFF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) AtlasEmerald else AtlasTextSecondary
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

@Composable
private fun ModSettingsSheet(
    mod: ModDefinition,
    runtime: ModRuntimeState,
    viewModel: AtlasViewModel,
    onDismiss: () -> Unit
) {
    val t = viewModel.translations
    val presetColors = listOf(
        0xFFFFFFFFL, 0xFF38BDF8L, 0xFF818CF8L, 0xFF34D399L,
        0xFFFACC15L, 0xFFF87171L, 0xFFA855F7L, 0xAA0D1117L
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(t.modName(mod.id), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AtlasTextPrimary)
                val desc = t.modDesc(mod.id)
                if (desc.isNotBlank()) {
                    Text(desc, fontSize = 12.sp, color = AtlasTextSecondary)
                }
            }
            Switch(
                checked = runtime.enabled,
                onCheckedChange = { viewModel.toggleMod(mod.id, it) }
            )
        }

        HorizontalDivider(color = AtlasSurfaceHigh)

        // Mod-specific settings
        mod.settings.forEach { setting ->
            val label = t.modSettingName(mod.id, setting.key, setting.fallbackLabel)
            when (setting) {
                is ModSettingDef.Toggle -> {
                    val value = runtime.boolSettings[setting.key] ?: setting.defaultValue
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = AtlasTextPrimary)
                        Switch(
                            checked = value,
                            onCheckedChange = { v ->
                                viewModel.updateModState(mod.id) {
                                    it.copy(boolSettings = it.boolSettings + (setting.key to v))
                                }
                            }
                        )
                    }
                }
                is ModSettingDef.FloatSlider -> {
                    val value = runtime.floatSettings[setting.key] ?: setting.defaultValue
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, color = AtlasTextPrimary)
                            Text("${"%.2f".format(value)}${setting.suffix}", color = AtlasAccent)
                        }
                        Slider(
                            value = value.coerceIn(setting.min, setting.max),
                            onValueChange = { v ->
                                viewModel.updateModState(mod.id) {
                                    it.copy(floatSettings = it.floatSettings + (setting.key to v))
                                }
                            },
                            valueRange = setting.min..setting.max
                        )
                    }
                }
                is ModSettingDef.IntSlider -> {
                    val value = runtime.intSettings[setting.key] ?: setting.defaultValue
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, color = AtlasTextPrimary)
                            Text("$value${setting.suffix}", color = AtlasAccent)
                        }
                        Slider(
                            value = value.toFloat().coerceIn(setting.min.toFloat(), setting.max.toFloat()),
                            onValueChange = { v ->
                                viewModel.updateModState(mod.id) {
                                    it.copy(intSettings = it.intSettings + (setting.key to v.toInt()))
                                }
                            },
                            valueRange = setting.min.toFloat()..setting.max.toFloat()
                        )
                    }
                }
                is ModSettingDef.Color -> {
                    val selected = runtime.colorSettings[setting.key] ?: setting.defaultArgb
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(label, color = AtlasTextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            presetColors.forEach { argb ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (selected == argb) 2.5.dp else 1.dp,
                                            color = if (selected == argb) AtlasAccent else Color.Gray,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            viewModel.updateModState(mod.id) {
                                                it.copy(colorSettings = it.colorSettings + (setting.key to argb))
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
                is ModSettingDef.Choice -> {
                    val selected = runtime.stringSettings[setting.key] ?: setting.defaultValue
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(label, color = AtlasTextPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(setting.options) { opt ->
                                FilterChip(
                                    selected = selected == opt,
                                    onClick = {
                                        viewModel.updateModState(mod.id) {
                                            it.copy(stringSettings = it.stringSettings + (setting.key to opt))
                                        }
                                    },
                                    label = { Text(opt) }
                                )
                            }
                        }
                    }
                }
                is ModSettingDef.Text -> {
                    val value = runtime.stringSettings[setting.key] ?: setting.defaultValue
                    OutlinedTextField(
                        value = value,
                        onValueChange = { v ->
                            viewModel.updateModState(mod.id) {
                                it.copy(stringSettings = it.stringSettings + (setting.key to v))
                            }
                        },
                        label = { Text(label) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is ModSettingDef.Keybind -> {
                    val code = runtime.intSettings[setting.key] ?: setting.defaultKeyCode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = AtlasTextPrimary)
                        AssistChip(
                            onClick = {
                                val nextCode = if (code == 0) 31 else 0
                                viewModel.updateModState(mod.id) {
                                    it.copy(intSettings = it.intSettings + (setting.key to nextCode))
                                }
                            },
                            label = { Text(if (code == 0) t.get("generic.none", "None") else "Key #$code") }
                        )
                    }
                }
            }
        }

        // Shared HUD appearance settings (all unlocked, no premium)
        if (mod.hasHud) {
            HorizontalDivider(color = AtlasSurfaceHigh)
            Text("HUD Appearance", fontWeight = FontWeight.SemiBold, color = AtlasAccent)

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t.get("shared_settings.scale.name", "Scale"), color = AtlasTextPrimary)
                    Text("${"%.2f".format(runtime.hud.scale)}x", color = AtlasAccent)
                }
                Slider(
                    value = runtime.hud.scale,
                    onValueChange = { v -> viewModel.updateHudLayout(mod.id) { it.copy(scale = v) } },
                    valueRange = 0.5f..2.0f
                )
            }
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t.get("shared_settings.opacity.name", "Opacity"), color = AtlasTextPrimary)
                    Text("${(runtime.hud.opacity * 100).toInt()}%", color = AtlasAccent)
                }
                Slider(
                    value = runtime.hud.opacity,
                    onValueChange = { v -> viewModel.updateHudLayout(mod.id) { it.copy(opacity = v) } },
                    valueRange = 0.1f..1.0f
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t.get("shared_settings.minecraft_font.name", "Minecraft Font"), color = AtlasTextPrimary)
                Switch(
                    checked = runtime.hud.minecraftFont,
                    onCheckedChange = { v -> viewModel.updateHudLayout(mod.id) { it.copy(minecraftFont = v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t.get("shared_settings.border.name", "Border"), color = AtlasTextPrimary)
                Switch(
                    checked = runtime.hud.border,
                    onCheckedChange = { v -> viewModel.updateHudLayout(mod.id) { it.copy(border = v) } }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.resetMod(mod.id) },
                modifier = Modifier.weight(1f)
            ) {
                Text(t.get("generic.reset", "Reset"))
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text(t.get("generic.done", "Done"))
            }
        }
    }
}
