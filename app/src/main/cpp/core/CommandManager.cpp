#include "CommandManager.hpp"
#include "ModRegistry.hpp"

#include <sstream>
#include <vector>

namespace atlas {

CommandManager& CommandManager::instance() {
    static CommandManager mgr;
    return mgr;
}

std::string CommandManager::execute(const std::string& input) {
    std::istringstream iss(input);
    std::vector<std::string> args;
    std::string tok;
    while (iss >> tok) args.push_back(tok);
    if (args.empty()) return "Usage: .toggle <mod> | .waypoint add <name> <x> <y> <z> | .help";

    std::string cmd = args[0];
    if (!cmd.empty() && cmd[0] == '.') cmd.erase(0, 1);

    if (cmd == "help") {
        return "Valid commands: .toggle, .waypoint, .say, .help";
    }
    if (cmd == "toggle") {
        if (args.size() < 2) return "Usage: .toggle <mod_id>";
        if (!ModRegistry::instance().toggle(args[1])) {
            return "Unknown mod: " + args[1];
        }
        IMod* mod = ModRegistry::instance().find(args[1]);
        return args[1] + (mod && mod->isEnabled() ? " enabled" : " disabled");
    }
    if (cmd == "say") {
        if (args.size() < 2) return "Usage: .say <message>";
        std::string msg;
        for (size_t i = 1; i < args.size(); ++i) {
            if (i > 1) msg += ' ';
            msg += args[i];
        }
        return msg;
    }
    if (cmd == "waypoint") {
        if (args.size() >= 6 && args[1] == "add") {
            Waypoint wp;
            wp.name = args[2];
            try {
                wp.x = std::stof(args[3]);
                wp.y = std::stof(args[4]);
                wp.z = std::stof(args[5]);
            } catch (...) {
                return "Invalid coordinates.";
            }
            waypoints_[wp.name] = wp;
            return "Waypoint '" + wp.name + "' added.";
        }
        if (args.size() >= 3 && args[1] == "remove") {
            if (waypoints_.erase(args[2]) > 0) return "Waypoint '" + args[2] + "' removed.";
            return "Waypoint not found.";
        }
        if (args.size() >= 2 && args[1] == "list") {
            if (waypoints_.empty()) return "No waypoints saved.";
            std::string out = "Waypoints: ";
            bool first = true;
            for (const auto& [k, _] : waypoints_) {
                if (!first) out += ", ";
                out += k;
                first = false;
            }
            return out;
        }
        return "Usage: .waypoint add <name> <x> <y> <z> | remove <name> | list";
    }
    return "Unknown command: " + cmd;
}

} // namespace atlas
