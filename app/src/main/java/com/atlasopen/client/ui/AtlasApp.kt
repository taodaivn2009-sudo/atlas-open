package com.atlasopen.client.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.atlasopen.client.ui.screens.*
import com.atlasopen.client.ui.theme.AtlasBg
import com.atlasopen.client.ui.theme.AtlasSurface

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AtlasApp(viewModel: AtlasViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var currentRoute by remember { mutableStateOf("home") }

    val navItems = listOf(
        NavItem("home", "Play", Icons.Default.Home),
        NavItem("mods", "Mods", Icons.Default.Extension),
        NavItem("hud", "HUD", Icons.Default.DashboardCustomize),
        NavItem("profiles", "Profiles", Icons.Default.Layers),
        NavItem("packs", "Packs", Icons.Default.AutoAwesome),
        NavItem("settings", "Settings", Icons.Default.Settings)
    )

    Scaffold(
        containerColor = AtlasBg,
        bottomBar = {
            NavigationBar(containerColor = AtlasSurface) {
                navItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = { currentRoute = item.route },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Surface(
            modifier = Modifier.padding(padding),
            color = AtlasBg
        ) {
            when (currentRoute) {
                "home" -> HomeScreen(state, viewModel, onNavigate = { currentRoute = it })
                "mods" -> ModsScreen(state, viewModel)
                "hud" -> HudEditorScreen(state, viewModel)
                "profiles" -> ProfilesScreen(state, viewModel)
                "packs" -> ShadersAndSkinsScreen(state, viewModel)
                "settings" -> SettingsScreen(state, viewModel)
            }
        }
    }
}
