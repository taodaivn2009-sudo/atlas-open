package com.atlasopen.client.data

import android.content.Context
import org.json.JSONObject

class TranslationManager(private val context: Context) {
    private var primaryJson: JSONObject = JSONObject()
    private var fallbackJson: JSONObject = JSONObject()
    var currentLanguage: String = "vi"
        private set

    val supportedLanguages = listOf(
        "vi" to "Tiếng Việt",
        "en" to "English",
        "es" to "Español",
        "id" to "Bahasa Indonesia",
        "pt" to "Português",
        "ru" to "Русский"
    )

    init {
        fallbackJson = loadAssetJson("en")
        loadLanguage("vi")
    }

    fun loadLanguage(langCode: String) {
        currentLanguage = langCode
        primaryJson = if (langCode == "en") fallbackJson else loadAssetJson(langCode)
    }

    private fun loadAssetJson(langCode: String): JSONObject {
        return try {
            context.assets.open("translations/$langCode.json").bufferedReader().use {
                JSONObject(it.readText())
            }
        } catch (_: Exception) {
            JSONObject()
        }
    }

    fun get(path: String, fallback: String = path): String {
        resolvePath(primaryJson, path)?.let { return it }
        resolvePath(fallbackJson, path)?.let { return it }
        return fallback
    }

    fun modName(modId: String): String =
        get("mods.$modId.name", modId.replace('_', ' ').replaceFirstChar { it.uppercase() })

    fun modDesc(modId: String): String =
        get("mods.$modId.desc", "")

    fun modSettingName(modId: String, settingKey: String, fallback: String): String {
        resolvePath(primaryJson, "mods.$modId.$settingKey.name")?.let { return it }
        resolvePath(primaryJson, "mods.$modId.$settingKey")?.let { if (!it.startsWith("{")) return it }
        resolvePath(primaryJson, "shared_settings.$settingKey.name")?.let { return it }
        resolvePath(fallbackJson, "mods.$modId.$settingKey.name")?.let { return it }
        resolvePath(fallbackJson, "mods.$modId.$settingKey")?.let { if (!it.startsWith("{")) return it }
        resolvePath(fallbackJson, "shared_settings.$settingKey.name")?.let { return it }
        return fallback
    }

    private fun resolvePath(root: JSONObject, path: String): String? {
        val parts = path.split('.')
        var current: Any = root
        for (part in parts) {
            if (current is JSONObject && current.has(part)) {
                current = current.get(part)
            } else {
                return null
            }
        }
        return current as? String
    }
}
