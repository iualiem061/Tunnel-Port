package com.tunport.vpn.ui.components.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.ButtonStyle
import com.tunport.vpn.ui.components.URButton

import com.tunport.vpn.ui.theme.TunPortTheme
import com.tunport.vpn.ui.theme.Black
import com.tunport.vpn.ui.theme.Yellow

/** the fixed ink of the fixed pale-yellow card, either palette */
private val YellowCardInk = Black

/**
 * This overlay is deprecated
 * but we can reuse it in the future for something else
 */
@Composable
fun TransferSubmittedOverlay(
    onDismiss: () -> Unit
) {
    OverlayBackground(
        onDismiss = onDismiss,
        bgImageResourceId = R.drawable.overlay_transfer_submitted_bg
    ) {
        OverlayContent(
            backgroundColor = Yellow,
        ) {
            Text(
                stringResource(id = R.string.transfer_submitted),
                style = MaterialTheme.typography.headlineLarge,
                color = YellowCardInk
            )
    
            Spacer(modifier = Modifier.height(24.dp))
    
            Text(
                stringResource(id = R.string.transfer_submitted_details),
                style = MaterialTheme.typography.bodyLarge,
                color = YellowCardInk
            )

            Spacer(modifier = Modifier.height(128.dp))
    
            URButton(
                onClick = {
                    onDismiss()
                },
                style = ButtonStyle.OUTLINE,
                borderColor = YellowCardInk
            ) { buttonTextStyle ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        stringResource(id = R.string.close),
                        style = buttonTextStyle,
                        color = YellowCardInk
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun TransferSubmittedOverlayPreview() {
    TunPortTheme {
        TransferSubmittedOverlay(
            onDismiss = {}
        )
    }
}