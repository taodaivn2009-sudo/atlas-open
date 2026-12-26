#pragma once

#include <string>
#include <unordered_map>

namespace atlas {

struct HudConfig {
    float x = 0.04f;
    float y = 0.06f;
    float scale = 1.0f;
    float opacity = 0.85f;
    bool border = false;
    bool minecraftFont = true;
};

struct ModConfig {
    bool enabled = false;
    HudConfig hud;
    std::unordered_map<std::string, bool> bools;
    std::unordered_map<std::string, float> floats;
    std::unordered_map<std::string, int> ints;
    std::unordered_map<std::string, std::string> strings;
};

struct ClientConfig {
    std::string activeProfile = "Default";
    std::string language = "vi";
    bool safeMode = false;
    bool disableVsync = false;
    bool performanceMode = false;
    bool disableWatermark = true;
    bool loadShaderPacks = true;
    bool loadCustomSkinGeometry = true;
    bool ingamePackChanging = true;
    float uiScale = 1.0f;
};

class ConfigManager {
public:
    bool loadFromFile(const std::string& path);
    bool loadFromJsonString(const std::string& json);

    const ClientConfig& client() const { return client_; }
    const ModConfig* getModConfig(const std::string& modId) const;
    void setModEnabled(const std::string& modId, bool enabled);
    void setModFloat(const std::string& modId, const std::string& key, float value);
    void setModBool(const std::string& modId, const std::string& key, bool value);
    void setModString(const std::string& modId, const std::string& key, const std::string& value);

private:
    ClientConfig client_;
    std::unordered_map<std::string, ModConfig> mods_;
};

} // namespace atlas
