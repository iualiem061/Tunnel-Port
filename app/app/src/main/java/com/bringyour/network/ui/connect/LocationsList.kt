package com.bringyour.network.ui.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import com.bringyour.sdk.ConnectLocation
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bringyour.network.R
import com.bringyour.network.ui.components.ContextMenuItem
import com.bringyour.network.ui.components.countryDisplayName
import com.bringyour.network.ui.components.rememberRoundedCountryFlag
import com.bringyour.network.ui.indexedLazyListKey
import com.bringyour.network.ui.stats.NetworkPeerUi
import com.bringyour.network.ui.stats.networkPeersSection
import com.bringyour.network.ui.theme.AppTheme
import com.bringyour.network.ui.theme.BlueMedium
import com.bringyour.network.ui.theme.Green
import com.bringyour.network.ui.theme.Red400
import com.bringyour.network.ui.theme.Yellow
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

/** The tier's badge color: the network's own band, 0 best (custom build). */
fun locationTierColor(tier: Int): Color = when {
    tier <= 0 -> Green
    tier == 1 -> BlueMedium
    tier == 2 -> Yellow
    else -> Red400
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

    // one row's badge parts off its measured state: the label and its color
    fun badgeParts(state: LocationQualityState): Pair<String?, Color> = when (state) {
        is LocationQualityState.Measured -> {
            locationTierLabel(
                tier = state.quality.bestTier,
                bestMbps = state.quality.bestMbps,
                word = { key -> resolvedTierWords[key] ?: key },
            ) to locationTierColor(state.quality.bestTier)
        }
        is LocationQualityState.Failed -> unknownQualityLabel to failedBadgeColor
        else -> null to Color.Unspecified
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
                state = listState
                // verticalArrangement = Arrangement.spacedBy(12.dp)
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(stringResource(id = R.string.top_matches))
                        }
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(stringResource(id = R.string.promoted_locations))
                        }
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
                            color = Red400,
                            isSelected = selected,
                            contextMenuItems = locationMenu(selected) { onLocationSelect(null) },
                            onFocusChanged = onFocusChanged,
                            isStable = true,
                            isStrongPrivacy = false,
                            displayIcons = false,
                        )
                    }

                }

                if (connectCountries.isNotEmpty()) {
                    item {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(stringResource(id = R.string.countries))
                        }
                    }

                    itemsIndexed(
                        connectCountries,
                        key = { index, location ->
                            indexedLazyListKey("country", index, location.connectLocationId)
                        }
                    ) { _, location ->
                        val selected = selectedLocation?.connectLocationId == location.connectLocationId
                        val qualityState = locationQualities[qualityKeyOf(location)]
                        val (qualityLabel, qualityColor) = qualityState?.let { badgeParts(it) } ?: (null to Color.Unspecified)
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
                            onPickCity = { onPickCity(location) },
                            pickCityLabel = pickCityLabel,
                        )
                    }
                }

                if (regions.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(stringResource(id = R.string.regions))
                        }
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(stringResource(id = R.string.cities))
                        }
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
                        )
                    }
                }

                if (devices.isNotEmpty()) {
                    item {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(stringResource(id = R.string.devices))
                        }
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
            }

        }
    }
}
