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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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
import com.tunport.vpn.LocationFavorites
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
enum class LocationMenuAction { Connect, Disconnect, Pin, Unpin }

/**
 * A row's pinning state (custom build): countries can be pinned to the top
 * of the list; every other row's menu simply carries no pin action.
 */
enum class LocationPinState {
    /** the row cannot be pinned (a peer, a city, the best-available pick) */
    UNSUPPORTED,
    /** a country the user has not pinned */
    UNPINNED,
    /** a country in the Pinned section */
    PINNED,
}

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
 * A country row adds its pin action: Pin to keep it at the top of the list,
 * Unpin to let it go back (custom build). Pure, for tests.
 */
fun locationMenuActions(
    selected: Boolean,
    connectRequested: Boolean,
    pinState: LocationPinState = LocationPinState.UNSUPPORTED,
): List<LocationMenuAction> {
    val base = if (selected && connectRequested) {
        listOf(LocationMenuAction.Disconnect)
    } else {
        listOf(LocationMenuAction.Connect)
    }
    return when (pinState) {
        LocationPinState.UNSUPPORTED -> base
        LocationPinState.UNPINNED -> base + LocationMenuAction.Pin
        LocationPinState.PINNED -> base + LocationMenuAction.Unpin
    }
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
 * location the network ranked sorts by its own band — the tier its speed
 * tests put it in, 0 best — then by the measured speed, and the ones not
 * measured keep the network's own order behind them. The tier is the
 * network's own ranking, the same signal it routes a speed window by, so
 * the list's order is the network's idea of best, not a guess. Pure, for
 * tests; stable, so an unmeasured list is exactly what the network gave.
 */
fun locationsByMeasuredQuality(
    locations: List<ConnectLocation>,
    qualities: Map<String, LocationQualityState>,
    keyOf: (ConnectLocation) -> String,
): List<ConnectLocation> {
    val hasMeasured = qualities.values.any { it is LocationQualityState.Measured }
    if (!hasMeasured) {
        return locations
    }
    return locations.sortedWith(
        compareBy(
            { location ->
                (qualities[keyOf(location)] as? LocationQualityState.Measured)
                    ?.quality
                    ?.bestTier
                    ?: Int.MAX_VALUE
            },
            { location ->
                -((qualities[keyOf(location)] as? LocationQualityState.Measured)
                    ?.quality
                    ?.bestMbps
                    ?: 0.0)
            },
        )
    )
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
    // the pin words (custom build): a country row keeps itself at the top
    val pinLabel = stringResource(id = R.string.pin_location)
    val unpinLabel = stringResource(id = R.string.unpin_location)

    // the pinned countries (custom build): loaded once, read as state, so a
    // pin made anywhere re-renders this list the moment it lands
    val appContext = LocalContext.current.applicationContext
    remember { LocationFavorites.ensureLoaded(appContext) }
    val favoriteCountries by LocationFavorites.favorites.collectAsState()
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
    // build): the network's answer time this device paid, kept for the
    // honest places it reads — the header and the city picker — never as a
    // per-location ping, which it is not

    val locationMenu: (Boolean, () -> Unit) -> List<ContextMenuItem> = { selected, connect ->
        // rows without a country keep no pin action: the default menu's
        // pin state is UNSUPPORTED, so Pin and Unpin never land here
        locationMenuActions(selected = selected, connectRequested = connectRequested)
            .mapNotNull { action ->
                when (action) {
                    LocationMenuAction.Connect -> ContextMenuItem(label = connectLabel, onClick = connect)
                    LocationMenuAction.Disconnect -> ContextMenuItem(label = disconnectLabel, onClick = onDisconnect)
                    LocationMenuAction.Pin, LocationMenuAction.Unpin -> null
                }
            }
    }

    // a country row's own menu (custom build): the pin action rides along,
    // Pin to keep the country at the top, Unpin to let it go back
    val countryMenu: (Boolean, Boolean, String?, () -> Unit) -> List<ContextMenuItem> =
        { selected, pinned, countryCode, connect ->
            val pinState = if (countryCode == null) {
                LocationPinState.UNSUPPORTED
            } else if (pinned) {
                LocationPinState.PINNED
            } else {
                LocationPinState.UNPINNED
            }
            locationMenuActions(selected = selected, connectRequested = connectRequested, pinState = pinState)
                .map { action ->
                    when (action) {
                        LocationMenuAction.Connect -> ContextMenuItem(label = connectLabel, onClick = connect)
                        LocationMenuAction.Disconnect -> ContextMenuItem(label = disconnectLabel, onClick = onDisconnect)
                        LocationMenuAction.Pin -> ContextMenuItem(
                            label = pinLabel,
                            onClick = { countryCode?.let { LocationFavorites.toggle(appContext, it) } },
                        )
                        LocationMenuAction.Unpin -> ContextMenuItem(
                            label = unpinLabel,
                            onClick = { countryCode?.let { LocationFavorites.toggle(appContext, it) } },
                        )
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

                // the pinned countries (custom build): their own section at
                // the very top, above the recommendations -- the exits the
                // user actually uses, always one tap away. Hidden while a
                // search is asking its own question.
                if (bestSearchMatches.isEmpty() && favoriteCountries.isNotEmpty()) {
                    val pinnedCountries = LocationFavorites.pinnedOf(connectCountries) { it.countryCode }
                    if (pinnedCountries.isNotEmpty()) {
                        item {
                            LocationsSectionHeader(stringResource(id = R.string.pinned_section))
                        }

                        itemsIndexed(
                            pinnedCountries,
                            key = { _, location ->
                                "pinned:${location.connectLocationId?.toString().orEmpty()}"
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
                                contextMenuItems = countryMenu(
                                    selected,
                                    LocationFavorites.isFavorite(location.countryCode),
                                    location.countryCode,
                                ) { onLocationSelect(location) },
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
                }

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

                    // the countries order themselves by the network's own
                    // ranking as the sweep's answers land (custom build):
                    // measured rows rise by their tier band and speed, the
                    // unmeasured keep the network's own order behind them,
                    // and the placement animation rides the reorder. A
                    // pinned country reads in its own section above; here it
                    // stands down, so no country lists twice -- except under
                    // a search, where every answer belongs to the question.
                    val sortedConnectCountries = locationsByMeasuredQuality(
                        locations = connectCountries,
                        qualities = locationQualities,
                        keyOf = qualityKeyOf,
                    ).filter { location ->
                        bestSearchMatches.isNotEmpty() ||
                            !LocationFavorites.isFavorite(location.countryCode)
                    }

                    itemsIndexed(
                        sortedConnectCountries,
                        key = { _, location ->
                            "country:${location.connectLocationId?.toString().orEmpty()}"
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
                            contextMenuItems = countryMenu(
                                selected,
                                LocationFavorites.isFavorite(location.countryCode),
                                location.countryCode,
                            ) { onLocationSelect(location) },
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
 * The recommended smart pick's row (custom build), flat like every other row
 * of the list: a bolt in the accent's circle, the title alone on its line,
 * the note under it, and the spinner taking the trailing place while the
 * check runs. A tap asks the network which exit is the best right now and
 * connects to exactly it.
 */
@Composable
private fun SmartRecommendRow(
    state: SmartRecommendState,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .bouncyClick { onClick() }
            .padding(horizontal = 16.dp, vertical = 6.dp),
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

        Spacer(modifier = Modifier.width(16.dp))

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
            Spacer(modifier = Modifier.width(12.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = AppTheme.accent,
            )
        }
    }
}
