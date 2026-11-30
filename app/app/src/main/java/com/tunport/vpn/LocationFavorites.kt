package com.tunport.vpn

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The countries the user pinned in the locations list (custom build): a
 * right click or the context menu's Pin on a country row keeps it at the
 * top of the list in its own Pinned section, above the recommendations, so
 * the exits they actually use are always one tap away.
 *
 * Keyed by the country's ISO code -- the flag, the localized name and the
 * network's own ids all agree on it, and it survives a provider list
 * refresh. Stored like the theme choice (its own SharedPreferences,
 * published as a flow), so the list reads the pins without a view model
 * and a pin made on one screen re-renders the other the moment it lands.
 */
object LocationFavorites {

    private const val PREFS_NAME = "location_favorites_prefs"
    private const val KEY_COUNTRY_CODES = "country_codes"

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        val stored = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COUNTRY_CODES, null)
        _favorites.value = stored
            ?.split(',')
            ?.mapNotNull { code -> code.trim().uppercase().ifEmpty { null } }
            ?.toSet()
            ?: emptySet()
        loaded = true
    }

    /** Whether the country is pinned; a row with no country never is. Pure over the loaded state. */
    fun isFavorite(countryCode: String?): Boolean {
        if (countryCode == null) return false
        return _favorites.value.contains(favoriteKey(countryCode))
    }

    /** The key a country is pinned by: its ISO code, uppercased. Pure, for tests. */
    fun favoriteKey(countryCode: String): String = countryCode.trim().uppercase()

    /**
     * Pins or unpins the country and publishes it; the list re-renders the
     * Pinned section the moment the flow lands.
     */
    fun toggle(context: Context, countryCode: String) {
        ensureLoaded(context)
        val key = favoriteKey(countryCode)
        val next = _favorites.value.toMutableSet()
        if (!next.add(key)) {
            next.remove(key)
        }
        _favorites.value = next
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COUNTRY_CODES, next.joinToString(","))
            .apply()
    }

    /**
     * The countries the user pinned, in the order they pinned them, out of
     * the locations the network gave: a location whose country is not in the
     * list anymore simply drops away.
     */
    fun <T> pinnedOf(locations: List<T>, countryCodeOf: (T) -> String?): List<T> =
        pinnedLocations(locations, _favorites.value, countryCodeOf)

    /** The pinning filter itself, pure over the pinned set, for tests. */
    fun <T> pinnedLocations(
        locations: List<T>,
        pinned: Set<String>,
        countryCodeOf: (T) -> String?,
    ): List<T> {
        if (pinned.isEmpty()) return emptyList()
        return locations.filter { location ->
            val code = countryCodeOf(location)?.trim()?.uppercase()
            code != null && pinned.contains(code)
        }
    }
}
