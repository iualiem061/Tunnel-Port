package com.tunport.vpn.ui.connect

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.CircleImage
import com.tunport.vpn.ui.components.ContextMenuBox
import com.tunport.vpn.ui.components.ContextMenuItem
import com.tunport.vpn.ui.components.RoundedFlag
import com.tunport.vpn.ui.components.bouncyClick
import com.tunport.vpn.ui.components.focusRing
import com.tunport.vpn.ui.components.pressScale

import com.tunport.vpn.ui.theme.AppTheme
import com.tunport.vpn.ui.theme.TunPortTheme

/**
 * One location row, laid out as a roomy two-line card (custom build): the
 * flag on the left spans both lines, the name reads alone on the first line
 * with the selected check snug beside it, and the second line carries the
 * meta — the server count and the scope's marks.
 *
 * The measured answer gets its own rail at the row's end (custom build): the
 * real ping above, the tier badge under it, both sized by their own content
 * and right-aligned — so the words never clip on a narrow phone. The layout
 * rule that keeps every page honest: whatever must stay whole carries no
 * weight, and whatever may flex does — the name and the count ellipsize, the
 * rail, the marks and the city button never do.
 *
 * The selected row is told by its border and its check; the check icon keeps
 * the row's one focus stop for the keyboard.
 */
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
    // build): a tier word in its color, on the rail under the ping
    qualityLabel: String? = null,
    qualityColor: Color = Color.Unspecified,
    // true while the location's check is away: the badge pulses
    qualityTesting: Boolean = false,
    // the location's real measured round trip, as the rail shows it (custom
    // build): the number the list sorts by, in the ping's own color
    pingLabel: String? = null,
    pingColor: Color = Color.Unspecified,
    // opens the country's city-and-IP picker (custom build); the row's own
    // click keeps connecting to the whole scope
    onPickCity: (() -> Unit)? = null,
    pickCityLabel: String = "",
) {

    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    // the rail shows itself when there is a measured answer to read
    val railVisible = pingLabel != null || qualityLabel != null || qualityTesting

    ContextMenuBox(items = contextMenuItems) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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
                    // the check mark shows the selected row; screen readers hear it
                    .semantics { if (isSelected) selected = true }
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        when {
                            isFocused -> AppTheme.bgTinted
                            isSelected -> AppTheme.bgElevated
                            else -> AppTheme.bgElevated
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            isSelected -> AppTheme.accentAlt
                            isFocused -> AppTheme.textMuted
                            else -> AppTheme.border
                        },
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // the flag spans the row's two lines
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (rectFlag && imageResourceId != null) {
                        // the country's own flag, full art, true proportions
                        RoundedFlag(
                            imageResourceId = imageResourceId,
                            height = 30.dp,
                        )
                    } else {
                        CircleImage(
                            size = 40.dp,
                            imageResourceId = imageResourceId,
                            backgroundColor = color,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // the words: name and count, the row's flexing side
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    // line one: the name, with the check snug beside it
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            location,
                            style = MaterialTheme.typography.bodyLarge,
                            overflow = TextOverflow.Ellipsis,
                            // a name longer than the room it has wraps to a
                            // second line before it ever clips — nothing is
                            // cut, the row simply grows
                            maxLines = 2,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .weight(1f, fill = false),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = AppTheme.accentAlt,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // line two: the count and the scope's marks, one quiet run
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (providerCount != null && providerCount > 0) {
                            Text(
                                pluralStringResource(
                                    id = R.plurals.provider_count,
                                    count = providerCount,
                                    providerCount,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }

                        if (displayIcons && !isStable) {
                            Icon(
                                painter = painterResource(id = R.drawable.unstable),
                                contentDescription = stringResource(id = R.string.unstable_connection),
                                tint = AppTheme.warning,
                                modifier = Modifier.size(14.dp),
                            )
                        }

                        if (displayIcons && isStrongPrivacy) {
                            Icon(
                                painter = painterResource(id = R.drawable.privacy_glasses),
                                contentDescription = stringResource(id = R.string.strong_privacy_laws),
                                tint = AppTheme.success,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                // the measured rail (custom build): the real ping above, the
                // tier badge under — both intrinsic, so neither ever clips;
                // only a row with an answer carries one
                if (railVisible) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                    ) {
                        if (pingLabel != null) {
                            Text(
                                pingLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = pingColor,
                                maxLines = 1,
                            )
                        }
                        if (qualityLabel != null || qualityTesting) {
                            if (pingLabel != null) {
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                            LocationQualityBadge(
                                label = qualityLabel,
                                color = qualityColor,
                                testing = qualityTesting,
                            )
                        }
                    }
                }

                // the country's city-and-IP picker, at the row's end: a real
                // round button — its own tinted ground and centered glyph,
                // reading as a button on either palette
                if (onPickCity != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AppTheme.accentAlt.copy(alpha = 0.12f))
                            .bouncyClick { onPickCity() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationCity,
                            contentDescription = pickCityLabel.ifBlank { null },
                            tint = AppTheme.accentAlt,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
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
    val dotColor = if (testing) AppTheme.accent else color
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
                        .background(AppTheme.accent.copy(alpha = dotAlpha))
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
    TunPortTheme {
        ProviderRow(
            location = "Switzerland",
            providerCount = 1520,
            onClick = {},
            color = Color.Gray,
            isSelected = false,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowSelectedPreview() {
    TunPortTheme {
        ProviderRow(
            location = "Switzerland",
            providerCount = 1520,
            onClick = {},
            color = Color.Gray,
            isSelected = true,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowLongTextSelectedPreview() {
    TunPortTheme {
        ProviderRow(
            location = "Strong Privacy Laws and Internet Freedom lorem ipsum",
            providerCount = 1520,
            onClick = {},
            color = Color.Gray,
            isSelected = true,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowLongTextNoProvidersPreview() {
    TunPortTheme {
        ProviderRow(
            location = "Best available provider",
            providerCount = 0,
            onClick = {},
            color = Color.Gray,
            isSelected = true,
            isStable = true,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowUnstablePreview() {
    TunPortTheme {
        ProviderRow(
            location = "Antarctica",
            providerCount = 1,
            onClick = {},
            color = Color.Gray,
            isSelected = false,
            isStable = false,
            isStrongPrivacy = false
        )
    }
}

@Preview
@Composable
private fun ProviderRowMeasuredPreview() {
    TunPortTheme {
        ProviderRow(
            location = "United Arab Emirates",
            providerCount = 14,
            onClick = {},
            color = Color.Gray,
            isSelected = true,
            isStable = false,
            isStrongPrivacy = true,
            qualityLabel = "Busy",
            qualityColor = AppTheme.danger,
            pingLabel = "300 ms",
            pingColor = AppTheme.danger,
            onPickCity = {},
            pickCityLabel = "Choose a city",
        )
    }
}
