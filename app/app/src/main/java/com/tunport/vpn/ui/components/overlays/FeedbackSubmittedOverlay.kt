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

import com.tunport.vpn.ui.theme.Pink
import com.tunport.vpn.ui.theme.TunPortTheme
import com.tunport.vpn.ui.theme.Black

/** the fixed ink of the fixed-color card: near-black on either palette (custom build) */
private val CardInk = Black

@Composable
fun FeedbackSubmittedOverlay(
    onDismiss: () -> Unit
) {

    OverlayBackground(
        onDismiss = onDismiss,
        bgImageResourceId = R.drawable.overlay_feedback_bg
    ) {

        OverlayContent(
            backgroundColor = Pink,
        ) {
            Text(
                stringResource(id = R.string.feedback_submitted),
                style = MaterialTheme.typography.headlineMedium,
                color = CardInk
            )

            Text(
                stringResource(id = R.string.thanks_for_the_feedback),
                style = MaterialTheme.typography.headlineLarge,
                color = CardInk
            )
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
private fun FeedbackSubmittedOverlayPreview() {

    TunPortTheme {
        FeedbackSubmittedOverlay(
            onDismiss = {}
        )
    }

}

@Preview(
    name = "Landscape Preview",
    device = "spec:width=1920dp,height=1080dp,dpi=480"
)
@Composable
private fun FeedbackSubmittedOverlayLandscape() {

    TunPortTheme {
        FeedbackSubmittedOverlay(
            onDismiss = {}
        )
    }

}