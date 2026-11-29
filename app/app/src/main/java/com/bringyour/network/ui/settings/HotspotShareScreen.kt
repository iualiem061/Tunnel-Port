package com.bringyour.network.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bringyour.network.MainApplication
import com.bringyour.network.R
import com.bringyour.network.hotspot.HotspotShareRuntime
import com.bringyour.network.ui.components.PulseDot
import com.bringyour.network.ui.components.URSwitch
import com.bringyour.network.ui.components.bouncyClick
import com.bringyour.network.ui.components.entrance
import com.bringyour.network.ui.theme.AppTheme
import com.bringyour.network.ui.theme.TopBarTitleTextStyle
import kotlinx.coroutines.delay

/**
 * The hotspot sharing screen (custom build): the one toggle that shares the
 * phone's connection with the devices on its hotspot, the address those
 * devices type, the devices that are connected right now, and the full
 * connection guide — step by step for Android, iOS and Windows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HotspotShareScreen(
    navController: NavController,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? MainApplication

    // prime the runtime the first time the screen shows, so the toggle's
    // state and the server agree even after a fresh start
    LaunchedEffect(Unit) {
        app?.deviceManager?.let { manager ->
            HotspotShareRuntime.ensureLoaded(context, manager)
        }
    }

    val enabled by HotspotShareRuntime.enabled.collectAsState()
    val running by HotspotShareRuntime.running.collectAsState()
    val port by HotspotShareRuntime.port.collectAsState()
    val bindFailed by HotspotShareRuntime.bindFailed.collectAsState()
    val clients by HotspotShareRuntime.clients.collectAsState()
    val activeConnections by HotspotShareRuntime.activeConnections.collectAsState()

    // the live state while the screen shows: the devices the hotspot carries
    // and the connections riding the share
    LaunchedEffect(enabled) {
        while (enabled) {
            HotspotShareRuntime.refreshClients()
            HotspotShareRuntime.refreshActiveConnections()
            delay(3_000)
        }
    }

    // the hotspot's own address, re-read as the screen shows
    val hotspotIp = remember { HotspotShareRuntime.hotspotIpAddress() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(id = R.string.hotspot_share),
                        style = TopBarTitleTextStyle
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(id = R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppTheme.bg
                ),
                actions = {},
            )
        },
        containerColor = AppTheme.bg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
                )
                .padding(horizontal = 16.dp)
        ) {

            Text(
                stringResource(id = R.string.hotspot_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.textMuted,
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 16.dp)
                    .entrance(0),
            )

            // ---- the master toggle card

            HotspotCard(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(id = R.string.hotspot_toggle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppTheme.textPrimary,
                        )
                        Text(
                            stringResource(id = R.string.hotspot_toggle_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.textMuted,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    URSwitch(
                        checked = enabled,
                        toggle = {
                            HotspotShareRuntime.setEnabled(context, !enabled)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PulseDot(
                        color = when {
                            running -> AppTheme.success
                            bindFailed -> AppTheme.danger
                            else -> AppTheme.textFaint
                        },
                        pulsing = running,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        when {
                            running -> stringResource(id = R.string.hotspot_status_running, port ?: 0)
                            bindFailed -> stringResource(id = R.string.hotspot_status_bind_failed)
                            else -> stringResource(id = R.string.hotspot_status_stopped)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (running) AppTheme.success else AppTheme.textMuted,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (running) {
                        Text(
                            stringResource(id = R.string.hotspot_active_connections, activeConnections),
                            style = MaterialTheme.typography.labelMedium,
                            color = AppTheme.textMuted,
                        )
                    }
                }
            }

            // ---- the address card: what the other devices type

            if (running) {
                Spacer(modifier = Modifier.height(12.dp))

                HotspotCard(index = 2) {
                    Text(
                        stringResource(id = R.string.hotspot_address_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textMuted,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "${hotspotIp ?: "?"}:${port ?: 0}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            textDirection = TextDirection.Ltr,
                        ),
                        color = AppTheme.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (hotspotIp == null) {
                        Text(
                            stringResource(id = R.string.hotspot_address_unknown),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.warning,
                        )
                    } else {
                        Text(
                            stringResource(id = R.string.hotspot_address_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.textFaint,
                        )
                    }
                    Text(
                        stringResource(id = R.string.hotspot_protocols_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.textFaint,
                    )
                }

                // ---- the connected devices card

                Spacer(modifier = Modifier.height(12.dp))

                HotspotCard(index = 3) {
                    Text(
                        stringResource(id = R.string.hotspot_clients_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textMuted,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (clients.isEmpty()) {
                        Text(
                            stringResource(id = R.string.hotspot_clients_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.textFaint,
                        )
                    } else {
                        clients.forEach { client ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AppTheme.accentAlt),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    client.ip,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        textDirection = TextDirection.Ltr,
                                    ),
                                    color = AppTheme.textPrimary,
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    client.mac,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        textDirection = TextDirection.Ltr,
                                    ),
                                    color = AppTheme.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            stringResource(id = R.string.hotspot_clients_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.textFaint,
                        )
                    }
                }
            }

            // ---- the guide

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                stringResource(id = R.string.hotspot_guide_title),
                style = MaterialTheme.typography.titleMedium,
                color = AppTheme.textPrimary,
                modifier = Modifier.entrance(4),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(id = R.string.hotspot_guide_intro),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted,
                modifier = Modifier.entrance(4),
            )
            Spacer(modifier = Modifier.height(12.dp))

            HotspotGuideSection(
                title = stringResource(id = R.string.hotspot_guide_android_title),
                steps = listOf(
                    stringResource(id = R.string.hotspot_step_android_1),
                    stringResource(id = R.string.hotspot_step_android_2, "${hotspotIp ?: "?"}:${port ?: 0}"),
                    stringResource(id = R.string.hotspot_step_android_3),
                ),
                index = 5,
            )
            HotspotGuideSection(
                title = stringResource(id = R.string.hotspot_guide_ios_title),
                steps = listOf(
                    stringResource(id = R.string.hotspot_step_ios_1),
                    stringResource(id = R.string.hotspot_step_ios_2, "${hotspotIp ?: "?"}:${port ?: 0}"),
                    stringResource(id = R.string.hotspot_step_ios_3),
                ),
                index = 6,
            )
            HotspotGuideSection(
                title = stringResource(id = R.string.hotspot_guide_windows_title),
                steps = listOf(
                    stringResource(id = R.string.hotspot_step_windows_1),
                    stringResource(id = R.string.hotspot_step_windows_2, "${hotspotIp ?: "?"}:${port ?: 0}"),
                    stringResource(id = R.string.hotspot_step_windows_3),
                ),
                index = 7,
            )

            // the notes every user should read once
            Spacer(modifier = Modifier.height(12.dp))
            HotspotCard(index = 8) {
                Text(
                    stringResource(id = R.string.hotspot_notes_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                listOf(
                    R.string.hotspot_note_vpn,
                    R.string.hotspot_note_apps,
                    R.string.hotspot_note_battery,
                    R.string.hotspot_note_security,
                ).forEach { noteId ->
                    Text(
                        "•  " + stringResource(id = noteId),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.textMuted,
                        modifier = Modifier.padding(vertical = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

/** One of the screen's cards: the elevated surface, a hairline, room inside. */
@Composable
private fun HotspotCard(
    index: Int,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppTheme.bgElevated)
            .border(1.dp, AppTheme.border, RoundedCornerShape(16.dp))
            .padding(16.dp)
            .animateContentSize()
            .entrance(index),
    ) {
        content()
    }
}

/**
 * One guide platform's steps: a header row that opens and closes, and the
 * numbered steps under it, arriving together when it opens.
 */
@Composable
private fun HotspotGuideSection(
    title: String,
    steps: List<String>,
    index: Int,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppTheme.bgElevated)
                .border(1.dp, AppTheme.border, RoundedCornerShape(16.dp))
                .bouncyClick { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .entrance(index),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = AppTheme.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) {
                    Icons.AutoMirrored.Filled.KeyboardArrowDown
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = null,
                tint = AppTheme.textMuted,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                steps.forEachIndexed { stepIndex, step ->
                    Row(
                        modifier = Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(AppTheme.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${stepIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppTheme.accent,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.textMuted,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
