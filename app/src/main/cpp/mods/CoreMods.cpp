#include "CoreMods.hpp"

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <ctime>

namespace atlas {

void FpsDisplayMod::onTick(GameFrameContext& ctx) {
    if (ctx.deltaSeconds <= 0.0001) return;
    frameTimes_.push_back(ctx.deltaSeconds);
    if (frameTimes_.size() > 120) frameTimes_.pop_front();

    double sum = 0.0;
    for (double dt : frameTimes_) sum += dt;
    double avgDt = sum / static_cast<double>(frameTimes_.size());
    currentFps_ = static_cast<int>(std::round(1.0 / avgDt));

    std::vector<double> sorted(frameTimes_.begin(), frameTimes_.end());
    std::sort(sorted.begin(), sorted.end(), std::greater<double>());
    size_t idx = std::max<size_t>(0, sorted.size() / 100);
    onePercentLow_ = static_cast<int>(std::round(1.0 / std::max(sorted[idx], 0.0001)));
}

void FpsDisplayMod::onRenderHud(std::vector<HudRenderItem>& outItems) {
    char buf[64];
    if (showLows_) {
        std::snprintf(buf, sizeof(buf), "%d FPS (%d low)", currentFps_, onePercentLow_);
    } else {
        std::snprintf(buf, sizeof(buf), "%d FPS", currentFps_);
    }
    outItems.push_back({id_, buf, hud_});
}

void FrameTimeDisplayMod::onTick(GameFrameContext& ctx) {
    lastMs_ = ctx.deltaSeconds * 1000.0;
}

void FrameTimeDisplayMod::onRenderHud(std::vector<HudRenderItem>& outItems) {
    char buf[32];
    std::snprintf(buf, sizeof(buf), "%.1f ms", lastMs_);
    outItems.push_back({id_, buf, hud_});
}

void CpsDisplayMod::recordLeftClick(double nowSec) { leftClicks_.push_back(nowSec); }
void CpsDisplayMod::recordRightClick(double nowSec) { rightClicks_.push_back(nowSec); }

void CpsDisplayMod::onTick(GameFrameContext& ctx) {
    const double cutoff = ctx.timestampSeconds - 1.0;
    while (!leftClicks_.empty() && leftClicks_.front() < cutoff) leftClicks_.pop_front();
    while (!rightClicks_.empty() && rightClicks_.front() < cutoff) rightClicks_.pop_front();
}

void CpsDisplayMod::onRenderHud(std::vector<HudRenderItem>& outItems) {
    char buf[32];
    std::snprintf(buf, sizeof(buf), "%zu | %zu CPS", leftClicks_.size(), rightClicks_.size());
    outItems.push_back({id_, buf, hud_});
}

void CoordinatesMod::onTick(GameFrameContext& ctx) {
    x_ = ctx.playerX;
    y_ = ctx.playerY;
    z_ = ctx.playerZ;
}

void CoordinatesMod::onRenderHud(std::vector<HudRenderItem>& outItems) {
    char buf[64];
    std::snprintf(buf, sizeof(buf), "X: %.0f  Y: %.0f  Z: %.0f", x_, y_, z_);
    outItems.push_back({id_, buf, hud_});
}

void SpeedDisplayMod::onTick(GameFrameContext& ctx) {
    speed_ = ctx.speedBlocksPerSec;
}

void SpeedDisplayMod::onRenderHud(std::vector<HudRenderItem>& outItems) {
    char buf[32];
    std::snprintf(buf, sizeof(buf), "%.2f b/s", speed_);
    outItems.push_back({id_, buf, hud_});
}

void ClockMod::onRenderHud(std::vector<HudRenderItem>& outItems) {
    std::time_t now = std::time(nullptr);
    std::tm tmBuf{};
    localtime_r(&now, &tmBuf);
    char buf[32];
    std::snprintf(buf, sizeof(buf), "%02d:%02d:%02d", tmBuf.tm_hour, tmBuf.tm_min, tmBuf.tm_sec);
    outItems.push_back({id_, buf, hud_});
}

void FullbrightMod::applyConfig(const ModConfig& cfg) {
    IMod::applyConfig(cfg);
    auto it = cfg.floats.find("gamma");
    if (it != cfg.floats.end()) gamma_ = it->second;
}

void FullbrightMod::onTick(GameFrameContext& ctx) {
    ctx.outputGamma = gamma_;
}

void ZoomMod::applyConfig(const ModConfig& cfg) {
    IMod::applyConfig(cfg);
    auto it = cfg.floats.find("zoom_amount");
    if (it != cfg.floats.end()) zoomFactor_ = std::max(1.1f, it->second);
    auto sp = cfg.floats.find("animation_speed");
    if (sp != cfg.floats.end()) animSpeed_ = std::max(0.1f, sp->second);
}

void ZoomMod::onTick(GameFrameContext& ctx) {
    const float target = zoomActive_ ? (1.0f / zoomFactor_) : 1.0f;
    const float alpha = std::min(1.0f, static_cast<float>(ctx.deltaSeconds) * 12.0f * animSpeed_);
    currentMultiplier_ += (target - currentMultiplier_) * alpha;
    ctx.outputFov = ctx.baseFov * currentMultiplier_;
}

void AutoSprintMod::onTick(GameFrameContext& ctx) {
    ctx.sprintRequested = true;
}

namespace {
class GenericMod : public IMod {
public:
    GenericMod(std::string id, bool hasHud) : IMod(std::move(id), hasHud) {}
};
} // namespace

void ModRegistry::registerAllDefaultMods() {
    if (initialized_) return;
    initialized_ = true;

    // Core implemented mods
    registerMod(std::make_unique<FpsDisplayMod>());
    registerMod(std::make_unique<FrameTimeDisplayMod>());
    registerMod(std::make_unique<CpsDisplayMod>());
    registerMod(std::make_unique<CoordinatesMod>());
    registerMod(std::make_unique<SpeedDisplayMod>());
    registerMod(std::make_unique<ClockMod>());
    registerMod(std::make_unique<FullbrightMod>());
    registerMod(std::make_unique<ZoomMod>());
    registerMod(std::make_unique<AutoSprintMod>());

    // Remaining mods from the 74-mod Atlas catalog (all unlocked, ready for hook expansion)
    const std::vector<std::pair<std::string, bool>> catalog = {
        {"no_disconnect", false}, {"break_indicator", true}, {"bow_indicator", true},
        {"player_tab", true}, {"armor_hud", true}, {"inventory_hud", true},
        {"chunk_borders", false}, {"hitboxes", false}, {"ping_display", true},
        {"quick_drop", false}, {"offhand_shortcut", false}, {"inventory_hotkeys", false},
        {"quick_perspective", false}, {"command_shortcuts", false}, {"command_hotkey", false},
        {"environment", false}, {"text_hotkey", false}, {"view_model", false},
        {"hurt_cam", false}, {"server_display", true}, {"keystrokes", true},
        {"cinematic_camera", false}, {"gyro", false}, {"haptics", false},
        {"crosshair", false}, {"reach_display", true}, {"third_person_nametag", false},
        {"audio_subtitles", true}, {"freelook", false}, {"waypoints", false},
        {"render_options", false}, {"block_overlay", false}, {"motion_blur", false},
        {"tnt_timer", false}, {"auto_gg", false}, {"auto_requeue", false},
        {"nickname", false}, {"player_effect_hud", true}, {"paperdoll", true},
        {"light_overlay", false}, {"minimap", true}, {"health_warn", false},
        {"cps_limiter", false}, {"direction_hud", true}, {"dynamic_lighting", false},
        {"quick_hide_hud", false}, {"item_counter", true}, {"debug_menu", true},
        {"disable_ore_ui", false}, {"combo_counter", true}, {"fast_inventory", false},
        {"touch_controls_unlocker", false}, {"invert_hotbar", false}, {"gui_scale_changer", false},
        {"movable_bossbar", true}, {"movable_scoreboard", true}, {"movable_chat", true},
        {"crystal_optimizer", false}, {"item_physics", false}, {"air_swing", false},
        {"shulker_preview", false}, {"glint_color", false}, {"slime_chunk_overlay", false},
        {"quick_item_move", false}, {"control_debug", true}
    };

    for (const auto& [modId, hasHud] : catalog) {
        registerMod(std::make_unique<GenericMod>(modId, hasHud));
    }
}

} // namespace atlas
