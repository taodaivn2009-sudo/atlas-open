package com.atlasopen.client

import com.atlasopen.client.data.ModCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModCatalogTest {

    @Test
    fun all74ModsRegisteredWithUniqueIds() {
        assertEquals(74, ModCatalog.allMods.size)
        assertEquals(74, ModCatalog.byId.size)
    }

    @Test
    fun coreHudModsAreMarkedAsHud() {
        val requiredHud = listOf(
            "fps_display", "cps_display", "coordinates_display",
            "keystrokes", "armor_hud", "minimap", "clock"
        )
        for (id in requiredHud) {
            val def = ModCatalog.byId[id]
            assertTrue("Expected $id to exist and have HUD", def != null && def.hasHud)
        }
    }
}
