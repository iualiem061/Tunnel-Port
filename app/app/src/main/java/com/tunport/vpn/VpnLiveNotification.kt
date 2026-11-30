package com.tunport.vpn

/**
 * The live part of the VPN notification (MainService's foreground
 * notification): the tunnel's real upload and download speeds, the session's
 * transferred totals and its duration, read from the sdk's packet counters
 * ([com.bringyour.sdk.DeviceLocal.getPacketStats], remote is traffic the
 * tunnel egressed to providers) and refreshed by [VpnLiveStatsTracker].
 *
 * Pure text and decisions, so they are unit tested (VpnLiveNotificationTest):
 * the service only wraps these in the builder.
 *
 * Every line the speeds appear in is wrapped in left-to-right isolates
 * ([ltrIsolate]): the numbers and the unit are Latin, and a Persian
 * notification must not let the bidi algorithm reorder "1.4 MB/s" into
 * "/s1.4 MB".
 */
internal data class VpnLiveTunnelStats(
    /** Bytes per second received through the tunnel (download). */
    val downBps: Long,
    /** Bytes per second sent through the tunnel (upload). */
    val upBps: Long,
    /** Bytes received through the tunnel this session. */
    val totalDownBytes: Long,
    /** Bytes sent through the tunnel this session. */
    val totalUpBytes: Long,
) {
    companion object {
        val Empty = VpnLiveTunnelStats(0, 0, 0, 0)
    }
}

/**
 * Wraps [text] in Unicode left-to-right isolates, so a mixed line keeps its
 * Latin order inside an RTL notification (Persian) and its RTL order inside
 * an LTR one. LRI/PDI are ignored by renderers that predate them.
 */
internal fun ltrIsolate(text: String): String = "\u2066$text\u2069"

/**
 * The byte count as the notification prints it: one decimal under a thousand,
 * none at and above, binary units (KiB, MiB, GiB) spelled without the "i" the
 * status bar has no room for. Plain B/s up to a KiB, so an idle tunnel reads
 * "0 B/s", not "0.0 KB/s".
 */
internal fun formatLiveBytes(bytes: Long): String {
    if (bytes < 0) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kib = bytes / 1024.0
    if (kib < 1024.0) return if (kib < 100.0) "%.1f KB".format(kib) else "${kib.toInt()} KB"
    val mib = kib / 1024.0
    if (mib < 1024.0) return if (mib < 100.0) "%.1f MB".format(mib) else "${mib.toInt()} MB"
    val gib = mib / 1024.0
    return if (gib < 100.0) "%.1f GB".format(gib) else "${gib.toInt()} GB"
}

/** The rate as the notification prints it: [formatLiveBytes] per second. */
internal fun formatLiveRate(bytesPerSecond: Long): String = formatLiveBytes(bytesPerSecond) + "/s"

/**
 * The Live Updates chip (the status-bar pill, the Dynamic Island on Android
 * 16): the download speed alone, the one number a glance wants. Latin digits
 * and a Latin unit, isolated so the Persian interface keeps their order.
 * (The session's duration is the chronometer the platform draws beside the
 * speeds; it ticks with no re-post.)
 */
internal fun liveUpdateChipText(stats: VpnLiveTunnelStats): String =
    ltrIsolate("↓ ${formatLiveRate(stats.downBps)}")

/** "↓ 1.4 MB/s · ↑ 300 KB/s", the connected notification's text line. */
internal fun liveUpdateSpeedsLine(stats: VpnLiveTunnelStats): String =
    ltrIsolate("↓ ${formatLiveRate(stats.downBps)} · ↑ ${formatLiveRate(stats.upBps)}")

/** "↓ 12.3 MB · ↑ 4.5 MB", the expanded notification's totals line. */
internal fun liveUpdateTotalsLine(stats: VpnLiveTunnelStats): String =
    ltrIsolate("↓ ${formatLiveBytes(stats.totalDownBytes)} · ↑ ${formatLiveBytes(stats.totalUpBytes)}")

/**
 * The key the tracker decides a notification update by: the rates and the
 * totals it would show, so an unchanged reading never re-posts the
 * notification (the shade redraws on every post; the duration is not in the
 * key -- the chronometer the system draws ticks by itself, and the rates are
 * whole units so a steady tunnel stops refreshing).
 */
internal fun liveUpdateNotificationKey(stats: VpnLiveTunnelStats): String = listOf(
    formatLiveRate(stats.downBps),
    formatLiveRate(stats.upBps),
    formatLiveBytes(stats.totalDownBytes),
    formatLiveBytes(stats.totalUpBytes),
).joinToString("|")

/**
 * Where the connecting notification's progress bar stands (0 to
 * [CONNECTING_STAGE_COUNT]): the sdk's own connection stages, each a segment
 * of the ProgressStyle -- a connection asked for, the TUN the device holds,
 * the providers the window has added, and the window satisfied. The completed
 * count is what the bar fills; [CONNECTING_STAGE_COUNT] itself is connected,
 * which swaps the bar for the speeds.
 */
internal fun connectingStageProgress(
    connectRequested: Boolean,
    tunnelStarted: Boolean,
    providerCount: Int,
    minSatisfied: Boolean,
): Int {
    if (!connectRequested) return 0
    var stage = 0
    // the TUN the device holds (the interface the packets would ride)
    if (tunnelStarted) stage += 1
    // the window's providers (an exit the traffic would leave through)
    if (0 < providerCount) stage += 1
    // the window satisfied (enough providers to carry the session)
    if (minSatisfied) stage += 1
    return stage
}

/** The segments the connecting notification's ProgressStyle divides into. */
internal const val CONNECTING_STAGE_COUNT = 4

/** The ProgressStyle's full scale; four segments of [CONNECTING_SEGMENT_PROGRESS]. */
internal const val CONNECTING_SEGMENT_PROGRESS = 25
