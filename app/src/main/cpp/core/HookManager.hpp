#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace atlas {

struct HookEntry {
    std::string name;
    uintptr_t targetAddr = 0;
    bool active = false;
};

class HookManager {
public:
    static constexpr const char* TARGET_MC_VERSION = "1.26.71.1";

    static HookManager& instance();

    void setSafeMode(bool safeMode) { safeMode_ = safeMode; }
    bool isSafeMode() const { return safeMode_; }

    // Clean-room byte-pattern scanner for Bedrock version-independent hook resolution
    static uintptr_t findPattern(const uint8_t* base, size_t size, const std::string& pattern);

    bool attachMinecraftLibrary(void* mcHandle);
    void installCoreHooks();
    const std::vector<HookEntry>& hooks() const { return hooks_; }

private:
    bool safeMode_ = false;
    void* mcHandle_ = nullptr;
    std::vector<HookEntry> hooks_;
};

} // namespace atlas
