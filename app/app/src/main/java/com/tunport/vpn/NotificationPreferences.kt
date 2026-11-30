package com.tunport.vpn

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What the live notification's chip reads (the status-bar pill, the Dynamic
 * Island on Android 16): the tunnel's download speed, how long the session
 * has been up, or the data it moved. Ported from ZedSecure's NotifChip,
 * on TunPort's own real numbers.
 */
enum class LiveChipContent {
    /** "↓ 1.4 MB/s" — the one number a glance wants */
    SPEED,
    /** "12m" / "1h 23m" — the session's duration */
    DURATION,
    /** "47 MB" — the session's transferred total, down and up together */
    DATA,
}

/**
 * The live notification's own choices, as the user picks them in Settings:
 * whether the connected notification carries the tunnel's live speeds, and
 * what the Live Updates chip reads. Stored exactly like the theme choice
 * (its own SharedPreferences, published as a flow), so MainService reads
 * them without a settings screen ever being open.
 *
 * Turning the live speeds off is the battery answer: the notification then
 * stays the plain status it always was -- no re-posts on readings, no
 * chronometer -- while the tunnel itself is untouched.
 */
object NotificationPreferences {

    private const val PREFS_NAME = "live_notification_prefs"
    private const val KEY_LIVE_SPEEDS = "live_speeds"
    private const val KEY_CHIP_CONTENT = "chip_content"

    private val _liveSpeeds = MutableStateFlow(true)
    val liveSpeeds: StateFlow<Boolean> = _liveSpeeds.asStateFlow()

    private val _chipContent = MutableStateFlow(LiveChipContent.SPEED)
    val chipContent: StateFlow<LiveChipContent> = _chipContent.asStateFlow()

    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        val prefs = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _liveSpeeds.value = prefs.getBoolean(KEY_LIVE_SPEEDS, true)
        _chipContent.value = prefs.getString(KEY_CHIP_CONTENT, null)
            ?.let { name -> LiveChipContent.entries.firstOrNull { it.name == name } }
            ?: LiveChipContent.SPEED
        loaded = true
    }

    /** Publishes and stores the live-speeds choice; the next notification build reads it. */
    fun setLiveSpeeds(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LIVE_SPEEDS, enabled)
            .apply()
        _liveSpeeds.value = enabled
    }

    /** Publishes and stores the chip's content choice. */
    fun setChipContent(context: Context, content: LiveChipContent) {
        ensureLoaded(context)
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CHIP_CONTENT, content.name)
            .apply()
        _chipContent.value = content
    }
}
