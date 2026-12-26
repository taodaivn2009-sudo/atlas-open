package com.atlasopen.client.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlasopen.client.ui.AtlasUiState
import com.atlasopen.client.ui.AtlasViewModel
import com.atlasopen.client.ui.theme.*

@Composable
fun ProfilesScreen(
    state: AtlasUiState,
    viewModel: AtlasViewModel
) {
    val t = viewModel.translations
    val clipboard = LocalClipboardManager.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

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
            Text(
                text = t.get("menu.profiles", "Profiles"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AtlasTextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = {
                    clipboard.setText(AnnotatedString(viewModel.exportActiveProfile()))
                    infoMsg = "Exported '${state.currentProfile.name}' JSON to clipboard."
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t.get("menu.export_profile", "Export"))
                }
                FilledTonalButton(onClick = { showImportDialog = true }) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t.get("menu.import_profile", "Import"))
                }
            }
        }

        infoMsg?.let { msg ->
            Card(colors = CardDefaults.cardColors(containerColor = AtlasSurfaceHigh)) {
                Text(msg, modifier = Modifier.padding(12.dp), fontSize = 12.sp, color = AtlasEmerald)
            }
        }

        Button(
            onClick = {
                newName = ""
                errorMsg = null
                showAddDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(t.get("menu.add_profile", "Add profile"))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.bundle.profiles, key = { it.name }) { profile ->
                val isActive = profile.name == state.bundle.activeProfile
                val activeMods = profile.mods.values.count { it.enabled }
                Card(
                    onClick = { viewModel.switchProfile(profile.name) },
                    colors = CardDefaults.cardColors(containerColor = AtlasSurface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isActive) 1.5.dp else 0.dp,
                            color = if (isActive) AtlasAccent else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(profile.name, fontWeight = FontWeight.Bold, color = AtlasTextPrimary)
                                if (isActive) {
                                    Icon(Icons.Default.Check, contentDescription = "Active", tint = AtlasEmerald, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text("$activeMods mods enabled", fontSize = 12.sp, color = AtlasTextSecondary)
                        }
                        if (state.bundle.profiles.size > 1) {
                            IconButton(onClick = { viewModel.deleteProfile(profile.name) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AtlasDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(t.get("menu.add_profile", "Add profile")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it; errorMsg = null },
                        label = { Text("Profile Name") },
                        singleLine = true
                    )
                    errorMsg?.let { Text(it, color = AtlasDanger, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = viewModel.createProfile(newName)
                    if (err == null) showAddDialog = false else errorMsg = err
                }) {
                    Text(t.get("generic.add", "Add"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(t.get("generic.cancel", "Cancel"))
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(t.get("menu.import_profile", "Import profile")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it; errorMsg = null },
                        label = { Text("Paste Profile JSON") },
                        maxLines = 6
                    )
                    errorMsg?.let { Text(it, color = AtlasDanger, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.importProfile(importText).fold(
                        onSuccess = { name ->
                            infoMsg = "Imported profile '$name'."
                            showImportDialog = false
                            importText = ""
                        },
                        onFailure = { err -> errorMsg = err.message ?: "Invalid profile JSON" }
                    )
                }) {
                    Text(t.get("generic.save", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(t.get("generic.cancel", "Cancel"))
                }
            }
        )
    }
}
