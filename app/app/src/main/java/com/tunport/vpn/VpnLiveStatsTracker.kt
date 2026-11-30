package com.tunport.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.Sub

/**
 * Folds the sdk's cumulative packet counters into the live rates and session
 * totals the notification shows: the sdk's own rate-limited
 * [DeviceLocal.addPacketStatsChangeListener] drives it (the same feed the
 * dashboard widgets read), so it adds no polling of its own, and each sample
 * only reads two longs.
 *
 * Battery (the notification must not keep the phone awake):
 * - the notification re-post is skipped entirely while the screen is off --
 *   the shade is not visible, so refreshing it buys nothing; a SCREEN_ON
 *   broadcast takes one fresh sample at wake,
 * - a sample whose text would not change does not re-post either
 *   ([liveUpdateNotificationKey]: a steady tunnel stops refreshing),
 * - at most one post per second,
 * - no wakelocks, no jobs, no timers: the sdk's listener thread and the main
 *   looper do all the work, and a detached tracker leaves nothing scheduled.
 *
 * Main thread only (its state is read by the notification builder there).
 */
internal class VpnLiveStatsTracker(
    context: Context,
    private val handler: Handler,
    /** Called on the main thread when the notification's live text changed. */
    private val onLiveChanged: () -> Unit,
) {
    companion object {
        /**
         * The window the rates are measured over: two seconds of samples make
         * one reading, so a single packet burst does not swing the number and
         * an idle second does not zero it.
         */
        private const val RATE_WINDOW_MILLIS = 2_000L

        /** At most one notification post per second while the screen is on. */
        private const val NOTIFY_INTERVAL_MILLIS = 1_000L
    }

    private val appContext = context.applicationContext
    private val powerManager by lazy(LazyThreadSafetyMode.NONE) {
        appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    }

    private var device: DeviceLocal? = null
    private var statsSub: Sub? = null

    /** The snapshot the notification builder reads. */
    var stats: VpnLiveTunnelStats = VpnLiveTunnelStats.Empty
        private set

    /** The wall clock the connected notification's chronometer starts at. */
    var connectedAtWallMillis: Long = 0
        private set

    /** The key the last notification post was decided by. */
    private var lastNotifiedKey: String? = null
    private var lastNotifiedAt: Long = 0

    // the rate window: the cumulative counters and the clock at its start
    private var windowStarted = false
    private var windowIngressAtStart = 0L
    private var windowEgressAtStart = 0L
    private var windowStartElapsed = 0L

    // the session: the cumulative counters where its totals begin
    private var sessionStarted = false
    private var sessionIngress = 0L
    private var sessionEgress = 0L

    private var screenReceiver: BroadcastReceiver? = null

    /**
     * The connection the notification says is up: starts the session clock
     * and its totals at the counters it holds, and clears them when it ends.
     * The notification builder's presentation decides when this is called.
     */
    fun setConnected(connectedNow: Boolean) {
        if (connectedNow) {
            if (connectedAtWallMillis == 0L) {
                connectedAtWallMillis = System.currentTimeMillis()
                // a fresh session: its totals start at the counters the
                // window holds, or at the next sample when none arrived yet
                sessionStarted = windowStarted
                sessionIngress = windowIngressAtStart
                sessionEgress = windowEgressAtStart
                lastNotifiedKey = null
            }
        } else if (connectedAtWallMillis != 0L) {
            connectedAtWallMillis = 0L
            stats = VpnLiveTunnelStats.Empty
            lastNotifiedKey = null
        }
    }

    /** Follows the bound device; null only detaches. */
    fun attach(next: DeviceLocal?) {
        // the same device again (a reconcile rebinds every listener it holds):
        // keep the session's clock, totals and rate window -- a network switch
        // mid-session must not restart the connected duration
        if (device === next) return
        detach()
        device = next ?: return
        // the counters the samples that follow are deltas over
        next.packetStats?.let { recordCumulative(it.remoteIngressByteCount, it.remoteEgressByteCount) }
        statsSub = next.addPacketStatsChangeListener { packetStats ->
            if (packetStats == null) return@addPacketStatsChangeListener
            val ingress = packetStats.remoteIngressByteCount
            val egress = packetStats.remoteEgressByteCount
            handler.post {
                if (device !== next) return@post
                recordCumulative(ingress, egress)
            }
        }
        watchScreen()
    }

    /** Detaches from the device and drops every listener and receiver. */
    fun detach() {
        statsSub?.close()
        statsSub = null
        device = null
        unwatchScreen()
        stats = VpnLiveTunnelStats.Empty
        windowStarted = false
        sessionStarted = false
        lastNotifiedKey = null
    }

    /**
     * One cumulative reading: opens the rate window at the first sample,
     * closes and reopens it every [RATE_WINDOW_MILLIS] (the rates are the
     * window's bytes over its time), carries the session totals from where
     * the session began, and re-posts the notification only while the screen
     * is on, at most once a second, and only when its text would change.
     */
    private fun recordCumulative(ingress: Long, egress: Long) {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (!windowStarted) {
            windowStarted = true
            windowIngressAtStart = ingress
            windowEgressAtStart = egress
            windowStartElapsed = nowElapsed
        }
        // a counter that went backwards is a restarted sdk session: the
        // window and the session totals start over at the new counters
        if (ingress < windowIngressAtStart || egress < windowEgressAtStart) {
            windowIngressAtStart = ingress
            windowEgressAtStart = egress
            windowStartElapsed = nowElapsed
            if (sessionStarted) {
                sessionIngress = ingress
                sessionEgress = egress
            }
        }
        if (!sessionStarted) {
            // the session began between samples: its totals start here
            sessionStarted = true
            sessionIngress = ingress
            sessionEgress = egress
        }

        val spanMillis = (nowElapsed - windowStartElapsed).coerceAtLeast(1L)
        val downBps: Long
        val upBps: Long
        if (RATE_WINDOW_MILLIS <= spanMillis) {
            val windowDown = (ingress - windowIngressAtStart).coerceAtLeast(0)
            val windowUp = (egress - windowEgressAtStart).coerceAtLeast(0)
            downBps = windowDown * 1000L / spanMillis
            upBps = windowUp * 1000L / spanMillis
            // the next window starts at this sample
            windowIngressAtStart = ingress
            windowEgressAtStart = egress
            windowStartElapsed = nowElapsed
        } else {
            // inside the window: the rates keep their last reading
            downBps = stats.downBps
            upBps = stats.upBps
        }

        val totalDown = (ingress - sessionIngress).coerceAtLeast(0)
        val totalUp = (egress - sessionEgress).coerceAtLeast(0)
        val next = VpnLiveTunnelStats(downBps, upBps, totalDown, totalUp)
        if (next == stats) return
        stats = next

        val interactive = runCatching { powerManager.isInteractive }.getOrDefault(true)
        if (!interactive) return
        val nowWall = System.currentTimeMillis()
        val key = liveUpdateNotificationKey(next)
        if (key == lastNotifiedKey) return
        if (lastNotifiedKey != null && nowWall - lastNotifiedAt < NOTIFY_INTERVAL_MILLIS) return
        lastNotifiedKey = key
        lastNotifiedAt = nowWall
        onLiveChanged()
    }

    /**
     * A SCREEN_ON broadcast takes one fresh sample: the shade was not visible
     * while the screen was off, so its notification kept the last reading and
     * must catch up at wake.
     */
    private fun watchScreen() {
        if (screenReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                device?.packetStats?.let {
                    recordCumulative(it.remoteIngressByteCount, it.remoteEgressByteCount)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onSuccess { screenReceiver = receiver }
    }

    private fun unwatchScreen() {
        screenReceiver?.let { runCatching { appContext.unregisterReceiver(it) } }
        screenReceiver = null
    }
}
