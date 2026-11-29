@file:Suppress("UNUSED_PARAMETER")

package com.tunport.vpn.analytics

/** Inert product-event installation; no event is queued or sent by the boundary tests. */
internal object ClientEvents {
    fun install(application: Any, queue: () -> Any?) {}
}
