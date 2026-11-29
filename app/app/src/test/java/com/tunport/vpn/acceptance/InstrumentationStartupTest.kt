package com.tunport.vpn.acceptance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ExtenderNetworkClientOffRunner's choice: which runs keep the app's live startup. */
class InstrumentationStartupTest {
    @Test
    fun aRunWithoutArgumentsStartsWithTheExtenderClientOff() {
        assertFalse(keepsLiveStartup { null })
    }

    @Test
    fun aRunWithOtherArgumentsStartsWithTheExtenderClientOff() {
        val arguments = mapOf(
            "class" to "com.tunport.vpn.ui.wallet.BittensorProofSheetsTest",
            "repeat" to "2",
        )
        assertFalse(keepsLiveStartup(arguments::get))
    }

    @Test
    fun anAcceptanceRunKeepsTheLiveStartup() {
        // as the harness launches MainAcceptanceTest
        val arguments = mapOf(
            "class" to "com.tunport.vpn.acceptance.EgressProbeRequestTest,com.tunport.vpn.acceptance.MainAcceptanceTest",
            "acceptanceBuildId" to "fixture-build",
            "repeat" to "1",
        )
        assertTrue(keepsLiveStartup(arguments::get))
    }

    @Test
    fun theStartupMemoryDiagnosticKeepsTheLiveStartup() {
        // AndroidMemoryStartupTest opts in by the argument's presence alone
        assertTrue(keepsLiveStartup(mapOf("urnetworkMemoryStartupCheck" to "")::get))
    }

    @Test
    fun theLiveArgumentsAreTheTwoOptIns() {
        assertEquals(listOf("acceptanceBuildId", "urnetworkMemoryStartupCheck"), LIVE_STARTUP_ARGUMENTS)
    }
}
