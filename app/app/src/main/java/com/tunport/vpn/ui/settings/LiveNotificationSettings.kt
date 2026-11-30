package com.tunport.vpn.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tunport.vpn.LiveChipContent
import com.tunport.vpn.NotificationPreferences
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.bouncyClick
import com.tunport.vpn.ui.components.entrance
import com.tunport.vpn.ui.theme.AppTheme

/** The chip content's name as the settings row and the picker show it. */
@Composable
fun liveChipContentDisplayName(content: LiveChipContent): String = stringResource(
    id = when (content) {
        LiveChipContent.SPEED -> R.string.live_chip_speed
        LiveChipContent.DURATION -> R.string.live_chip_duration
        LiveChipContent.DATA -> R.string.live_chip_data
    }
)

/** The live-speeds choice, loaded and read as state, like the theme mode. */
@Composable
fun currentLiveSpeeds(): Boolean {
    val context = LocalContext.current
    remember { NotificationPreferences.ensureLoaded(context.applicationContext) }
    return NotificationPreferences.liveSpeeds.collectAsState().value
}

/** The chip content's choice, loaded and read as state, like the theme mode. */
@Composable
fun currentLiveChipContent(): LiveChipContent {
    val context = LocalContext.current
    remember { NotificationPreferences.ensureLoaded(context.applicationContext) }
    return NotificationPreferences.chipContent.collectAsState().value
}

/**
 * The Live Updates chip's content picker (custom build): a radio list of the
 * three readings -- the tunnel's download speed, the session's duration, or
 * the data it moved -- the same soft cascade and bounce as the theme picker.
 * A choice applies with the next notification post and the sheet closes.
 */
@Composable
fun LiveChipContentPickerSheet(
    selected: LiveChipContent,
    onSelected: (LiveChipContent) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                stringResource(id = R.string.live_chip_content),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                LiveChipContent.entries.forEachIndexed { index, content ->
                    val isChosen = content == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isChosen) AppTheme.bgTinted else Color.Transparent)
                            .bouncyClick { onSelected(content) }
                            .padding(vertical = 14.dp, horizontal = 12.dp)
                            .entrance(index),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            liveChipContentDisplayName(content),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isChosen) AppTheme.accentAlt else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        AnimatedVisibility(visible = isChosen) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = AppTheme.accentAlt,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.close))
            }
        },
    )
}
