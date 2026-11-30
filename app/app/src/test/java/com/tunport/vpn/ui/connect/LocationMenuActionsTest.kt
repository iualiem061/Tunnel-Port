package com.tunport.vpn.ui.connect

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A location row's context menu (LocationsList.kt): only the connect screen's
 * own actions, Connect as a click on the row does, and Disconnect on the
 * location the connection is on. A country row adds its pin action.
 */
class LocationMenuActionsTest {

    @Test
    fun aRowOffersConnect() {
        assertEquals(
            listOf(LocationMenuAction.Connect),
            locationMenuActions(selected = false, connectRequested = false),
        )
        // connected elsewhere: Connect moves the connection here
        assertEquals(
            listOf(LocationMenuAction.Connect),
            locationMenuActions(selected = false, connectRequested = true),
        )
        // the chosen location while disconnected
        assertEquals(
            listOf(LocationMenuAction.Connect),
            locationMenuActions(selected = true, connectRequested = false),
        )
    }

    @Test
    fun theLocationTheConnectionIsOnOffersDisconnect() {
        assertEquals(
            listOf(LocationMenuAction.Disconnect),
            locationMenuActions(selected = true, connectRequested = true),
        )
    }

    @Test
    fun aRowThatCannotBePinnedKeepsNoPinAction() {
        assertEquals(
            listOf(LocationMenuAction.Connect),
            locationMenuActions(
                selected = false,
                connectRequested = false,
                pinState = LocationPinState.UNSUPPORTED,
            ),
        )
        assertEquals(
            listOf(LocationMenuAction.Disconnect),
            locationMenuActions(
                selected = true,
                connectRequested = true,
                pinState = LocationPinState.UNSUPPORTED,
            ),
        )
    }

    @Test
    fun anUnpinnedCountryOffersPinAfterConnect() {
        assertEquals(
            listOf(LocationMenuAction.Connect, LocationMenuAction.Pin),
            locationMenuActions(
                selected = false,
                connectRequested = false,
                pinState = LocationPinState.UNPINNED,
            ),
        )
    }

    @Test
    fun aPinnedCountryOffersUnpinAfterDisconnect() {
        assertEquals(
            listOf(LocationMenuAction.Disconnect, LocationMenuAction.Unpin),
            locationMenuActions(
                selected = true,
                connectRequested = true,
                pinState = LocationPinState.PINNED,
            ),
        )
    }
}
