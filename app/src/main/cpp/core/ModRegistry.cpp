#include "ModRegistry.hpp"

namespace atlas {

ModRegistry& ModRegistry::instance() {
    static ModRegistry reg;
    return reg;
}

void ModRegistry::registerMod(std::unique_ptr<IMod> mod) {
    if (!mod) return;
    if (byId_.count(mod->id())) return;
    byId_[mod->id()] = mod.get();
    mods_.push_back(std::move(mod));
}

void ModRegistry::applyConfig(const ConfigManager& config) {
    for (auto& mod : mods_) {
        if (const ModConfig* cfg = config.getModConfig(mod->id())) {
            mod->applyConfig(*cfg);
        }
    }
}

IMod* ModRegistry::find(const std::string& id) const {
    auto it = byId_.find(id);
    return it == byId_.end() ? nullptr : it->second;
}

bool ModRegistry::toggle(const std::string& id) {
    IMod* mod = find(id);
    if (!mod) return false;
    mod->setEnabled(!mod->isEnabled());
    return true;
}

void ModRegistry::tickAll(GameFrameContext& ctx) {
    for (auto& mod : mods_) {
        if (mod->isEnabled()) {
            mod->onTick(ctx);
        }
    }
}

std::vector<HudRenderItem> ModRegistry::collectHudItems() {
    std::vector<HudRenderItem> items;
    for (auto& mod : mods_) {
        if (mod->isEnabled() && mod->hasHud()) {
            mod->onRenderHud(items);
        }
    }
    return items;
}

} // namespace atlas
