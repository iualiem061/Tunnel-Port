package com.tunport.vpn.ui.components.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.ButtonStyle
import com.tunport.vpn.ui.components.URButton

import com.tunport.vpn.ui.theme.TunPortTheme
import com.tunport.vpn.ui.theme.Black
import com.tunport.vpn.ui.theme.Yellow

/**
 * The ink of the words on the fixed pale-yellow card: the card never changes
 * with the theme, so its ink is the fixed near-black the dark palette's page
 * ground always was — proper contrast on the light palette too (custom
 * build).
 */
private val YellowCardInk = Black

@Composable
fun OnboardingOverlay() {

    val context = LocalContext.current
    val backgroundBitmap: ImageBitmap = remember { ImageBitmap.imageResource(context.resources, R.drawable.overlay_plan_upgraded_bg) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawImage(
                    image = backgroundBitmap,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                )
            }
    ) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {

            OverlayContent(
                backgroundColor = Yellow,
            ) {
                Text(
                    stringResource(id = R.string.nicely_done),
                    style = MaterialTheme.typography.headlineMedium,
                    color = YellowCardInk
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(id = R.string.step_in),
                    style = MaterialTheme.typography.headlineLarge,
                    color = YellowCardInk
                )

                Spacer(modifier = Modifier.height(128.dp))

                URButton(
                    onClick = {
                        // todo - login
                        // todo - animate out
                    },
                    style = ButtonStyle.OUTLINE,
                    borderColor = YellowCardInk
                ) { buttonTextStyle ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            stringResource(id = R.string.enter),
                            style = buttonTextStyle,
                            color = YellowCardInk
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun OnboardingOverlayPreview() {
    TunPortTheme {
        OnboardingOverlay()
    }
}

@Preview(
    name = "Landscape Preview",
    device = "spec:width=1920dp,height=1080dp,dpi=480"
)
@Composable
private fun OnboardingOverlayLandscapePreview() {
    TunPortTheme {
        OnboardingOverlay()
    }
}