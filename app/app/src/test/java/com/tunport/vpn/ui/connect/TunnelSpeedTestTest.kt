package com.tunport.vpn.ui.connect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The speed test's arithmetic, pure and exact (custom build): the mbps the
 * bytes and the wall clock give, the labels the result card reads, and the
 * usefulness bound that tells a measurement from a failure.
 */
class TunnelSpeedTestTest {

    @Test
    fun theSpeedIsTheBytesOverTheClock() {
        // 1,000,000 bytes in exactly one second is 8 Mbps
        assertEquals(8.0, SpeedTestMath.mbps(bytes = 1_000_000L, elapsedMillis = 1_000L), 0.0001)
        // 3,000,000 bytes in 2 s: 24 megabits over 2 s = 12 Mbps
        assertEquals(12.0, SpeedTestMath.mbps(3_000_000L, 2_000L), 0.0001)
        // the same bytes in half the time read twice the speed
        assertEquals(
            SpeedTestMath.mbps(1_000_000L, 500L),
            SpeedTestMath.mbps(1_000_000L, 1_000L) * 2,
            0.001,
        )
    }

    @Test
    fun nothingMeasuredReadsZero() {
        assertEquals(0.0, SpeedTestMath.mbps(0L, 1_000L), 0.0)
        assertEquals(0.0, SpeedTestMath.mbps(1_000_000L, 0L), 0.0)
    }

    @Test
    fun theBudgetsBoundTheBurst() {
        // the data budget: at most 12 MB
        assertEquals(12L * 1024 * 1024, SpeedTestMath.MAX_BYTES)
        // the time budget: at most 8 s
        assertEquals(8_000L, SpeedTestMath.MAX_MILLIS)
    }

    @Test
    fun aBurstThatCarriedNothingIsNotAMeasurement() {
        assertFalse(SpeedTestMath.isUseful(0L))
        assertFalse(SpeedTestMath.isUseful(64L * 1024))
        assertTrue(SpeedTestMath.isUseful(SpeedTestMath.MIN_USEFUL_BYTES))
        assertTrue(SpeedTestMath.isUseful(SpeedTestMath.MAX_BYTES))
    }

    @Test
    fun theLabelsReadCleanly() {
        // one decimal under a hundred, a whole number above
        assertEquals("24.5 Mbps", SpeedTestMath.mbpsLabel(24.53))
        assertEquals("137 Mbps", SpeedTestMath.mbpsLabel(137.2))
        // the detail line: megabytes and seconds, one decimal each
        assertEquals("4.0 MB", SpeedTestMath.megabytesLabel(4L * 1024 * 1024))
        assertEquals("6.3 s", SpeedTestMath.secondsLabel(6_340L))
    }
}
