package com.bringyour.network.ui.settings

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bringyour.network.R
import com.bringyour.network.ui.components.bouncyClick
import com.bringyour.network.ui.components.entrance
import com.bringyour.network.ui.theme.AppTheme
import com.bringyour.network.ui.theme.ThemeMode

/** The mode's name as the settings row and the picker show it. */
@Composable
fun themeModeDisplayName(mode: ThemeMode): String = stringResource(
    id = when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_mode_system
        ThemeMode.LIGHT -> R.string.theme_mode_light
        ThemeMode.DARK -> R.string.theme_mode_dark
    }
)

/**
 * The appearance picker: a radio list of the three modes — follow the system,
 * light, dark — each arriving with the soft cascade and answering a press
 * with the app's bounce. A choice applies immediately and the sheet closes.
 */
@Composable
fun ThemeModePickerSheet(
    selected: ThemeMode,
    onSelected: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                stringResource(id = R.string.theme_mode),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    val isChosen = mode == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isChosen) AppTheme.bgTinted else Color.Transparent)
                            .bouncyClick { onSelected(mode) }
                            .padding(vertical = 14.dp, horizontal = 12.dp)
                            .entrance(index),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            themeModeDisplayName(mode),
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
