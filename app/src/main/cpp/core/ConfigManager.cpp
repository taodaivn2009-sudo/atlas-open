#include "ConfigManager.hpp"

#include <fstream>
#include <sstream>

namespace atlas {

namespace {

// Minimal targeted JSON helpers for atlas_config.json
bool extractBool(const std::string& src, const std::string& key, bool fallback) {
    const std::string token = "\"" + key + "\"";
    auto pos = src.find(token);
    if (pos == std::string::npos) return fallback;
    pos = src.find(':', pos + token.size());
    if (pos == std::string::npos) return fallback;
    auto t = src.find("true", pos);
    auto f = src.find("false", pos);
    auto comma = src.find_first_of(",}", pos);
    if (t != std::string::npos && t < comma) return true;
    if (f != std::string::npos && f < comma) return false;
    return fallback;
}

std::string extractString(const std::string& src, const std::string& key, const std::string& fallback) {
    const std::string token = "\"" + key + "\"";
    auto pos = src.find(token);
    if (pos == std::string::npos) return fallback;
    pos = src.find(':', pos + token.size());
    if (pos == std::string::npos) return fallback;
    auto q1 = src.find('"', pos + 1);
    if (q1 == std::string::npos) return fallback;
    auto q2 = src.find('"', q1 + 1);
    if (q2 == std::string::npos) return fallback;
    return src.substr(q1 + 1, q2 - q1 - 1);
}

float extractFloat(const std::string& src, const std::string& key, float fallback) {
    const std::string token = "\"" + key + "\"";
    auto pos = src.find(token);
    if (pos == std::string::npos) return fallback;
    pos = src.find(':', pos + token.size());
    if (pos == std::string::npos) return fallback;
    try {
        return std::stof(src.substr(pos + 1));
    } catch (...) {
        return fallback;
    }
}

} // namespace

bool ConfigManager::loadFromFile(const std::string& path) {
    std::ifstream file(path);
    if (!file.is_open()) return false;
    std::stringstream ss;
    ss << file.rdbuf();
    return loadFromJsonString(ss.str());
}

bool ConfigManager::loadFromJsonString(const std::string& json) {
    if (json.empty()) return false;
    client_.activeProfile = extractString(json, "activeProfile", "Default");
    client_.language = extractString(json, "language", "vi");
    client_.safeMode = extractBool(json, "safeMode", false);
    client_.disableVsync = extractBool(json, "disableVsync", false);
    client_.performanceMode = extractBool(json, "performanceMode", false);
    client_.disableWatermark = extractBool(json, "disableWatermark", true);
    client_.loadShaderPacks = extractBool(json, "loadShaderPacks", true);
    client_.loadCustomSkinGeometry = extractBool(json, "loadCustomSkinGeometry", true);
    client_.ingamePackChanging = extractBool(json, "ingamePackChanging", true);
    client_.uiScale = extractFloat(json, "uiScale", 1.0f);

    // Scan mod blocks inside the active profile's "mods" object
    const std::string profileMarker = "\"name\": \"" + client_.activeProfile + "\"";
    size_t searchStart = json.find(profileMarker);
    if (searchStart == std::string::npos) {
        searchStart = json.find("\"name\":\"" + client_.activeProfile + "\"");
    }
    if (searchStart == std::string::npos) searchStart = 0;

    size_t modsPos = json.find("\"mods\"", searchStart);
    if (modsPos != std::string::npos) {
        size_t brace = json.find('{', modsPos);
        if (brace != std::string::npos) {
            int depth = 1;
            size_t i = brace + 1;
            while (i < json.size() && depth > 0) {
                if (depth == 1 && json[i] == '"') {
                    size_t endKey = json.find('"', i + 1);
                    if (endKey == std::string::npos) break;
                    std::string modId = json.substr(i + 1, endKey - i - 1);
                    size_t objStart = json.find('{', endKey);
                    if (objStart == std::string::npos) break;
                    int objDepth = 1;
                    size_t j = objStart + 1;
                    while (j < json.size() && objDepth > 0) {
                        if (json[j] == '{') objDepth++;
                        else if (json[j] == '}') objDepth--;
                        j++;
                    }
                    std::string modBlock = json.substr(objStart, j - objStart);
                    ModConfig cfg;
                    cfg.enabled = extractBool(modBlock, "enabled", false);
                    cfg.hud.x = extractFloat(modBlock, "x", 0.04f);
                    cfg.hud.y = extractFloat(modBlock, "y", 0.06f);
                    cfg.hud.scale = extractFloat(modBlock, "scale", 1.0f);
                    cfg.hud.opacity = extractFloat(modBlock, "opacity", 0.85f);
                    mods_[modId] = cfg;
                    i = j;
                    continue;
                }
                if (json[i] == '{') depth++;
                else if (json[i] == '}') depth--;
                i++;
            }
        }
    }
    return true;
}

const ModConfig* ConfigManager::getModConfig(const std::string& modId) const {
    auto it = mods_.find(modId);
    return it == mods_.end() ? nullptr : &it->second;
}

void ConfigManager::setModEnabled(const std::string& modId, bool enabled) {
    mods_[modId].enabled = enabled;
}

void ConfigManager::setModFloat(const std::string& modId, const std::string& key, float value) {
    mods_[modId].floats[key] = value;
}

void ConfigManager::setModBool(const std::string& modId, const std::string& key, bool value) {
    mods_[modId].bools[key] = value;
}

void ConfigManager::setModString(const std::string& modId, const std::string& key, const std::string& value) {
    mods_[modId].strings[key] = value;
}

} // namespace atlas
