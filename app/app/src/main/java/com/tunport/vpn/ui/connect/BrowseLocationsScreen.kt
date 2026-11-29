package com.tunport.vpn.ui.connect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.tunport.vpn.R
import com.tunport.vpn.ui.shared.models.ConnectStatus
import com.tunport.vpn.ui.stats.NetworkPeersViewModel

import com.tunport.vpn.ui.theme.TopBarTitleTextStyle
import kotlinx.coroutines.launch
import com.tunport.vpn.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseLocationsScreen(
    locationsListViewModel: LocationsListViewModel,
    connectViewModel: ConnectViewModel,
    navController: NavController,
    connectActionsSheetState: ConnectDrawerState,
    // the list's scroll position, shared with the location dialog of the pane
    // arrangements so a fold keeps it
    listPosition: LocationListPosition,
    networkPeersViewModel: NetworkPeersViewModel = hiltViewModel(),
) {
    val fetchLocationsState by remember { locationsListViewModel.filterLocationsState }.collectAsState()
    val displayConnectStatus by connectViewModel.displayConnectStatus.collectAsState()
    val lazyListState = rememberLocationListState(listPosition)
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    // the country whose city-and-IP picker is open (custom build); a null
    // closes the sheet
    var pickerCountry by remember { mutableStateOf<com.bringyour.sdk.ConnectLocation?>(null) }

    // the list's first open measures every country on its own (custom
    // build), once per process, so the rows carry their real ping and order
    // themselves by it without the test button being found first
    val countryCount = locationsListViewModel.connectCountries.size
    androidx.compose.runtime.LaunchedEffect(countryCount) {
        if (countryCount > 0) {
            locationsListViewModel.autoTestLocationQualitiesIfNeeded()
        }
    }

    // the smart pick's ready answer connects the moment it lands: one chosen
    // exit, the same partial-expand-and-back every other connect path takes
    val smartState = locationsListViewModel.smartRecommendState
    androidx.compose.runtime.LaunchedEffect(smartState) {
        val ready = smartState as? SmartRecommendState.Ready ?: return@LaunchedEffect
        connectViewModel.connect(ready.pinned)
        scope.launch {
            connectActionsSheetState.partialExpand()
        }
        navController.popBackStack()
        locationsListViewModel.consumeSmartRecommend()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(id = R.string.browse_locations),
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
        Box(modifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()
        ) {
            BrowseLocations(
                connectCountries = locationsListViewModel.connectCountries,
                cities = locationsListViewModel.cities,
                regions = locationsListViewModel.regions,
                devices = locationsListViewModel.devices,
                bestSearchMatches = locationsListViewModel.bestSearchMatches,
                selectedLocation = connectViewModel.selectedLocation,
                keyboardController = keyboardController,
                currentSearchQuery = locationsListViewModel.currentSearchQuery,
                setSearchQueryTextFieldValue = locationsListViewModel.setSearchQueryTextFieldValue,
                searchQueryTextFieldValue = locationsListViewModel.searchQueryTextFieldValue,
                fetchLocationsState = fetchLocationsState,
                connect = {
                    connectViewModel.connect(it)

                    scope.launch {
                        connectActionsSheetState.partialExpand()
                    }

                    navController.popBackStack()
                          },
                getLocationColor = locationsListViewModel.getLocationColor,
                filterLocations = locationsListViewModel.filterLocations,
                lazyListState = lazyListState,
                refreshLocations = locationsListViewModel.refreshLocations,
                networkPeers = networkPeersViewModel.connectedProvidePeers,
                onConnectPeer = { peer ->
                    networkPeersViewModel.connectLocationForPeer(peer)?.let { location ->
                        connectViewModel.connect(location)
                        scope.launch {
                            connectActionsSheetState.partialExpand()
                        }
                        navController.popBackStack()
                    }
                },
                connectRequested = displayConnectStatus != ConnectStatus.DISCONNECTED,
                // back to the connect screen, as after a connect
                disconnect = {
                    connectViewModel.disconnect()
                    navController.popBackStack()
                },
                locationQualities = locationsListViewModel.locationQualities,
                qualityKeyOf = { location -> locationsListViewModel.locationQualityKey(location) },
                onPickCity = { country -> pickerCountry = country },
                onTestAllQualities = { locationsListViewModel.testAllLocationQualities() },
                qualitySweepRunning = locationsListViewModel.qualitySweepRunning,
                qualitySweepDone = locationsListViewModel.qualitySweepDone,
                qualitySweepTotal = locationsListViewModel.qualitySweepTotal,
                networkRttMillis = locationsListViewModel.networkRttMillis,
                smartRecommendState = locationsListViewModel.smartRecommendState,
                onSmartRecommend = { locationsListViewModel.smartRecommend() },
            )
        }
    }

    // the country's city-and-IP picker: check which IP is best, pick one by
    // hand, or let the smart pick take the best (custom build)
    pickerCountry?.let { country ->
        CityPickerSheet(
            country = country,
            cities = locationsListViewModel.cities.filter {
                it.countryCode.equals(country.countryCode, ignoreCase = true)
            },
            networkRttMillis = locationsListViewModel.networkRttMillis,
            findProviders = { location, count ->
                locationsListViewModel.findProvidersFor(location, count)
            },
            onConnectScope = { location ->
                connectViewModel.connect(location)
                scope.launch {
                    connectActionsSheetState.partialExpand()
                }
                navController.popBackStack()
            },
            onConnectPinned = { pinned ->
                connectViewModel.connect(pinned)
                scope.launch {
                    connectActionsSheetState.partialExpand()
                }
                navController.popBackStack()
            },
            onDismiss = { pickerCountry = null },
        )
    }
}