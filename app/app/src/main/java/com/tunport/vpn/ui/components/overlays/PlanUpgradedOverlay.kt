package com.tunport.vpn.ui.components.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.ButtonStyle
import com.tunport.vpn.ui.components.PlanAccountNameLine
import com.tunport.vpn.ui.components.URButton

import com.tunport.vpn.ui.theme.Green100
import com.tunport.vpn.ui.theme.TunPortTheme
import com.tunport.vpn.ui.theme.Black

/** the fixed ink of the fixed-color card: near-black on either palette (custom build) */
private val CardInk = Black

/**
 * Post-purchase overlay.
 *
 * This used to assert "You're premium." the instant the store or the payment sheet
 * reported success -- before acknowledgement, before any server confirmation. A lost
 * webhook meant the user was congratulated for a plan they never received.
 *
 * Now the overlay only claims what is actually known:
 *  - `confirmed = false` (server has not reported `currentSubscription` yet): the
 *    payment was received and confirmation is in progress. The confirmation poll runs
 *    behind this; when the server confirms, recomposition flips the copy to premium.
 *  - `confirmed = true`: the server says the subscription is active -- celebrate.
 *
 * Under either headline, the account the purchase is on (PlanAccountNameLine,
 * support inbox 6546), so a customer with several accounts sees which one paid.
 */
@Composable
fun PlanUpgradedOverlay(
    confirmed: Boolean,
    onDismiss: () -> Unit,
    // the account the plan is on (Sdk.planAccountName); empty shows none
    planAccountName: String = "",
) {
    OverlayBackground(
        onDismiss = onDismiss,
        bgImageResourceId = R.drawable.overlay_plan_upgraded_bg
    ) {
        OverlayContent(
            backgroundColor = Green100,
        ) {
            if (confirmed) {
                Text(
                    stringResource(id = R.string.you_re_premium),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardInk
                )
                PlanAccountNameLine(
                    name = planAccountName,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = CardInk,
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(id = R.string.thanks_for_building_the_new_internet_with_us),
                    style = MaterialTheme.typography.headlineLarge,
                    color = CardInk
                )
            } else {
                Text(
                    stringResource(id = R.string.payment_received_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardInk
                )
                PlanAccountNameLine(
                    name = planAccountName,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = CardInk,
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(id = R.string.payment_confirmation_processing),
                    style = MaterialTheme.typography.headlineLarge,
                    color = CardInk
                )
            }

            Spacer(modifier = Modifier.height(128.dp))

            URButton(
                onClick = {
                    onDismiss()
                },
                style = ButtonStyle.OUTLINE,
                borderColor = CardInk
            ) { buttonTextStyle ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        stringResource(id = R.string.close),
                        style = buttonTextStyle,
                        color = CardInk
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PlanUpgradedOverlayPreview() {
    TunPortTheme {
        PlanUpgradedOverlay(
            confirmed = true,
            onDismiss = {}
        )
    }
}

@Preview
@Composable
private fun PlanUpgradedOverlayUnconfirmedPreview() {
    TunPortTheme {
        PlanUpgradedOverlay(
            confirmed = false,
            onDismiss = {}
        )
    }
}
