package com.atlasopen.client.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.atlasopen.client.data.McpackGenerator
import com.atlasopen.client.data.ModCatalog
import com.atlasopen.client.data.ProfileRepository
import com.atlasopen.client.data.TranslationManager
import com.atlasopen.client.jni.AtlasNativeBridge
import com.atlasopen.client.launcher.MinecraftInstallInfo
import com.atlasopen.client.launcher.MinecraftLauncher
import com.atlasopen.client.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AtlasUiState(
    val bundle: AtlasConfigBundle = AtlasConfigBundle(),
    val mcInfo: MinecraftInstallInfo = MinecraftInstallInfo(installed = false),
    val overlayGranted: Boolean = false,
    val shaderPacks: List<ShaderPackInfo> = emptyList(),
    val skinPacks: List<SkinPackInfo> = emptyList(),
    val engineVersion: String = "1.0.0-open",
    val nativeLoaded: Boolean = false,
    val statusBanner: String? = null
) {
    val currentProfile: AtlasProfile
        get() = bundle.profiles.firstOrNull { it.name == bundle.activeProfile }
            ?: bundle.profiles.first()

    val enabledModCount: Int
        get() = currentProfile.mods.values.count { it.enabled }
}

class AtlasViewModel(application: Application) : AndroidViewModel(application) {
    val repository = ProfileRepository(application)
    val translations = TranslationManager(application)

    private val _uiState = MutableStateFlow(AtlasUiState())
    val uiState: StateFlow<AtlasUiState> = _uiState.asStateFlow()

    init {
        val loaded = repository.load()
        translations.loadLanguage(loaded.settings.language)
        val mcInfo = MinecraftLauncher.detectMinecraft(application)
        AtlasNativeBridge.safeInit(repository.configFile.absolutePath, loaded.settings.safeMode)

        _uiState.value = AtlasUiState(
            bundle = loaded,
            mcInfo = mcInfo,
            overlayGranted = MinecraftLauncher.hasOverlayPermission(application),
            shaderPacks = MinecraftLauncher.scanShaderPacks(application),
            skinPacks = MinecraftLauncher.scanSkinPacks(application, loaded.settings.loadCustomSkinGeometry),
            engineVersion = AtlasNativeBridge.safeVersion(),
            nativeLoaded = AtlasNativeBridge.isLoaded
        )
    }

    fun getModState(modId: String): ModRuntimeState {
        val profile = _uiState.value.currentProfile
        return profile.mods[modId] ?: ModCatalog.byId[modId]?.let { repository.defaultStateFor(it) }
            ?: ModRuntimeState()
    }

    fun toggleMod(modId: String, enabled: Boolean) {
        updateModState(modId) { it.copy(enabled = enabled) }
    }

    fun updateModState(modId: String, transform: (ModRuntimeState) -> ModRuntimeState) {
        updateBundle { bundle ->
            val updatedProfiles = bundle.profiles.map { profile ->
                if (profile.name != bundle.activeProfile) profile
                else {
                    val current = profile.mods[modId]
                        ?: ModCatalog.byId[modId]?.let { repository.defaultStateFor(it) }
                        ?: ModRuntimeState()
                    profile.copy(mods = profile.mods + (modId to transform(current)))
                }
            }
            bundle.copy(profiles = updatedProfiles)
        }
    }

    fun resetMod(modId: String) {
        val def = ModCatalog.byId[modId] ?: return
        updateModState(modId) { repository.defaultStateFor(def) }
    }

    fun updateHudLayout(modId: String, transform: (HudLayoutState) -> HudLayoutState) {
        updateModState(modId) { state -> state.copy(hud = transform(state.hud)) }
    }

    fun updateSettings(transform: (ClientSettings) -> ClientSettings) {
        updateBundle { bundle ->
            val newSettings = transform(bundle.settings)
            if (newSettings.language != bundle.settings.language) {
                translations.loadLanguage(newSettings.language)
            }
            bundle.copy(settings = newSettings)
        }
    }

    fun switchProfile(name: String) {
        updateBundle { it.copy(activeProfile = name) }
    }

    fun createProfile(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.length !in 2..29 || !trimmed.all { it.isLetterOrDigit() || it == ' ' }) {
            return translations.get("menu.profile_name_invalid", "Enter 2 to 29 letters, numbers or spaces.")
        }
        if (_uiState.value.bundle.profiles.any { it.name.equals(trimmed, ignoreCase = true) }) {
            return translations.get("menu.profile_exists", "A profile with this name already exists.")
        }
        val baseMods = _uiState.value.currentProfile.mods
        updateBundle { bundle ->
            bundle.copy(
                activeProfile = trimmed,
                profiles = bundle.profiles + AtlasProfile(name = trimmed, mods = baseMods)
            )
        }
        return null
    }

    fun deleteProfile(name: String) {
        updateBundle { bundle ->
            if (bundle.profiles.size <= 1) return@updateBundle bundle
            val remaining = bundle.profiles.filterNot { it.name == name }
            val nextActive = if (bundle.activeProfile == name) remaining.first().name else bundle.activeProfile
            bundle.copy(activeProfile = nextActive, profiles = remaining)
        }
    }

    fun exportActiveProfile(): String = repository.exportProfileJson(_uiState.value.currentProfile)

    fun importProfile(rawJson: String): Result<String> {
        val parsed = repository.importProfileJson(rawJson)
        return parsed.map { imported ->
            var finalName = imported.name.ifBlank { "Imported" }.take(29)
            if (_uiState.value.bundle.profiles.any { it.name.equals(finalName, ignoreCase = true) }) {
                finalName = "${finalName.take(24)} Copy"
            }
            updateBundle { bundle ->
                bundle.copy(
                    activeProfile = finalName,
                    profiles = bundle.profiles + imported.copy(name = finalName)
                )
            }
            finalName
        }
    }

    fun requestOverlayPermission() {
        MinecraftLauncher.requestOverlayPermission(getApplication())
    }

    fun applyVisualMcpack() {
        val ctx = getApplication<Application>()
        val result = McpackGenerator.generateAndImport(ctx, _uiState.value.currentProfile)
        _uiState.update { ui ->
            ui.copy(
                statusBanner = result.fold(
                    onSuccess = { "Đã xuất gói AtlasOpen_FullPack.mcaddon sang Minecraft! Bật cả Resource Pack & Behavior Pack trong thế giới của bạn." },
                    onFailure = { err -> err.message ?: "Không thể xuất gói .mcpack." }
                )
            )
        }
    }

    fun launchMinecraft() {
        val ctx = getApplication<Application>()
        refreshEnvironment()
        val state = _uiState.value
        repository.save(state.bundle)
        val result = MinecraftLauncher.launchWithAtlas(
            context = ctx,
            configPath = repository.configFile.absolutePath,
            safeMode = state.bundle.settings.safeMode,
            mcInfo = state.mcInfo
        )
        _uiState.update { ui ->
            ui.copy(
                statusBanner = result.fold(
                    onSuccess = {
                        if (ui.overlayGranted) "Đang mở Minecraft Bedrock + Atlas HUD Overlay..."
                        else "Đang mở Minecraft Bedrock (bật quyền Overlay để hiện HUD trong game)."
                    },
                    onFailure = { err -> err.message ?: "Không thể mở Minecraft." }
                )
            )
        }
    }

    fun refreshEnvironment() {
        val ctx = getApplication<Application>()
        _uiState.update { state ->
            state.copy(
                mcInfo = MinecraftLauncher.detectMinecraft(ctx),
                overlayGranted = MinecraftLauncher.hasOverlayPermission(ctx),
                shaderPacks = MinecraftLauncher.scanShaderPacks(ctx),
                skinPacks = MinecraftLauncher.scanSkinPacks(ctx, state.bundle.settings.loadCustomSkinGeometry)
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun updateBundle(transform: (AtlasConfigBundle) -> AtlasConfigBundle) {
        _uiState.update { state ->
            val updated = transform(state.bundle)
            repository.save(updated)
            AtlasNativeBridge.safeReload(repository.configFile.absolutePath)
            state.copy(bundle = updated)
        }
    }
}
