#pragma once

#include "../core/ModRegistry.hpp"

#include <deque>

namespace atlas {

class FpsDisplayMod : public IMod {
public:
    FpsDisplayMod() : IMod("fps_display", true) {}
    void onTick(GameFrameContext& ctx) override;
    void onRenderHud(std::vector<HudRenderItem>& outItems) override;
    int currentFps() const { return currentFps_; }

private:
    std::deque<double> frameTimes_;
    int currentFps_ = 0;
    int onePercentLow_ = 0;
    bool showLows_ = false;
};

class FrameTimeDisplayMod : public IMod {
public:
    FrameTimeDisplayMod() : IMod("frame_time_display", true) {}
    void onTick(GameFrameContext& ctx) override;
    void onRenderHud(std::vector<HudRenderItem>& outItems) override;

private:
    double lastMs_ = 0.0;
};

class CpsDisplayMod : public IMod {
public:
    CpsDisplayMod() : IMod("cps_display", true) {}
    void recordLeftClick(double nowSec);
    void recordRightClick(double nowSec);
    void onTick(GameFrameContext& ctx) override;
    void onRenderHud(std::vector<HudRenderItem>& outItems) override;

private:
    std::deque<double> leftClicks_;
    std::deque<double> rightClicks_;
};

class CoordinatesMod : public IMod {
public:
    CoordinatesMod() : IMod("coordinates_display", true) {}
    void onTick(GameFrameContext& ctx) override;
    void onRenderHud(std::vector<HudRenderItem>& outItems) override;

private:
    float x_ = 0.0f, y_ = 64.0f, z_ = 0.0f;
};

class SpeedDisplayMod : public IMod {
public:
    SpeedDisplayMod() : IMod("speed_display", true) {}
    void onTick(GameFrameContext& ctx) override;
    void onRenderHud(std::vector<HudRenderItem>& outItems) override;

private:
    float speed_ = 0.0f;
};

class ClockMod : public IMod {
public:
    ClockMod() : IMod("clock", true) {}
    void onRenderHud(std::vector<HudRenderItem>& outItems) override;
};

class FullbrightMod : public IMod {
public:
    FullbrightMod() : IMod("fullbright", false) {}
    void applyConfig(const ModConfig& cfg) override;
    void onTick(GameFrameContext& ctx) override;

private:
    float gamma_ = 10.0f;
};

class ZoomMod : public IMod {
public:
    ZoomMod() : IMod("zoom", false) {}
    void setZoomActive(bool active) { zoomActive_ = active; }
    void applyConfig(const ModConfig& cfg) override;
    void onTick(GameFrameContext& ctx) override;

private:
    bool zoomActive_ = false;
    float zoomFactor_ = 4.0f;
    float currentMultiplier_ = 1.0f;
    float animSpeed_ = 1.0f;
};

class AutoSprintMod : public IMod {
public:
    AutoSprintMod() : IMod("auto_sprint", false) {}
    void onTick(GameFrameContext& ctx) override;
};

} // namespace atlas
