package com.bringyour.network.ui.connect

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bringyour.network.R
import com.bringyour.network.ui.components.CircleImage
import com.bringyour.network.ui.components.ContextMenuBox
import com.bringyour.network.ui.components.ContextMenuItem
import com.bringyour.network.ui.components.RoundedFlag
import com.bringyour.network.ui.components.bouncyClick
import com.bringyour.network.ui.components.focusRing
import com.bringyour.network.ui.components.pressScale

import com.bringyour.network.ui.theme.BlueDark
import com.bringyour.network.ui.theme.BlueMedium
import com.bringyour.network.ui.theme.Green
import com.bringyour.network.ui.theme.Pink
import com.bringyour.network.ui.theme.Red400

import com.bringyour.network.ui.theme.Yellow
import com.bringyour.network.ui.theme.URNetworkTheme
import com.bringyour.network.ui.theme.AppTheme

@Composable()
fun ProviderRow(
    location: String,
    providerCount: Int? = null,
    imageResourceId: Int? = null,
    onClick: (Int) -> Unit,
    isSelected: Boolean = false,
    color: Color,
    onFocusChanged: () -> Unit = {},
    isStable: Boolean,
    isStrongPrivacy: Boolean,
    displayIcons: Boolean = true,
    // the image is a country flag: render it as the full flag in a rounded
    // rectangle at its true aspect ratio, instead of the colored circle
    rectFlag: Boolean = false,
    // what a right click or the context menu key offers on the row
    contextMenuItems: List<ContextMenuItem> = listOf(),
    // where the row's entrance and placement animations ride in on
    modifier: Modifier = Modifier,
    // the measured quality of the location, as the badge reads it (custom
    // build): a tier word in its color, riding beside the check icon
    qualityLabel: String? = null,
    qualityColor: Color = Color.Unspecified,
    // true while the location's check is away: the badge pulses
    qualityTesting: Boolean = false,
    // opens the country's city-and-IP picker (custom build); the row's own
    // click keeps connecting to the whole scope
    onPickCity: (() -> Unit)? = null,
    pickCityLabel: String = "",
) {

    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    ContextMenuBox(items = contextMenuItems) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(64.dp)
                .focusRing()
                // the click is the row's one focus stop, so Tab and the arrows
                // land where Enter and Space choose the location
                .onFocusChanged {
                    isFocused = it.isFocused
                    onFocusChanged()
                }
                .pointerHoverIcon(PointerIcon.Hand)
                .pressScale(interactionSource, scaleDown = 0.98f)
                .clickable(
                    interactionSource = interactionSource,
                ) {
                    onClick(1)
                }
                // the check mark at the end shows the selected row; screen readers hear it
                .semantics { if (isSelected) selected = true }
                .background(if (isFocused) BlueDark else Color.Transparent)
                .padding(horizontal = 16.dp)
            ,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp),
                ) {
                    if (rectFlag && imageResourceId != null) {
                        // the country's own flag, full art, true proportions
                        RoundedFlag(
                            imageResourceId = imageResourceId,
                            height = 28.dp,
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                    } else {
                        CircleImage(
                            size = 40.dp,
                            imageResourceId = imageResourceId,
                            backgroundColor = color,
                        )
                    }

                }

                Spacer(modifier = Modifier.width(16.dp))
                Column (
                    modifier = Modifier.height(40.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row {
                        Text(
                            location,
                            style = MaterialTheme.typography.bodyLarge,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .weight(1f)
                        )
                    }
                    if (providerCount != null && providerCount > 0) {
                        Row {
                            Text(
                                pluralStringResource(
                                    id = R.plurals.provider_count,
                                    count = providerCount,
                                    providerCount,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.textMuted
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                if (displayIcons) {

                    if (!isStable) {
                        Icon(
                            painter = painterResource(id = R.drawable.unstable),
                            contentDescription = stringResource(id = R.string.unstable_connection),
                            tint = Yellow,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    if (isStrongPrivacy) {
                        Icon(
                            painter = painterResource(id = R.drawable.privacy_glasses),
                            contentDescription = stringResource(id = R.string.strong_privacy_laws),
                            tint = Green,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                    }

                }

                if (qualityLabel != null || qualityTesting) {
                    LocationQualityBadge(
                        label = qualityLabel,
                        color = qualityColor,
                        testing = qualityTesting,
                    )

                    Spacer(modifier = Modifier.width(8.dp))
                }

                if (onPickCity != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(50))
                            .bouncyClick { onPickCity() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationCity,
                            contentDescription = pickCityLabel.ifBlank { null },
                            tint = BlueMedium,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                }

                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (isSelected) BlueMedium else AppTheme.bg
                )

            }

        }
    }
}

/**
 * The measured-quality pill of a location row (custom build): the tier word
 * the network's own speed-test rank put the location in — a colored dot and
 * the word on the tier's color — pulsing while the check is away.
 */
@Composable
fun LocationQualityBadge(
    label: String?,
    color: Color,
    testing: Boolean = false,
) {
    val dotColor = if (testing) Pink else color
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (testing) {
                val pulse = rememberInfiniteTransition(label = "qualityBadgePulse")
                val dotAlpha by pulse.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 650),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "qualityBadgeDotAlpha",
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Pink.copy(alpha = dotAlpha))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
            if (label != null) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = dotColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview
@Composable
private fun ProviderRowPreview() {
    URNetworkTheme {
        ProviderRow(
            location = "Switzerland",
            providerCount = 1520,
            onClick = {},
            color = Red400,
            isSelected = false,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowSelectedPreview() {
    URNetworkTheme {
        ProviderRow(
            location = "Switzerland",
            providerCount = 1520,
            onClick = {},
            isSelected = true,
            color = Red400,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowLongTextSelectedPreview() {
    URNetworkTheme {
        ProviderRow(
            location = "Strong Privacy Laws and Internet Freedom lorem ipsum",
            providerCount = 1520,
            onClick = {},
            isSelected = true,
            color = Red400,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowLongTextNoProvidersPreview() {
    URNetworkTheme {
        ProviderRow(
            location = "Best available provider",
            providerCount = 0,
            onClick = {},
            isSelected = true,
            color = Red400,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowUnstablePreview() {
    URNetworkTheme {
        ProviderRow(
            location = "Antarctica",
            providerCount = 1,
            onClick = {},
            isSelected = false,
            color = Red400,
            isStable = false,
            isStrongPrivacy = false
        )
    }
}