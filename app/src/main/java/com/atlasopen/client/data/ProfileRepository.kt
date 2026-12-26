package com.atlasopen.client.data

import android.content.Context
import com.atlasopen.client.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ProfileRepository(context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val configFile: File = File(context.filesDir, "atlas_config.json")

    fun load(): AtlasConfigBundle {
        if (!configFile.exists()) {
            val initial = createDefaultBundle()
            save(initial)
            return initial
        }
        return try {
            val loaded = json.decodeFromString<AtlasConfigBundle>(configFile.readText())
            if (loaded.profiles.isEmpty()) createDefaultBundle() else loaded
        } catch (_: Exception) {
            val initial = createDefaultBundle()
            save(initial)
            initial
        }
    }

    fun save(bundle: AtlasConfigBundle) {
        configFile.parentFile?.mkdirs()
        configFile.writeText(json.encodeToString(bundle))
    }

    fun exportProfileJson(profile: AtlasProfile): String = json.encodeToString(profile)

    fun importProfileJson(rawJson: String): Result<AtlasProfile> = runCatching {
        json.decodeFromString<AtlasProfile>(rawJson)
    }

    fun defaultStateFor(def: ModDefinition): ModRuntimeState {
        val bools = mutableMapOf<String, Boolean>()
        val floats = mutableMapOf<String, Float>()
        val ints = mutableMapOf<String, Int>()
        val colors = mutableMapOf<String, Long>()
        val strings = mutableMapOf<String, String>()

        for (setting in def.settings) {
            when (setting) {
                is ModSettingDef.Toggle -> bools[setting.key] = setting.defaultValue
                is ModSettingDef.FloatSlider -> floats[setting.key] = setting.defaultValue
                is ModSettingDef.IntSlider -> ints[setting.key] = setting.defaultValue
                is ModSettingDef.Color -> colors[setting.key] = setting.defaultArgb
                is ModSettingDef.Choice -> strings[setting.key] = setting.defaultValue
                is ModSettingDef.Text -> strings[setting.key] = setting.defaultValue
                is ModSettingDef.Keybind -> ints[setting.key] = setting.defaultKeyCode
            }
        }

        return ModRuntimeState(
            enabled = def.defaultEnabled,
            hud = HudLayoutState(x = def.defaultHudX, y = def.defaultHudY),
            boolSettings = bools,
            floatSettings = floats,
            intSettings = ints,
            colorSettings = colors,
            stringSettings = strings
        )
    }

    private fun createDefaultBundle(): AtlasConfigBundle {
        val defaultMods = ModCatalog.allMods.associate { it.id to defaultStateFor(it) }
        return AtlasConfigBundle(
            activeProfile = "Default",
            settings = ClientSettings(),
            profiles = listOf(AtlasProfile(name = "Default", mods = defaultMods))
        )
    }
}
