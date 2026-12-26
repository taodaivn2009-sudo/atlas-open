#pragma once

#include <string>
#include <unordered_map>

namespace atlas {

struct Waypoint {
    std::string name;
    float x = 0.0f;
    float y = 64.0f;
    float z = 0.0f;
};

class CommandManager {
public:
    static CommandManager& instance();

    std::string execute(const std::string& input);
    const std::unordered_map<std::string, Waypoint>& waypoints() const { return waypoints_; }

private:
    std::unordered_map<std::string, Waypoint> waypoints_;
};

} // namespace atlas
