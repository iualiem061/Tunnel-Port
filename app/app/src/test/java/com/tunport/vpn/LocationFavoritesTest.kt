package com.tunport.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pinned locations (LocationFavorites.kt): the pinning filter and the key
 * a country is pinned by. Pure, so no device and no storage.
 */
class LocationFavoritesTest {

    @Test
    fun `the pin key is the iso code uppercased and trimmed`() {
        assertEquals("DE", LocationFavorites.favoriteKey("de"))
        assertEquals("DE", LocationFavorites.favoriteKey(" de "))
        assertEquals("", LocationFavorites.favoriteKey("   "))
    }

    @Test
    fun `nothing pinned keeps the section empty however long the list is`() {
        assertTrue(
            LocationFavorites.pinnedLocations(
                listOf("de", "nl", "fi"),
                emptySet(),
            ) { it }.isEmpty(),
        )
    }

    @Test
    fun `a pinned country is kept, in the list's own order`() {
        assertEquals(
            listOf("nl", "fi"),
            LocationFavorites.pinnedLocations(
                listOf("de", "nl", "us", "fi"),
                setOf("FI", "NL"),
            ) { it },
        )
    }

    @Test
    fun `the code matches case-insensitively and blanks never match`() {
        assertEquals(
            listOf("de"),
            LocationFavorites.pinnedLocations(
                listOf("de", "  ", null),
                setOf("DE"),
            ) { it },
        )
    }

    @Test
    fun `a country the network no longer lists simply drops away`() {
        assertTrue(
            LocationFavorites.pinnedLocations(
                listOf("us"),
                setOf("DE"),
            ) { it }.isEmpty(),
        )
    }
}
