package com.atlasopen.client.model

import kotlinx.serialization.Serializable

enum class ModCategory(val labelKey: String, val fallbackLabel: String) {
    ALL("all", "All"),
    HUD("hud", "HUD"),
    PVP("pvp", "PvP"),
    VISUAL("visual", "Visual"),
    MOVEMENT("movement", "Movement"),
    CONTROLS("controls", "Controls"),
    WORLD("world", "World"),
    UTILITY("utility", "Utility")
}

sealed class ModSettingDef {
    abstract val key: String
    abstract val labelKey: String?
    abstract val fallbackLabel: String

    data class Toggle(
        override val key: String,
        val defaultValue: Boolean,
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()

    data class FloatSlider(
        override val key: String,
        val defaultValue: Float,
        val min: Float,
        val max: Float,
        val step: Float = 0.05f,
        val suffix: String = "",
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()

    data class IntSlider(
        override val key: String,
        val defaultValue: Int,
        val min: Int,
        val max: Int,
        val suffix: String = "",
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()

    data class Color(
        override val key: String,
        val defaultArgb: Long,
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()

    data class Choice(
        override val key: String,
        val options: List<String>,
        val defaultValue: String,
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()

    data class Text(
        override val key: String,
        val defaultValue: String,
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()

    data class Keybind(
        override val key: String,
        val defaultKeyCode: Int = 0,
        override val labelKey: String? = null,
        override val fallbackLabel: String = key
    ) : ModSettingDef()
}

data class ModDefinition(
    val id: String,
    val category: ModCategory,
    val hasHud: Boolean = false,
    val defaultEnabled: Boolean = false,
    val defaultHudX: Float = 0.04f,
    val defaultHudY: Float = 0.06f,
    val hudPreviewText: String = "",
    val settings: List<ModSettingDef> = emptyList()
)

@Serializable
data class HudLayoutState(
    val x: Float = 0.04f,
    val y: Float = 0.06f,
    val scale: Float = 1.0f,
    val opacity: Float = 0.85f,
    val textSize: Float = 1.0f,
    val rounding: Float = 6.0f,
    val border: Boolean = false,
    val minecraftFont: Boolean = true,
    val paddingX: Float = 6.0f,
    val paddingY: Float = 4.0f,
    val bgColorArgb: Long = 0xAA0D1117L,
    val textColorArgb: Long = 0xFFFFFFFFL
)

@Serializable
data class ModRuntimeState(
    val enabled: Boolean = false,
    val hud: HudLayoutState = HudLayoutState(),
    val boolSettings: Map<String, Boolean> = emptyMap(),
    val floatSettings: Map<String, Float> = emptyMap(),
    val intSettings: Map<String, Int> = emptyMap(),
    val colorSettings: Map<String, Long> = emptyMap(),
    val stringSettings: Map<String, String> = emptyMap()
)

@Serializable
data class ClientSettings(
    val menuKey: Int = 46, // RSHIFT / configurable
    val secondaryMenuKey: Int = 0,
    val modListKey: Int = 0,
    val showModulesEverywhere: Boolean = false,
    val searchDescriptions: Boolean = true,
    val hudSnapLines: Boolean = true,
    val hudSnapModules: Boolean = true,
    val menuButton: Boolean = true,
    val menuButtonOpacity: Float = 0.75f,
    val disableVsync: Boolean = false,
    val performanceMode: Boolean = false,
    val disableWatermark: Boolean = true,
    val menuBlur: Boolean = true,
    val menuBlurIntensity: Float = 0.5f,
    val menuLayout: String = "grid", // grid | list
    val uiScale: Float = 1.0f,
    val uiClickSounds: Boolean = true,
    val language: String = "vi",
    val safeMode: Boolean = false,
    // Services (all unlocked, no premium)
    val loadShaderPacks: Boolean = true,
    val loadCustomSkinGeometry: Boolean = true,
    val ingamePackChanging: Boolean = true
)

@Serializable
data class AtlasProfile(
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val mods: Map<String, ModRuntimeState> = emptyMap()
)

@Serializable
data class AtlasConfigBundle(
    val version: Int = 1,
    val activeProfile: String = "Default",
    val settings: ClientSettings = ClientSettings(),
    val profiles: List<AtlasProfile> = listOf(AtlasProfile(name = "Default"))
)

data class ShaderPackInfo(
    val name: String,
    val version: String,
    val materialCount: Int,
    val status: String // working | broken | unknown
)

data class SkinPackInfo(
    val name: String,
    val version: String,
    val skinCount: Int,
    val customGeometryCount: Int,
    val geometryEnabled: Boolean
)
