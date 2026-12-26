#pragma once

#include "ConfigManager.hpp"

#include <memory>
#include <string>
#include <unordered_map>
#include <vector>

namespace atlas {

struct GameFrameContext {
    double deltaSeconds = 0.016;
    double timestampSeconds = 0.0;
    float playerX = 0.0f;
    float playerY = 64.0f;
    float playerZ = 0.0f;
    float speedBlocksPerSec = 0.0f;
    int pingMs = 0;
    float baseFov = 70.0f;
    float outputFov = 70.0f;
    float outputGamma = 1.0f;
    bool sprintRequested = false;
};

struct HudRenderItem {
    std::string modId;
    std::string text;
    HudConfig layout;
};

class IMod {
public:
    explicit IMod(std::string id, bool hasHud = false)
        : id_(std::move(id)), hasHud_(hasHud) {}
    virtual ~IMod() = default;

    const std::string& id() const { return id_; }
    bool hasHud() const { return hasHud_; }
    bool isEnabled() const { return enabled_; }

    void setEnabled(bool enabled) {
        if (enabled_ == enabled) return;
        enabled_ = enabled;
        if (enabled_) onEnable();
        else onDisable();
    }

    virtual void applyConfig(const ModConfig& cfg) {
        setEnabled(cfg.enabled);
        hud_ = cfg.hud;
    }

    virtual void onEnable() {}
    virtual void onDisable() {}
    virtual void onTick(GameFrameContext& /*ctx*/) {}
    virtual void onRenderHud(std::vector<HudRenderItem>& /*outItems*/) {}

protected:
    std::string id_;
    bool hasHud_ = false;
    bool enabled_ = false;
    HudConfig hud_;
};

class ModRegistry {
public:
    static ModRegistry& instance();

    void registerMod(std::unique_ptr<IMod> mod);
    void registerAllDefaultMods();
    void applyConfig(const ConfigManager& config);

    IMod* find(const std::string& id) const;
    bool toggle(const std::string& id);
    size_t count() const { return mods_.size(); }

    void tickAll(GameFrameContext& ctx);
    std::vector<HudRenderItem> collectHudItems();

private:
    std::vector<std::unique_ptr<IMod>> mods_;
    std::unordered_map<std::string, IMod*> byId_;
    bool initialized_ = false;
};

} // namespace atlas
