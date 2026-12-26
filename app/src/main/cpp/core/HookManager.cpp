#include "HookManager.hpp"

#include <sstream>

namespace atlas {

HookManager& HookManager::instance() {
    static HookManager mgr;
    return mgr;
}

uintptr_t HookManager::findPattern(const uint8_t* base, size_t size, const std::string& pattern) {
    if (!base || size == 0 || pattern.empty()) return 0;

    std::vector<int> bytes;
    std::istringstream iss(pattern);
    std::string token;
    while (iss >> token) {
        if (token == "?" || token == "??") {
            bytes.push_back(-1);
        } else {
            try {
                bytes.push_back(std::stoi(token, nullptr, 16) & 0xFF);
            } catch (...) {
                return 0;
            }
        }
    }
    if (bytes.empty() || bytes.size() > size) return 0;

    const size_t limit = size - bytes.size();
    for (size_t i = 0; i <= limit; ++i) {
        bool matched = true;
        for (size_t j = 0; j < bytes.size(); ++j) {
            if (bytes[j] != -1 && base[i + j] != static_cast<uint8_t>(bytes[j])) {
                matched = false;
                break;
            }
        }
        if (matched) {
            return reinterpret_cast<uintptr_t>(base + i);
        }
    }
    return 0;
}

bool HookManager::attachMinecraftLibrary(void* mcHandle) {
    mcHandle_ = mcHandle;
    return mcHandle_ != nullptr;
}

void HookManager::installCoreHooks() {
    hooks_.clear();
    if (safeMode_) {
        return; // Safe mode skips all native memory hooks
    }
    // Registered hook slots for eglSwapBuffers, GameRenderer::getFov, Options::getGamma,
    // ClientInstance::tick, and LocalPlayer::setSprinting.
    hooks_.push_back({"eglSwapBuffers", 0, mcHandle_ != nullptr});
    hooks_.push_back({"GameRenderer::getFov", 0, false});
    hooks_.push_back({"Options::getGamma", 0, false});
    hooks_.push_back({"ClientInstance::tick", 0, false});
}

} // namespace atlas
