package com.atlasopen.client.data

import com.atlasopen.client.model.ModCategory
import com.atlasopen.client.model.ModDefinition
import com.atlasopen.client.model.ModSettingDef.*

/**
 * Complete catalog of all 74 Atlas Client mods.
 * 100% free and unlocked — zero premium restrictions, zero ads.
 */
object ModCatalog {

    val allMods: List<ModDefinition> = listOf(
        // --- HUD Mods ---
        ModDefinition(
            id = "fps_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultEnabled = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.04f,
            hudPreviewText = "120 FPS",
            settings = listOf(
                Toggle("show_lows", false, fallbackLabel = "Show 1% Lows"),
                Text("lows_prefix", " (", fallbackLabel = "Lows Prefix"),
                Text("lows_suffix", " low)", fallbackLabel = "Lows Suffix")
            )
        ),
        ModDefinition(
            id = "frame_time_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.12f,
            hudPreviewText = "8.3 ms",
            settings = listOf(
                IntSlider("interval", 500, 100, 2000, "ms", fallbackLabel = "Update Interval")
            )
        ),
        ModDefinition(
            id = "cps_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultEnabled = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.20f,
            hudPreviewText = "12 | 8 CPS",
            settings = listOf(
                Choice("mode", listOf("both", "left", "right"), "both", fallbackLabel = "Mode"),
                Toggle("attacks_for_left", true, fallbackLabel = "Count Attacks as Left")
            )
        ),
        ModDefinition(
            id = "coordinates_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultEnabled = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.28f,
            hudPreviewText = "X: 124  Y: 64  Z: -310"
        ),
        ModDefinition(
            id = "ping_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.36f,
            hudPreviewText = "28 ms"
        ),
        ModDefinition(
            id = "speed_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.44f,
            hudPreviewText = "5.61 b/s"
        ),
        ModDefinition(
            id = "clock",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.80f,
            defaultHudY = 0.04f,
            hudPreviewText = "14:30:05",
            settings = listOf(
                Toggle("twenty_four_hour_time", true, fallbackLabel = "24-Hour Time"),
                Toggle("show_seconds", true, fallbackLabel = "Show Seconds"),
                Toggle("show_date", false, fallbackLabel = "Show Date"),
                Text("date_format", "dd/MM/yyyy", fallbackLabel = "Date Format")
            )
        ),
        ModDefinition(
            id = "keystrokes",
            category = ModCategory.HUD,
            hasHud = true,
            defaultEnabled = true,
            defaultHudX = 0.82f,
            defaultHudY = 0.16f,
            hudPreviewText = "[W]\n[A][S][D]\n[SPACE]",
            settings = listOf(
                FloatSlider("keystroke_size", 1.0f, 0.5f, 2.0f, 0.1f, fallbackLabel = "Key Size"),
                Toggle("space_bar", true, fallbackLabel = "Show Space Bar"),
                FloatSlider("space_bar_size", 1.0f, 0.5f, 2.0f, 0.1f, fallbackLabel = "Space Bar Size"),
                Color("unpressed_color", 0xAA161B22L, fallbackLabel = "Unpressed Color"),
                Color("pressed_color", 0xDD38BDF8L, fallbackLabel = "Pressed Color")
            )
        ),
        ModDefinition(
            id = "armor_hud",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.82f,
            defaultHudY = 0.52f,
            hudPreviewText = "Armor 98%",
            settings = listOf(
                Toggle("horizontal", false, fallbackLabel = "Horizontal"),
                Choice("durability", listOf("percent", "number", "bar", "none"), "percent", fallbackLabel = "Durability"),
                Toggle("adaptive_durability_color", true, fallbackLabel = "Adaptive Color"),
                FloatSlider("item_size", 1.0f, 0.5f, 2.0f, 0.1f, fallbackLabel = "Item Size")
            )
        ),
        ModDefinition(
            id = "inventory_hud",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.60f,
            defaultHudY = 0.68f,
            hudPreviewText = "[Inventory 3x9]",
            settings = listOf(
                Choice("background_style", listOf("modern", "minecraft", "transparent"), "modern", fallbackLabel = "Background"),
                Toggle("show_hotbar", false, fallbackLabel = "Show Hotbar"),
                Toggle("show_counts", true, fallbackLabel = "Show Item Counts"),
                FloatSlider("scale", 1.0f, 0.5f, 2.0f, 0.1f, fallbackLabel = "Scale"),
                Toggle("minecraft_color", false, fallbackLabel = "Minecraft Colors")
            )
        ),
        ModDefinition(
            id = "player_effect_hud",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.54f,
            hudPreviewText = "Speed II 2:45",
            settings = listOf(
                Toggle("show_effect_names", true, fallbackLabel = "Show Effect Names"),
                FloatSlider("hud_size", 1.0f, 0.5f, 2.0f, 0.1f, fallbackLabel = "HUD Size")
            )
        ),
        ModDefinition(
            id = "minimap",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.80f,
            defaultHudY = 0.68f,
            hudPreviewText = "[Minimap]",
            settings = listOf(
                FloatSlider("size", 120f, 64f, 240f, 8f, "px", fallbackLabel = "Size"),
                FloatSlider("zoom_out", 1.0f, 0.5f, 3.0f, 0.25f, fallbackLabel = "Zoom Out"),
                FloatSlider("bg_opacity", 0.75f, 0f, 1f, 0.05f, fallbackLabel = "Background Opacity"),
                Toggle("shading_enabled", true, fallbackLabel = "Terrain Shading"),
                Toggle("show_chunk_borders", false, fallbackLabel = "Chunk Borders")
            )
        ),
        ModDefinition(
            id = "direction_hud",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.38f,
            defaultHudY = 0.04f,
            hudPreviewText = "NW  —  N  —  NE",
            settings = listOf(
                FloatSlider("fade_out_factor", 0.4f, 0f, 1f, 0.05f, fallbackLabel = "Edge Fade")
            )
        ),
        ModDefinition(
            id = "server_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.64f,
            hudPreviewText = "play.example.net",
            settings = listOf(
                Toggle("show_featured_name", true, fallbackLabel = "Show Featured Name"),
                Toggle("show_numeric_ip", false, fallbackLabel = "Show Numeric IP")
            )
        ),
        ModDefinition(
            id = "reach_display",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.72f,
            hudPreviewText = "2.84 blocks"
        ),
        ModDefinition(
            id = "combo_counter",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.03f,
            defaultHudY = 0.80f,
            hudPreviewText = "4 Combo"
        ),
        ModDefinition(
            id = "item_counter",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.28f,
            defaultHudY = 0.72f,
            hudPreviewText = "Totems: 2 | Arrows: 64",
            settings = listOf(
                Toggle("potions", true, fallbackLabel = "Potions"),
                Toggle("arrows", true, fallbackLabel = "Arrows"),
                Toggle("crystals", true, fallbackLabel = "End Crystals"),
                Toggle("totems", true, fallbackLabel = "Totems"),
                Toggle("xp_bottles", false, fallbackLabel = "XP Bottles")
            )
        ),
        ModDefinition(
            id = "break_indicator",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.44f,
            defaultHudY = 0.56f,
            hudPreviewText = "Break: 64%",
            settings = listOf(
                Toggle("last", true, fallbackLabel = "Keep Last Progress")
            )
        ),
        ModDefinition(
            id = "bow_indicator",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.44f,
            defaultHudY = 0.62f,
            hudPreviewText = "Bow: 100%",
            settings = listOf(
                Toggle("hide_when_charged", false, fallbackLabel = "Hide When Full")
            )
        ),
        ModDefinition(
            id = "paperdoll",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.04f,
            defaultHudY = 0.14f,
            hudPreviewText = "[Paper Doll]",
            settings = listOf(
                FloatSlider("size", 1.0f, 0.5f, 2.0f, 0.1f, fallbackLabel = "Size"),
                Toggle("always_show", true, fallbackLabel = "Always Show")
            )
        ),
        ModDefinition(
            id = "audio_subtitles",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.72f,
            defaultHudY = 0.78f,
            hudPreviewText = "< Footsteps"
        ),
        ModDefinition(
            id = "player_tab",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.35f,
            defaultHudY = 0.12f,
            hudPreviewText = "[Player Tab]",
            settings = listOf(
                IntSlider("column_gap", 12, 4, 32, "px", fallbackLabel = "Column Gap"),
                Toggle("hold", true, fallbackLabel = "Hold Key")
            )
        ),
        ModDefinition(
            id = "debug_menu",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.02f,
            defaultHudY = 0.02f,
            hudPreviewText = "F3 Debug Overlay",
            settings = listOf(
                Toggle("hide_mods", false, fallbackLabel = "Hide Other Mods")
            )
        ),
        ModDefinition(
            id = "movable_bossbar",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.34f,
            defaultHudY = 0.08f,
            hudPreviewText = "[Bossbar]"
        ),
        ModDefinition(
            id = "movable_scoreboard",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.78f,
            defaultHudY = 0.34f,
            hudPreviewText = "[Scoreboard]"
        ),
        ModDefinition(
            id = "movable_chat",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.04f,
            defaultHudY = 0.66f,
            hudPreviewText = "[Chat Box]"
        ),
        ModDefinition(
            id = "control_debug",
            category = ModCategory.HUD,
            hasHud = true,
            defaultHudX = 0.45f,
            defaultHudY = 0.80f,
            hudPreviewText = "Input Debug"
        ),

        // --- PvP Mods ---
        ModDefinition(
            id = "hitboxes",
            category = ModCategory.PVP,
            settings = listOf(
                Color("box_color", 0xFF38BDF8L, fallbackLabel = "Box Color"),
                FloatSlider("outline_thickness", 1.5f, 0.5f, 5.0f, 0.25f, fallbackLabel = "Outline Thickness"),
                Toggle("players_only", false, fallbackLabel = "Players Only"),
                Toggle("show_eye_line", true, fallbackLabel = "Show Eye Line"),
                Color("eye_line_color", 0xFFEF4444L, fallbackLabel = "Eye Line Color")
            )
        ),
        ModDefinition(
            id = "crosshair",
            category = ModCategory.PVP,
            settings = listOf(
                Toggle("red_when_entity_in_reach", true, fallbackLabel = "Red When In Reach")
            )
        ),
        ModDefinition(
            id = "cps_limiter",
            category = ModCategory.PVP,
            settings = listOf(
                IntSlider("max_cps", 15, 5, 30, " CPS", fallbackLabel = "Max CPS")
            )
        ),
        ModDefinition(
            id = "tnt_timer",
            category = ModCategory.PVP,
            settings = listOf(
                Color("fg_color", 0xFFFACC15L, fallbackLabel = "Timer Color")
            )
        ),
        ModDefinition(
            id = "health_warn",
            category = ModCategory.PVP,
            settings = listOf(
                IntSlider("health_threshold", 6, 2, 18, " HP", fallbackLabel = "Health Threshold"),
                Color("vignette_color", 0xAAEF4444L, fallbackLabel = "Vignette Color"),
                Toggle("fade", true, fallbackLabel = "Smooth Fade")
            )
        ),
        ModDefinition(
            id = "crystal_optimizer",
            category = ModCategory.PVP
        ),
        ModDefinition(
            id = "air_swing",
            category = ModCategory.PVP
        ),
        ModDefinition(
            id = "hurt_cam",
            category = ModCategory.PVP
        ),

        // --- Visual Mods ---
        ModDefinition(
            id = "fullbright",
            category = ModCategory.VISUAL,
            defaultEnabled = true,
            settings = listOf(
                FloatSlider("gamma", 10.0f, 1.0f, 15.0f, 0.5f, fallbackLabel = "Gamma")
            )
        ),
        ModDefinition(
            id = "zoom",
            category = ModCategory.VISUAL,
            defaultEnabled = true,
            settings = listOf(
                FloatSlider("zoom_amount", 4.0f, 1.5f, 10.0f, 0.5f, "x", fallbackLabel = "Zoom Factor"),
                Toggle("animation", true, fallbackLabel = "Smooth Animation"),
                FloatSlider("animation_speed", 1.0f, 0.2f, 3.0f, 0.1f, fallbackLabel = "Animation Speed"),
                Toggle("hold", true, fallbackLabel = "Hold Key"),
                Toggle("dpi_adjust", true, fallbackLabel = "Adjust Sensitivity"),
                Keybind("key_bind", 31, fallbackLabel = "Zoom Key")
            )
        ),
        ModDefinition(
            id = "freelook",
            category = ModCategory.VISUAL,
            settings = listOf(
                Toggle("hold", true, fallbackLabel = "Hold Key"),
                Keybind("key_bind", 0, fallbackLabel = "Freelook Key")
            )
        ),
        ModDefinition(
            id = "cinematic_camera",
            category = ModCategory.VISUAL,
            settings = listOf(
                FloatSlider("intensity", 0.5f, 0.1f, 1.0f, 0.05f, fallbackLabel = "Smoothness")
            )
        ),
        ModDefinition(
            id = "motion_blur",
            category = ModCategory.VISUAL,
            settings = listOf(
                FloatSlider("intensity", 0.35f, 0.05f, 1.0f, 0.05f, fallbackLabel = "Intensity"),
                Toggle("frame_blending", true, fallbackLabel = "Frame Blending"),
                Toggle("exclude_yourself", true, fallbackLabel = "Exclude Hand")
            )
        ),
        ModDefinition(
            id = "environment",
            category = ModCategory.VISUAL,
            settings = listOf(
                Toggle("editing_time", false, fallbackLabel = "Override Time"),
                IntSlider("new_time", 6000, 0, 24000, "", fallbackLabel = "World Time"),
                Toggle("edit_weather", false, fallbackLabel = "Override Weather"),
                FloatSlider("rain_amount", 0f, 0f, 1f, 0.05f, fallbackLabel = "Rain"),
                FloatSlider("thunderstorm_amount", 0f, 0f, 1f, 0.05f, fallbackLabel = "Thunderstorm")
            )
        ),
        ModDefinition(
            id = "view_model",
            category = ModCategory.VISUAL,
            settings = listOf(
                FloatSlider("translation_x", 0f, -1f, 1f, 0.05f, fallbackLabel = "Translate X"),
                FloatSlider("translation_y", 0f, -1f, 1f, 0.05f, fallbackLabel = "Translate Y"),
                FloatSlider("translation_z", 0f, -1f, 1f, 0.05f, fallbackLabel = "Translate Z"),
                FloatSlider("rotation_x", 0f, -180f, 180f, 5f, "°", fallbackLabel = "Rotate X"),
                FloatSlider("rotation_y", 0f, -180f, 180f, 5f, "°", fallbackLabel = "Rotate Y")
            )
        ),
        ModDefinition(
            id = "block_overlay",
            category = ModCategory.VISUAL,
            settings = listOf(
                Toggle("outline", true, fallbackLabel = "Outline"),
                FloatSlider("outline_thickness", 2.0f, 0.5f, 6.0f, 0.25f, fallbackLabel = "Outline Thickness"),
                Color("color", 0xFF38BDF8L, fallbackLabel = "Primary Color"),
                Color("color2", 0xFF818CF8L, fallbackLabel = "Secondary Color"),
                Toggle("color_wave", false, fallbackLabel = "Color Wave")
            )
        ),
        ModDefinition(
            id = "render_options",
            category = ModCategory.VISUAL,
            settings = listOf(
                Toggle("disable_entities", false, fallbackLabel = "Disable Entities"),
                Toggle("disable_block_entities", false, fallbackLabel = "Disable Block Entities"),
                Toggle("disable_particles", false, fallbackLabel = "Disable Particles")
            )
        ),
        ModDefinition(
            id = "third_person_nametag",
            category = ModCategory.VISUAL
        ),
        ModDefinition(
            id = "dynamic_lighting",
            category = ModCategory.VISUAL
        ),
        ModDefinition(
            id = "item_physics",
            category = ModCategory.VISUAL,
            settings = listOf(
                Toggle("disable_shadows", false, fallbackLabel = "Disable Shadows")
            )
        ),
        ModDefinition(
            id = "glint_color",
            category = ModCategory.VISUAL,
            settings = listOf(
                Color("glint_color", 0xFFA855F7L, fallbackLabel = "Glint Color")
            )
        ),
        ModDefinition(
            id = "gui_scale_changer",
            category = ModCategory.VISUAL,
            settings = listOf(
                IntSlider("gui_scale", 0, -2, 4, "", fallbackLabel = "GUI Scale Offset")
            )
        ),
        ModDefinition(
            id = "disable_ore_ui",
            category = ModCategory.VISUAL,
            settings = listOf(
                Toggle("play_screen", true, fallbackLabel = "Play Screen"),
                Toggle("main_menu", false, fallbackLabel = "Main Menu"),
                Toggle("create_world", true, fallbackLabel = "Create World"),
                Toggle("edit_world", true, fallbackLabel = "Edit World"),
                Toggle("death_screen", false, fallbackLabel = "Death Screen")
            )
        ),

        // --- Movement Mods ---
        ModDefinition(
            id = "auto_sprint",
            category = ModCategory.MOVEMENT,
            defaultEnabled = true
        ),

        // --- Controls Mods ---
        ModDefinition(
            id = "quick_drop",
            category = ModCategory.CONTROLS,
            settings = listOf(
                Toggle("java_drop", true, fallbackLabel = "Java-style Drop")
            )
        ),
        ModDefinition(
            id = "offhand_shortcut",
            category = ModCategory.CONTROLS,
            settings = listOf(Keybind("key_bind", 0, fallbackLabel = "Offhand Key"))
        ),
        ModDefinition(
            id = "inventory_hotkeys",
            category = ModCategory.CONTROLS,
            settings = listOf(Text("slots", "1,2,3,4,5,6,7,8,9", fallbackLabel = "Hotbar Slots"))
        ),
        ModDefinition(
            id = "quick_perspective",
            category = ModCategory.CONTROLS,
            settings = listOf(
                Toggle("quick_switch", true, fallbackLabel = "Quick Switch"),
                Choice("perspective", listOf("first_person", "third_person_back", "third_person_front"), "third_person_back", fallbackLabel = "Target Perspective")
            )
        ),
        ModDefinition(
            id = "gyro",
            category = ModCategory.CONTROLS,
            settings = listOf(
                Choice("input_source", listOf("phone", "controller"), "phone", fallbackLabel = "Input Source"),
                FloatSlider("sensitivity", 1.0f, 0.1f, 5.0f, 0.1f, fallbackLabel = "Sensitivity"),
                FloatSlider("vertical_ratio", 0.8f, 0.1f, 2.0f, 0.05f, fallbackLabel = "Vertical Ratio"),
                Toggle("dynamic_sensitivity", false, fallbackLabel = "Dynamic Sensitivity")
            )
        ),
        ModDefinition(
            id = "haptics",
            category = ModCategory.CONTROLS,
            settings = listOf(
                Toggle("vibrate_on_attack", true, fallbackLabel = "On Attack"),
                Toggle("vibrate_while_breaking_blocks", false, fallbackLabel = "While Breaking Blocks"),
                Toggle("vibrate_while_charging_bow", true, fallbackLabel = "While Charging Bow"),
                Toggle("vibrate_on_damage", true, fallbackLabel = "On Damage"),
                Toggle("vibrate_on_low_health", true, fallbackLabel = "On Low Health")
            )
        ),
        ModDefinition(
            id = "touch_controls_unlocker",
            category = ModCategory.CONTROLS,
            settings = listOf(
                Toggle("unlock_top_zone", true, fallbackLabel = "Unlock Top Zone"),
                Toggle("unlock_opacity", true, fallbackLabel = "Unlock Opacity"),
                Toggle("unlock_size", true, fallbackLabel = "Unlock Size")
            )
        ),
        ModDefinition(
            id = "invert_hotbar",
            category = ModCategory.CONTROLS
        ),
        ModDefinition(
            id = "quick_item_move",
            category = ModCategory.CONTROLS
        ),
        ModDefinition(
            id = "fast_inventory",
            category = ModCategory.CONTROLS,
            settings = listOf(
                IntSlider("ping_threshold", 80, 0, 300, "ms", fallbackLabel = "Ping Threshold")
            )
        ),
        ModDefinition(
            id = "quick_hide_hud",
            category = ModCategory.CONTROLS,
            settings = listOf(
                Toggle("hold", false, fallbackLabel = "Hold Key"),
                Toggle("hide_hand", true, fallbackLabel = "Hide Hand"),
                Toggle("hide_outline", true, fallbackLabel = "Hide Outline")
            )
        ),

        // --- World Mods ---
        ModDefinition(
            id = "chunk_borders",
            category = ModCategory.WORLD
        ),
        ModDefinition(
            id = "light_overlay",
            category = ModCategory.WORLD,
            settings = listOf(
                IntSlider("distance", 16, 4, 48, " blocks", fallbackLabel = "Render Distance")
            )
        ),
        ModDefinition(
            id = "slime_chunk_overlay",
            category = ModCategory.WORLD,
            settings = listOf(
                IntSlider("render_radius", 4, 1, 12, " chunks", fallbackLabel = "Render Radius"),
                IntSlider("overlay_bottom", 0, -64, 64, "", fallbackLabel = "Bottom Y"),
                IntSlider("overlay_height", 40, 1, 128, "", fallbackLabel = "Height")
            )
        ),
        ModDefinition(
            id = "waypoints",
            category = ModCategory.WORLD,
            settings = listOf(
                Toggle("add_death_waypoint", true, fallbackLabel = "Add Death Waypoint"),
                Toggle("remove_death_waypoints_on_leave", false, fallbackLabel = "Clear Death Waypoints on Leave")
            )
        ),

        // --- Utility & Server Mods ---
        ModDefinition(
            id = "no_disconnect",
            category = ModCategory.UTILITY
        ),
        ModDefinition(
            id = "command_shortcuts",
            category = ModCategory.UTILITY,
            settings = listOf(
                Text("alias", "/l", fallbackLabel = "Alias"),
                Text("replacement", "/lobby", fallbackLabel = "Replacement")
            )
        ),
        ModDefinition(
            id = "command_hotkey",
            category = ModCategory.UTILITY,
            settings = listOf(
                Text("command", "/hub", fallbackLabel = "Command"),
                Toggle("atlas_command", false, fallbackLabel = "Atlas Command")
            )
        ),
        ModDefinition(
            id = "text_hotkey",
            category = ModCategory.UTILITY,
            settings = listOf(
                Text("hotkeys", "gg", fallbackLabel = "Chat Text")
            )
        ),
        ModDefinition(
            id = "auto_gg",
            category = ModCategory.UTILITY,
            settings = listOf(
                Text("text", "gg", fallbackLabel = "Message")
            )
        ),
        ModDefinition(
            id = "auto_requeue",
            category = ModCategory.UTILITY,
            settings = listOf(
                Toggle("on_elimination", true, fallbackLabel = "On Elimination"),
                FloatSlider("delay", 1.5f, 0f, 10f, 0.5f, "s", fallbackLabel = "Delay")
            )
        ),
        ModDefinition(
            id = "nickname",
            category = ModCategory.UTILITY,
            settings = listOf(
                Text("nickname", "", fallbackLabel = "Custom Nickname")
            )
        ),
        ModDefinition(
            id = "shulker_preview",
            category = ModCategory.UTILITY
        )
    )

    val byId: Map<String, ModDefinition> = allMods.associateBy { it.id }
}
