#include <cassert>
#include <iostream>
#include <vector>

#include "../core/CommandManager.hpp"
#include "../core/ConfigManager.hpp"
#include "../core/HookManager.hpp"
#include "../core/ModRegistry.hpp"
#include "../mods/CoreMods.hpp"

int main() {
    auto& reg = atlas::ModRegistry::instance();
    reg.registerAllDefaultMods();

    // Verify all 74 Atlas mods are registered and unlocked
    assert(reg.count() == 74);

    // Load sample config JSON matching Kotlin ProfileRepository format
    atlas::ConfigManager cfg;
    const std::string sampleJson = R"({
      "version": 1,
      "activeProfile": "Default",
      "settings": {
        "language": "vi",
        "safeMode": false,
        "disableWatermark": true
      },
      "profiles": [{
        "name": "Default",
        "mods": {
          "fps_display": { "enabled": true, "hud": { "x": 0.05, "y": 0.05, "scale": 1.2, "opacity": 0.9 } },
          "cps_display": { "enabled": true, "hud": { "x": 0.05, "y": 0.15, "scale": 1.0, "opacity": 0.85 } },
          "fullbright": { "enabled": true },
          "auto_sprint": { "enabled": true },
          "zoom": { "enabled": true }
        }
      }]
    })";
    assert(cfg.loadFromJsonString(sampleJson));
    assert(cfg.client().disableWatermark == true);
    assert(cfg.client().language == "vi");

    reg.applyConfig(cfg);

    // Simulate frame tick
    atlas::GameFrameContext frame;
    frame.deltaSeconds = 1.0 / 120.0;
    frame.timestampSeconds = 10.0;
    frame.playerX = 124.0f;
    frame.playerY = 64.0f;
    frame.playerZ = -310.0f;
    frame.baseFov = 70.0f;

    auto* cps = dynamic_cast<atlas::CpsDisplayMod*>(reg.find("cps_display"));
    assert(cps != nullptr);
    cps->recordLeftClick(9.8);
    cps->recordLeftClick(9.9);
    cps->recordRightClick(9.95);

    auto* zoom = dynamic_cast<atlas::ZoomMod*>(reg.find("zoom"));
    assert(zoom != nullptr);
    zoom->setZoomActive(true);

    reg.tickAll(frame);
    assert(frame.sprintRequested == true);
    assert(frame.outputGamma == 10.0f);
    assert(frame.outputFov < frame.baseFov);

    auto hudItems = reg.collectHudItems();
    assert(hudItems.size() == 2); // fps_display + cps_display

    // Test commands
    auto& cmds = atlas::CommandManager::instance();
    std::string toggleReply = cmds.execute(".toggle fullbright");
    assert(toggleReply == "fullbright disabled");
    assert(!reg.find("fullbright")->isEnabled());

    std::string wpReply = cmds.execute(".waypoint add Home 100 64 -200");
    assert(wpReply == "Waypoint 'Home' added.");
    assert(cmds.waypoints().count("Home") == 1);

    // Test pattern scanner
    const uint8_t mem[] = {0x90, 0xAA, 0xBB, 0xCC, 0xDD, 0xEE};
    uintptr_t found = atlas::HookManager::findPattern(mem, sizeof(mem), "AA ?? CC DD");
    assert(found == reinterpret_cast<uintptr_t>(mem + 1));

    std::cout << "ALL ATLAS OPEN C++ ENGINE TESTS PASSED! (74 mods verified)\n";
    return 0;
}
