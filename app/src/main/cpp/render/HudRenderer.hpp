#pragma once

#include "../core/ModRegistry.hpp"
#include <vector>

namespace atlas {

class HudRenderer {
public:
    static HudRenderer& instance();

    void onGlContextReady(int width, int height);
    void renderFrame(const std::vector<HudRenderItem>& items, bool showWatermark);
    int viewportWidth() const { return width_; }
    int viewportHeight() const { return height_; }

private:
    int width_ = 1920;
    int height_ = 1080;
    bool initialized_ = false;
};

} // namespace atlas
