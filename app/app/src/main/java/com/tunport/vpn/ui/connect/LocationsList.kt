package com.tunport.vpn.ui.connect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bringyour.sdk.ConnectLocation
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.ContextMenuItem
import com.tunport.vpn.ui.components.bouncyClick
import com.tunport.vpn.ui.components.countryDisplayName
import com.tunport.vpn.ui.components.rememberRoundedCountryFlag
import com.tunport.vpn.ui.indexedLazyListKey
import com.tunport.vpn.ui.stats.NetworkPeerUi
import com.tunport.vpn.ui.stats.networkPeersSection
import com.tunport.vpn.ui.theme.AppTheme
import com.bringyour.sdk.Sdk

/** What a location row's context menu offers (adaptive app quality, Context_Menus). */
enum class LocationMenuAction { Connect, Disconnect }

/**
 * A row's own display name: a country row shows the country's name in the
 * app's language («آلمان» for a Persian interface); region and city rows keep
 * the network's own spelling, since only the countries have a localized name
 * to read. Shared with the connect card's location row and the ip check's
 * selected-location line, so the same location reads the same everywhere.
 */
fun locationDisplayName(location: ConnectLocation): String =
    if (location.locationType == Sdk.LocationTypeCountry) {
        countryDisplayName(location.countryCode, location.name)
    } else {
        location.name
    }

/**
 * A location row's context menu, only the connect screen's own actions:
 * Disconnect on the location the connection is on while one is requested,
 * and Connect on every other row, which is what a click on the row does.
 * Pure, for tests.
 */
fun locationMenuActions(selected: Boolean, connectRequested: Boolean): List<LocationMenuAction> =
    if (selected && connectRequested) {
        listOf(LocationMenuAction.Disconnect)
    } else {
        listOf(LocationMenuAction.Connect)
    }

/**
 * The tier's badge color: the network's own band, 0 best (custom build), in
 * the theme's own status tones so the word reads on either palette.
 */
@Composable
fun locationTierColor(tier: Int): Color = when {
    tier <= 0 -> AppTheme.success
    tier == 1 -> AppTheme.accentAlt
    tier == 2 -> AppTheme.warning
    else -> AppTheme.danger
}

/**
 * A measured location's badge label: the tier word with the best measured
 * speed riding along — «عالی · ۲۴ Mbps» — as the network's own speed tests
 * scored the location's providers (custom build). Pure, for tests.
 */
fun locationTierLabel(tier: Int, bestMbps: Double?, word: (String) -> String): String? {
    val key = locationTierLabelKey(tier)
    val label = word(key)
    val speed = LocationQualityTester.speedLabel(bestMbps)
    return if (speed != null) "$label · $speed" else label
}

/**
 * The list's order with the measured answers in (custom build): every
 * location that carries a real round trip sorts by it, fastest first, and
 * the ones not measured keep the network's own order behind them. Pure, for
 * tests; stable, so an unmeasured list is exactly what the network gave.
 */
fun locationsByMeasuredPing(
    locations: List<ConnectLocation>,
    qualities: Map<String, LocationQualityState>,
    keyOf: (ConnectLocation) -> String,
): List<ConnectLocation> {
    val hasMeasuredPing = qualities.values.any {
        it is LocationQualityState.Measured && it.quality.rttMillis != null
    }
    if (!hasMeasuredPing) {
        return locations
    }
    return locations.sortedBy { location ->
        (qualities[keyOf(location)] as? LocationQualityState.Measured)
            ?.quality
            ?.rttMillis
            ?: Long.MAX_VALUE
    }
}

/**
 * The real round trip's color, as the ping chip reads it (custom build):
 * the theme's success / warning / danger tones by the measured bucket.
 */
@Composable
fun locationPingColor(rttMillis: Long): Color = when (locationPingBucket(rttMillis)) {
    0 -> AppTheme.success
    1 -> AppTheme.warning
    else -> AppTheme.danger
}

/**
 * One list section's header: a small overline-like label in its own quiet
 * pill, so the groups of the list read as groups without shouting.
 */
@Composable
private fun LocationsSectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = AppTheme.textMuted,
        modifier = Modifier
            .padding(start = 20.dp, top = 14.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationsList(
    searchQuery: String,
    connectCountries: List<ConnectLocation>,
    cities: List<ConnectLocation>,
    regions: List<ConnectLocation>,
    devices: List<ConnectLocation>,
    bestSearchMatches: List<ConnectLocation>,
    onLocationSelect: (ConnectLocation?) -> Unit,
    selectedLocation: ConnectLocation?,
    getLocationColor: (String) -> Color,
    onRefresh: () -> Unit,
    onFocusChanged: () -> Unit = {},
    listState: LazyListState,
    isRefreshing: Boolean,
    networkPeers: List<NetworkPeerUi> = listOf(),
    onConnectPeer: (NetworkPeerUi) -> Unit = {},
    // whether a connection is requested (connecting or connected), and the
    // connect screen's Disconnect: the menu of the row it is on offers it
    connectRequested: Boolean = false,
    onDisconnect: () -> Unit = {},
    // the measured quality of the rows (custom build), keyed as the list's
    // view model keys them
    locationQualities: Map<String, LocationQualityState> = mapOf(),
    qualityKeyOf: (ConnectLocation) -> String = { "" },
    // opens a country's city-and-IP picker (custom build)
    onPickCity: (ConnectLocation) -> Unit = {},
    // the recommended smart pick (custom build): its state and its trigger
    smartRecommendState: SmartRecommendState = SmartRecommendState.Idle,
    onSmartRecommend: () -> Unit = {},
) {

    // a row's context menu (Context_Menus): Connect, as its click, or
    // Disconnect on the location the connection is on
    val connectLabel = stringResource(id = R.string.connect)
    val disconnectLabel = stringResource(id = R.string.disconnect)
    val pickCityLabel = stringResource(id = R.string.city_picker_open)
    // the tier words of the measured badges, resolved once for the list
    val resolvedTierWords = mapOf(
        "excellent" to stringResource(id = R.string.quality_excellent),
        "good" to stringResource(id = R.string.quality_good),
        "fair" to stringResource(id = R.string.quality_fair),
        "congested" to stringResource(id = R.string.quality_congested),
    )
    val unknownQualityLabel = stringResource(id = R.string.quality_unknown)
    // resolved here, in the composable: AppTheme reads a composition local,
    // so the plain helper below takes the color, not the theme
    val failedBadgeColor = AppTheme.textMuted

    // one row's badge parts off its measured state: the tier word alone and
    // its color (composable: the tier color reads the running theme). The
    // word rides the row's measured rail, so it stays short — the full
    // «word · speed» badge is the city picker's, where there is room for it
    @Composable
    fun badgeParts(state: LocationQualityState): Pair<String?, Color> = when (state) {
        is LocationQualityState.Measured -> {
            val word = resolvedTierWords[locationTierLabelKey(state.quality.bestTier)]
                ?: locationTierLabelKey(state.quality.bestTier)
            word to locationTierColor(state.quality.bestTier)
        }
        is LocationQualityState.Failed -> unknownQualityLabel to failedBadgeColor
        else -> null to Color.Unspecified
    }
    // the real measured round trip of one row, when it carries one (custom
    // build): the ping the list sorts by, as the row shows it
    @Composable
    fun pingParts(state: LocationQualityState?): Pair<String?, Color> {
        val rtt = (state as? LocationQualityState.Measured)?.quality?.rttMillis
            ?: return null to Color.Unspecified
        return stringResource(id = R.string.location_ping_ms, rtt) to locationPingColor(rtt)
    }
    val locationMenu: (Boolean, () -> Unit) -> List<ContextMenuItem> = { selected, connect ->
        locationMenuActions(selected = selected, connectRequested = connectRequested).map { action ->
            when (action) {
                LocationMenuAction.Connect -> ContextMenuItem(label = connectLabel, onClick = connect)
                LocationMenuAction.Disconnect -> ContextMenuItem(label = disconnectLabel, onClick = onDisconnect)
            }
        }
    }

    if (
        connectCountries.isEmpty() &&
        devices.isEmpty() &&
        regions.isEmpty() &&
        cities.isEmpty() &&
        bestSearchMatches.isEmpty() &&
        searchQuery.isEmpty()) {
        // there has probably been an uncaught error
        // everything is empty, including search
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
        ) {
            FetchLocationsError(
                onRefresh = onRefresh
            )
        }
    } else if (
        connectCountries.isEmpty() &&
        devices.isEmpty() &&
        regions.isEmpty() &&
        cities.isEmpty() &&
        bestSearchMatches.isEmpty() &&
        searchQuery.isNotEmpty()
        ) {
            // searching but no results found!
            NoLocationsFound()
    } else {
        // success

        PullToRefreshBox(
            onRefresh = onRefresh,
            isRefreshing = isRefreshing
        ) {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                state = listState,
            ) {

                // network peers pinned at the top
                networkPeersSection(
                    peers = networkPeers,
                    selectedLocation = selectedLocation,
                    getLocationColor = getLocationColor,
                    onConnectPeer = onConnectPeer,
                    peerMenu = locationMenu,
                )

                if (bestSearchMatches.isNotEmpty()) {
                    item {
                        LocationsSectionHeader(stringResource(id = R.string.top_matches))
                    }

                    itemsIndexed(
                        bestSearchMatches,
                        key = { index, location ->
                            indexedLazyListKey("best", index, location.connectLocationId)
                        }
                    ) { _, location ->
                        val selected = selectedLocation?.connectLocationId == location.connectLocationId
                        ProviderRow(
            modifier = Modifier.animateItem(),
                            location = locationDisplayName(location),
                            providerCount = location.providerCount,
                            imageResourceId = rememberRoundedCountryFlag(location.countryCode),
                            rectFlag = true,
                            onClick = {
                                onLocationSelect(location)
                            },
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(location) },
                            color = getLocationColor(location.connectLocationId.toString()),
                            onFocusChanged = onFocusChanged,
                            isStable = location.stable,
                            isStrongPrivacy = location.strongPrivacy,
                        )
                    }
                }


                if (bestSearchMatches.isEmpty()) {
                    item {
                        LocationsSectionHeader(stringResource(id = R.string.recommended_section))
                    }

                    item {
                        val selected = selectedLocation?.connectLocationId?.bestAvailable == true
                        ProviderRow(
            modifier = Modifier.animateItem(),
                            location = stringResource(id = R.string.best_available_provider),
                            imageResourceId = R.drawable.main_nav_globe,
                            onClick = {
                                // passing null for connect location will connect to best available
                                onLocationSelect(null)
                            },
                            color = AppTheme.accentAlt,
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(null) },
                            onFocusChanged = onFocusChanged,
                            isStable = true,
                            isStrongPrivacy = false,
                            displayIcons = false,
                        )
                    }

                    // the smart pick: the network's own best, checked live and
                    // connected to as one chosen exit (custom build)
                    item {
                        SmartRecommendRow(
                            state = smartRecommendState,
                            onClick = onSmartRecommend,
                        )
                    }
                }

                if (connectCountries.isNotEmpty()) {
                    item {
                        LocationsSectionHeader(stringResource(id = R.string.countries))
                    }

                    // the countries order themselves by their real measured
                    // ping as the sweep's answers land (custom build): measured
                    // rows rise by their round trip, the unmeasured keep the
                    // network's own order behind them, and the placement
                    // animation rides the reorder
                    val sortedConnectCountries = locationsByMeasuredPing(
                        locations = connectCountries,
                        qualities = locationQualities,
                        keyOf = qualityKeyOf,
                    )

                    itemsIndexed(
                        sortedConnectCountries,
                        key = { _, location ->
                            "country:${location.connectLocationId?.toString().orEmpty()}"
                        }
                    ) { _, location ->
                        val selected = selectedLocation?.connectLocationId == location.connectLocationId
                        val qualityState = locationQualities[qualityKeyOf(location)]
                        val (qualityLabel, qualityColor) = qualityState?.let { badgeParts(it) } ?: (null to Color.Unspecified)
                        val (pingLabel, pingColor) = pingParts(qualityState)
                        ProviderRow(
            modifier = Modifier.animateItem(),
                            location = locationDisplayName(location),
                            providerCount = location.providerCount,
                            imageResourceId = rememberRoundedCountryFlag(location.countryCode),
                            rectFlag = true,
                            onClick = {
                                onLocationSelect(location)
                            },
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(location) },
                            color = getLocationColor(location.countryCode),
                            onFocusChanged = onFocusChanged,
                            isStable = location.stable,
                            isStrongPrivacy = location.strongPrivacy,
                            qualityLabel = qualityLabel,
                            qualityColor = qualityColor,
                            qualityTesting = qualityState is LocationQualityState.Testing,
                            pingLabel = pingLabel,
                            pingColor = pingColor,
                            onPickCity = { onPickCity(location) },
                            pickCityLabel = pickCityLabel,
                        )
                    }
                }

                if (regions.isNotEmpty()) {
                    item {
                        LocationsSectionHeader(stringResource(id = R.string.regions))
                    }

                    itemsIndexed(
                        regions,
                        key = { index, location ->
                            indexedLazyListKey("region", index, location.connectLocationId)
                        }
                    ) { _, location ->
                        val selected = selectedLocation?.connectLocationId == location.connectLocationId
                        ProviderRow(
            modifier = Modifier.animateItem(),
                            location = locationDisplayName(location),
                            providerCount = location.providerCount,
                            imageResourceId = rememberRoundedCountryFlag(location.countryCode),
                            rectFlag = true,
                            onClick = {
                                onLocationSelect(location)
                            },
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(location) },
                            color = getLocationColor(location.connectLocationId.toString()),
                            onFocusChanged = onFocusChanged,
                            isStable = location.stable,
                            isStrongPrivacy = location.strongPrivacy
                        )
                    }
                }

                if (cities.isNotEmpty()) {
                    item {
                        LocationsSectionHeader(stringResource(id = R.string.cities))
                    }

                    itemsIndexed(
                        cities,
                        key = { index, location ->
                            indexedLazyListKey("city", index, location.connectLocationId)
                        }
                    ) { _, location ->
                        val selected = selectedLocation?.connectLocationId == location.connectLocationId
                        val qualityState = locationQualities[qualityKeyOf(location)]
                        val (qualityLabel, qualityColor) = qualityState?.let { badgeParts(it) } ?: (null to Color.Unspecified)
                        val (cityPingLabel, cityPingColor) = pingParts(qualityState)
                        ProviderRow(
            modifier = Modifier.animateItem(),
                            location = location.name,
                            providerCount = location.providerCount,
                            imageResourceId = rememberRoundedCountryFlag(location.countryCode),
                            rectFlag = true,
                            onClick = {
                                onLocationSelect(location)
                            },
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(location) },
                            color = getLocationColor(location.connectLocationId.toString()),
                            onFocusChanged = onFocusChanged,
                            isStable = location.stable,
                            isStrongPrivacy = location.strongPrivacy,
                            qualityLabel = qualityLabel,
                            qualityColor = qualityColor,
                            qualityTesting = qualityState is LocationQualityState.Testing,
                            pingLabel = cityPingLabel,
                            pingColor = cityPingColor,
                        )
                    }
                }

                if (devices.isNotEmpty()) {
                    item {
                        LocationsSectionHeader(stringResource(id = R.string.devices))
                    }

                    itemsIndexed(
                        devices,
                        key = { index, location ->
                            indexedLazyListKey("device", index, location.connectLocationId)
                        }
                    ) { _, location ->
                        val selected = selectedLocation?.connectLocationId == location.connectLocationId
                        ProviderRow(
            modifier = Modifier.animateItem(),
                            location = location.name,
                            providerCount = location.providerCount,
                            onClick = {
                                onLocationSelect(location)
                            },
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(location) },
                            color = getLocationColor(location.connectLocationId.toString()),
                            onFocusChanged = onFocusChanged,
                            isStable = location.stable,
                            isStrongPrivacy = location.strongPrivacy
                        )
                    }
                }

                // the room under the last row
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

        }
    }
}

/**
 * The recommended smart pick's row (custom build): a bolt in the accent's
 * circle, the title alone on its line, the note under it, and the spinner
 * taking the trailing place while the check runs. A tap asks the network
 * which exit is the best right now and connects to exactly it.
 */
@Composable
private fun SmartRecommendRow(
    state: SmartRecommendState,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .bouncyClick { onClick() }
                .background(AppTheme.bgElevated)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppTheme.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = AppTheme.accent,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    stringResource(id = R.string.smart_recommend_title),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    when (state) {
                        is SmartRecommendState.Checking ->
                            stringResource(id = R.string.smart_recommend_checking)
                        is SmartRecommendState.Failed ->
                            stringResource(id = R.string.smart_recommend_failed)
                        else ->
                            stringResource(id = R.string.smart_recommend_note)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textMuted,
                    // the note wraps to a second line on a narrow phone
                    // instead of being cut mid-sentence — nothing compressed
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }

            if (state is SmartRecommendState.Checking) {
                Spacer(modifier = Modifier.width(10.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = AppTheme.accent,
                )
            }
        }
    }
}
