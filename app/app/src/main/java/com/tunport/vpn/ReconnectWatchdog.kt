package com.tunport.vpn

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.tunport.vpn.ui.connect.ConnectCommands
import com.tunport.vpn.ui.connect.SdkConnectDevice
import com.tunport.vpn.ui.connect.runOnDevice
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.Sub
import com.bringyour.sdk.WindowStatus

/**
 * The app-level watchdog against sudden disconnects (custom build).
 *
 * The sdk re-dials its transports on network and wake signals (the tunnel
 * recovery in MainApplication), but when the connect window itself gives out
 * — both of its outcome deadlines pass with no provider added, what the
 * connect screen reads as CONNECT_FAILED — nothing reconnected on its own:
 * the screen offered a Retry button and waited for the tap. A tunnel that
 * dies while the user asked for it stayed dead (owner report 2026-11-30:
 * "فیکس قطع ناگهانی").
 *
 * This watchdog watches the device the [DeviceManager] publishes, and while
 * the user wants to be connected (`connectEnabled`) it re-issues the connect
 * when the window reads failed — the same command the Retry button and the
 * quick connect surfaces run ([ConnectCommands.runOnDevice], the saved
 * location — a manually picked location and IP above all — else the best
 * available provider), on the app's serial connect queue.
 *
 * It backs off 1 s, 3 s, 6 s, 12 s, 30 s and then every 60 s, so a network
 * that keeps failing is not hammered; the backoff starts over the moment the
 * window is healthy again (a provider added). A physical path returning
 * after there was none ([networkReturned]) reconnects at once, ladder
 * reset, instead of waiting out the step the failure was on. Everything
 * cancels and resets when the user disconnects, and a reconnect never
 * stacks on a command already queued or on one still pending. Main thread
 * only.
 */
internal class ReconnectWatchdog(
    private val deviceManager: DeviceManager,
    private val connectCommands: ConnectCommands,
    private val mainHandler: Handler = Handler(Looper.getMainLooper()),
    private val backoffMillis: LongArray = BACKOFF_MILLIS,
) {

    companion object {
        private const val TAG = "ReconnectWatchdog"

        /** The reconnect backoff ladder; the last step repeats while the connection is wanted. */
        internal val BACKOFF_MILLIS = longArrayOf(1_000L, 3_000L, 6_000L, 12_000L, 30_000L, 60_000L)
    }

    private var watchedDevice: DeviceLocal? = null
    private var windowStatusSub: Sub? = null
    private var connectChangeSub: Sub? = null

    private var pendingReconnect: Runnable? = null
    private var backoffIndex = 0

    /** Follows the device the manager publishes, for the life of the process. */
    fun start() {
        deviceManager.addDeviceChangeListener { device ->
            mainHandler.post { watch(device) }
        }
        // the device may already be attached when the watchdog starts
        mainHandler.post { watch(deviceManager.device) }
    }

    private fun watch(device: DeviceLocal?) {
        if (watchedDevice === device) {
            return
        }
        stopWatching()
        watchedDevice = device
        if (device == null) {
            return
        }
        windowStatusSub = device.addWindowStatusChangeListener { windowStatus ->
            mainHandler.post {
                if (watchedDevice === device) {
                    onWindowStatus(device, windowStatus)
                }
            }
        }
        connectChangeSub = device.addConnectChangeListener {
            mainHandler.post {
                if (watchedDevice === device && !device.connectEnabled) {
                    // the user's own disconnect: nothing is waiting and the
                    // next connect starts the ladder over
                    cancelPendingReconnect()
                    backoffIndex = 0
                }
            }
        }
        // the state as it stands right now, before any listener fires
        device.windowStatus?.let { onWindowStatus(device, it) }
    }

    private fun stopWatching() {
        windowStatusSub?.close()
        windowStatusSub = null
        connectChangeSub?.close()
        connectChangeSub = null
        cancelPendingReconnect()
        watchedDevice = null
    }

    /**
     * The window's answer: healthy (a provider added) resets the ladder and
     * cancels what waits; failed while the connection is wanted schedules the
     * reconnect, once, at the ladder's next step.
     */
    private fun onWindowStatus(device: DeviceLocal, windowStatus: WindowStatus) {
        if (!device.connectEnabled) {
            return
        }
        if (0 < windowStatus.providerStateAdded) {
            cancelPendingReconnect()
            backoffIndex = 0
            return
        }
        if (windowStatus.failed) {
            scheduleReconnect(device)
        }
    }

    private fun scheduleReconnect(device: DeviceLocal) {
        if (pendingReconnect != null) {
            return
        }
        // a command already made on this device is the user's own (or the
        // recovery's): let it run first
        if (connectCommands.pending(device) != null) {
            return
        }
        val delay = backoffMillis[backoffIndex.coerceAtMost(backoffMillis.size - 1)]
        val runnable = Runnable {
            pendingReconnect = null
            val current = watchedDevice ?: return@Runnable
            if (current !== device || !current.connectEnabled) {
                return@Runnable
            }
            if (connectCommands.pending(current) != null) {
                return@Runnable
            }
            Log.i(
                TAG,
                "[watchdog] the connect window failed while the connection is wanted: " +
                    "reconnecting (step ${backoffIndex + 1}, backoff ${delay}ms)",
            )
            connectCommands.runOnDevice(SdkConnectDevice(current), connect = true)
            backoffIndex += 1
        }
        pendingReconnect = runnable
        mainHandler.postDelayed(runnable, delay)
        Log.i(TAG, "[watchdog] the connect window failed; reconnect in ${delay}ms unless it recovers first")
    }

    /**
     * A physical network path returned after there was none (custom build):
     * while the connection is wanted and the connect window has given out,
     * the connect is re-issued at once -- the ladder resets, whatever step
     * the failure was waiting on -- so a tunnel that died while the phone was
     * offline comes back with the network, not on the backoff's clock. A
     * window that is healthy or still working is left to the sdk's own
     * transport recovery (restarting a connecting window on every network
     * flap would only delay it); the user's disconnect, a queued command or a
     * pending reconnect each leave everything as it stands. Main thread.
     */
    fun networkReturned() {
        if (android.os.Looper.myLooper() != mainHandler.looper) {
            mainHandler.post { networkReturned() }
            return
        }
        val device = watchedDevice ?: return
        if (!device.connectEnabled) {
            return
        }
        val window = device.windowStatus ?: return
        if (!window.failed) {
            // healthy, or still working towards its deadlines: the sdk's own
            // recovery re-dials its transports on this same signal
            return
        }
        if (connectCommands.pending(device.identity) != null) {
            return
        }
        cancelPendingReconnect()
        backoffIndex = 0
        Log.i(
            TAG,
            "[watchdog] a network path returned while the connection is wanted " +
                "and the window has failed: reconnecting now",
        )
        connectCommands.runOnDevice(SdkConnectDevice(device), connect = true)
        // a failure right after this starts the ladder from its first step
        backoffIndex = 1
    }

    private fun cancelPendingReconnect() {
        pendingReconnect?.let { mainHandler.removeCallbacks(it) }
        pendingReconnect = null
    }
}
