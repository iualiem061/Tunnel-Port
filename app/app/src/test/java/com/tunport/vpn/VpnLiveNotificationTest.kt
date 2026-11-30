package com.tunport.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The live notification's words and numbers (VpnLiveNotification.kt): the
 * rates, the totals, the chip and the dedupe key, and the connecting
 * progress. Pure, so no device and no sdk.
 */
class VpnLiveNotificationTest {

    @Test
    fun `bytes read binary units with one decimal under a thousand`() {
        assertEquals("0 B", formatLiveBytes(0))
        assertEquals("999 B", formatLiveBytes(999))
        assertEquals("1.0 KB", formatLiveBytes(1024))
        assertEquals("1.4 KB", formatLiveBytes(1400))
        assertEquals("99.0 KB", formatLiveBytes(101_376))
        assertEquals("1.0 MB", formatLiveBytes(1_048_576))
        assertEquals("12.3 MB", formatLiveBytes(12_897_280))
        assertEquals("456 MB", formatLiveBytes(478_150_656))
        assertEquals("1.0 GB", formatLiveBytes(1_073_741_824))
        assertEquals("2.4 GB", formatLiveBytes(2_572_501_606))
        assertEquals("123 GB", formatLiveBytes(132_070_244_352))
        // a negative count is a broken reading, never printed as one
        assertEquals("0 B", formatLiveBytes(-1))
    }

    @Test
    fun `rates read bytes per second`() {
        assertEquals("0 B/s", formatLiveRate(0))
        assertEquals("1.4 MB/s", formatLiveRate(1_400_000))
        assertEquals("300 KB/s", formatLiveRate(307_200))
    }

    @Test
    fun `speeds, totals and the chip are left-to-right isolated`() {
        val stats = VpnLiveTunnelStats(
            downBps = 1_400_000,
            upBps = 307_200,
            totalDownBytes = 12_897_280,
            totalUpBytes = 4_403_200,
        )
        val speeds = liveUpdateSpeedsLine(stats)
        assertTrue(speeds.startsWith("\u2066"))
        assertTrue(speeds.endsWith("\u2069"))
        assertTrue(speeds.contains("↓ 1.4 MB/s"))
        assertTrue(speeds.contains("↑ 300 KB/s"))

        val totals = liveUpdateTotalsLine(stats)
        assertTrue(totals.startsWith("\u2066"))
        assertTrue(totals.contains("↓ 12.3 MB"))
        assertTrue(totals.contains("↑ 4.2 MB"))

        val chip = liveUpdateChipText(stats)
        // the Live Updates chip says the download speed alone
        assertTrue(chip.contains("↓ 1.4 MB/s"))
        assertTrue(!chip.contains("↑"))
    }

    @Test
    fun `the dedupe key folds the numbers the notification shows`() {
        val stats = VpnLiveTunnelStats(1_400_000, 307_200, 12_897_280, 4_403_200)
        val key = liveUpdateNotificationKey(stats)
        // the same reading gives the same key, so no re-post
        assertEquals(key, liveUpdateNotificationKey(stats))
        // a moved rate moves the key
        assertTrue(key != liveUpdateNotificationKey(stats.copy(downBps = 1_401_000)))
        // a moved total moves the key
        assertTrue(key != liveUpdateNotificationKey(stats.copy(totalUpBytes = 4_403_201)))
    }

    @Test
    fun `connecting progress fills one segment per satisfied stage`() {
        // nothing asked: no bar
        assertEquals(0, connectingStageProgress(
            connectRequested = false,
            tunnelStarted = true,
            providerCount = 3,
            minSatisfied = true,
        ))
        // a connection asked for, nothing built yet: the first segment's track
        assertEquals(0, connectingStageProgress(
            connectRequested = true,
            tunnelStarted = false,
            providerCount = 0,
            minSatisfied = false,
        ))
        // the TUN is up
        assertEquals(1, connectingStageProgress(
            connectRequested = true,
            tunnelStarted = true,
            providerCount = 0,
            minSatisfied = false,
        ))
        // providers have joined the window
        assertEquals(2, connectingStageProgress(
            connectRequested = true,
            tunnelStarted = true,
            providerCount = 3,
            minSatisfied = false,
        ))
        // the window is satisfied: connected swaps the bar for the speeds
        assertEquals(3, connectingStageProgress(
            connectRequested = true,
            tunnelStarted = true,
            providerCount = 3,
            minSatisfied = true,
        ))
        // a provider count below the window's minimum still counts as progress
        assertEquals(2, connectingStageProgress(
            connectRequested = true,
            tunnelStarted = true,
            providerCount = 1,
            minSatisfied = false,
        ))
    }

    @Test
    fun `empty stats print an idle reading`() {
        val speeds = liveUpdateSpeedsLine(VpnLiveTunnelStats.Empty)
        assertTrue(speeds.contains("↓ 0 B/s"))
        assertTrue(speeds.contains("↑ 0 B/s"))
        val totals = liveUpdateTotalsLine(VpnLiveTunnelStats.Empty)
        assertTrue(totals.contains("↓ 0 B"))
        assertTrue(totals.contains("↑ 0 B"))
    }

    @Test
    fun `the duration chip reads short and latin at every scale`() {
        // not connected: nothing to count
        assertEquals("0s", liveChipDurationText(0L, 1_000L))
        // under a minute: seconds
        assertEquals("45s", liveChipDurationText(0L, 45_000L))
        // a minute to an hour: minutes
        assertEquals("12m", liveChipDurationText(0L, 12 * 60_000L))
        // past an hour: hours and minutes; whole hours stay whole
        assertEquals("1h 23m", liveChipDurationText(0L, (3_600L + 23 * 60L) * 1_000L))
        assertEquals("2h", liveChipDurationText(0L, 2 * 3_600_000L))
        // a clock behind the start never reads negative
        assertEquals("0s", liveChipDurationText(10_000L, 0L))
    }

    @Test
    fun `the data chip folds down and up into one count`() {
        val stats = VpnLiveTunnelStats(
            downBps = 1_400_000,
            upBps = 307_200,
            totalDownBytes = 12_897_280,
            totalUpBytes = 1_048_576,
        )
        // 12.3 MB + 1.0 MB = 13.9 MB
        assertEquals(ltrIsolate("13.9 MB"), liveChipDataText(stats))
    }

    @Test
    fun `the chip reads what the user picked`() {
        val stats = VpnLiveTunnelStats(
            downBps = 1_400_000,
            upBps = 307_200,
            totalDownBytes = 12_897_280,
            totalUpBytes = 1_048_576,
        )
        val now = 100 * 60_000L
        // speed: the download rate alone
        assertEquals(liveUpdateChipText(stats), liveUpdateChipTextFor(LiveChipContent.SPEED, stats, 0L, now))
        // duration: the session's length
        assertEquals(ltrIsolate("1h 40m"), liveUpdateChipTextFor(LiveChipContent.DURATION, stats, 0L, now))
        // data: the transferred total
        assertEquals(liveChipDataText(stats), liveUpdateChipTextFor(LiveChipContent.DATA, stats, 0L, now))
    }
}
