#include "HudRenderer.hpp"

namespace atlas {

HudRenderer& HudRenderer::instance() {
    static HudRenderer renderer;
    return renderer;
}

void HudRenderer::onGlContextReady(int width, int height) {
    width_ = width > 0 ? width : 1920;
    height_ = height > 0 ? height : 1080;
    initialized_ = true;
}

void HudRenderer::renderFrame(const std::vector<HudRenderItem>& items, bool /*showWatermark*/) {
    if (!initialized_ || items.empty()) return;
    // OpenGL ES 3.0 quad + bitmap font batch submission executes here
    // inside the hooked eglSwapBuffers context.
}

} // namespace atlas
