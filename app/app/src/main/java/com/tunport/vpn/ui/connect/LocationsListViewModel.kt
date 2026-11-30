package com.tunport.vpn.ui.connect

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunport.vpn.DeviceManager
import com.tunport.vpn.ForegroundDeviceControllerOwner
import com.bringyour.sdk.ConnectLocation
import com.bringyour.sdk.ConnectLocationList
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.LocationsViewController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class LocationsListViewModel @Inject constructor(
    private val deviceManager: DeviceManager
): ViewModel(), DefaultLifecycleObserver {

    companion object {
        /** How long a sweep worker sleeps between connect checks, while a
         * connection is being established (custom build). */
        private const val SWEEP_CONNECT_YIELD_MILLIS = 500L
    }

    private var locationsVc: LocationsViewController? = null
    private var filteredLocationsSub: com.bringyour.sdk.Sub? = null
    private var removeDeviceChangeListener: (() -> Unit)? = null
    private val processLifecycle = ProcessLifecycleOwner.get().lifecycle
    private val controllerOwner =
        ForegroundDeviceControllerOwner<DeviceLocal, LocationsViewController>(
            open = { openLocationsViewController(it) },
            close = { device, vc -> closeLocationsViewController(device, vc) },
        )

    private val _filterLocationsState = MutableStateFlow(FilterLocationsState.Loading)
    val filterLocationsState: StateFlow<FilterLocationsState> = _filterLocationsState.asStateFlow()

    val connectCountries = mutableStateListOf<ConnectLocation>()

    var searchQueryTextFieldValue by mutableStateOf(TextFieldValue(""))
        private set

    var currentSearchQuery by mutableStateOf("")
        private set

    val setSearchQueryTextFieldValue: (TextFieldValue) -> Unit = {
        searchQueryTextFieldValue = it
    }

    val devices = mutableStateListOf<ConnectLocation>()

    val regions = mutableStateListOf<ConnectLocation>()

    val cities = mutableStateListOf<ConnectLocation>()

    // when searching, items with matchDistance of 0
    val bestSearchMatches = mutableStateListOf<ConnectLocation>()

    val refreshLocations: () -> Unit = {
        locationsVc?.filterLocations(currentSearchQuery)
    }

    // the measured quality of the list's locations (custom build): the
    // network's own speed-test ranking of each scope, keyed for the rows
    val locationQualities = mutableStateMapOf<String, LocationQualityState>()

    var qualitySweepRunning by mutableStateOf(false)
        private set

    var qualitySweepDone by mutableIntStateOf(0)
        private set

    var qualitySweepTotal by mutableIntStateOf(0)
        private set

    // the network's real answer time, read while a check ran: the round
    // trip this device pays to reach the network's servers
    var networkRttMillis by mutableStateOf<Long?>(null)
        private set

    private var qualitySweepJob: kotlinx.coroutines.Job? = null
    private val qualitySemaphore = Semaphore(LocationQualityTester.SWEEP_CONCURRENCY)

    // the recommended smart pick (custom build): the network's own best
    // exit, checked live and pinned as one chosen provider
    var smartRecommendState by mutableStateOf<SmartRecommendState>(SmartRecommendState.Idle)
        private set

    /**
     * Runs the smart pick: the network's own best exit anywhere, by its own
     * speed tests, as one pinned connect. The screen consumes the ready
     * answer and connects. Waits first while a connection is being
     * established, so the connect's own requests have the session to
     * themselves (custom build).
     */
    fun smartRecommend() {
        if (smartRecommendState is SmartRecommendState.Checking) return
        smartRecommendState = SmartRecommendState.Checking
        viewModelScope.launch {
            awaitWhileConnecting()
            val answer = LocationQualityTester.findBestAvailable(
                device = deviceManager.device,
                count = LocationQualityTester.SMART_RECOMMEND_COUNT,
                requireModernProvider = deviceManager.performanceProfile?.postQuantumEncryption ?: false,
            )
            val pinned = answer.getOrNull()
            smartRecommendState = if (pinned != null) {
                SmartRecommendState.Ready(pinned.first)
            } else {
                SmartRecommendState.Failed
            }
        }
    }

    /** The screen took the ready answer; the row returns to its quiet state. */
    fun consumeSmartRecommend() {
        if (smartRecommendState is SmartRecommendState.Ready) {
            smartRecommendState = SmartRecommendState.Idle
        }
    }

    /** A stable key for one row of the list: its location id, else type and name. */
    fun locationQualityKey(location: ConnectLocation): String =
        location.connectLocationId?.locationId?.idStr
            ?: "${location.locationType}:${location.name}"

    /**
     * Asks the network which providers of [location] are the best right now.
     * Waits first while a connection is being established (custom build), so
     * every quality query — the sweep, a row's own test, the city picker's
     * check, the smart pick — leaves the session to the connect's own
     * requests until the window answers.
     */
    suspend fun findProvidersFor(
        location: ConnectLocation,
        count: Int,
    ): Result<Pair<List<ProviderQuality>, Long>> {
        awaitWhileConnecting()
        return LocationQualityTester.findProviders(
            device = deviceManager.device,
            location = location,
            count = count,
            requireModernProvider = deviceManager.performanceProfile?.postQuantumEncryption ?: false,
        )
    }

    /** Measures one location and lands its badge. */
    fun testLocationQuality(
        location: ConnectLocation,
        count: Int = LocationQualityTester.SWEEP_SAMPLE_COUNT,
    ) {
        val key = locationQualityKey(location)
        locationQualities[key] = LocationQualityState.Testing
        viewModelScope.launch {
            recordQuality(key, findProvidersFor(location, count))
        }
    }

    /** Measures every country of the list, a bounded few at a time. */
    fun testAllLocationQualities() {
        if (qualitySweepRunning) return
        val countries = connectCountries.toList()
        if (countries.isEmpty()) return
        qualitySweepJob?.cancel()
        Snapshot.withMutableSnapshot {
            locationQualities.clear()
            qualitySweepRunning = true
            qualitySweepDone = 0
            qualitySweepTotal = countries.size
        }
        qualitySweepJob = viewModelScope.launch {
            countries.forEach { country ->
                launch {
                    qualitySemaphore.withPermit {
                        // the gate lives inside findProvidersFor: a window
                        // being established holds every worker back until it
                        // answers, so the sweep never competes with the
                        // user's own connect (custom build)
                        val key = locationQualityKey(country)
                        locationQualities[key] = LocationQualityState.Testing
                        recordQuality(key, findProvidersFor(country, LocationQualityTester.SWEEP_SAMPLE_COUNT))
                        qualitySweepDone += 1
                    }
                }
            }
            qualitySweepRunning = false
        }
    }

    /**
     * Waits while a connection is being established (custom build): the
     * device wants a connection and the connect window holds no provider
     * yet and has not failed. Returns at once when the window is idle,
     * connected or failed — a failed window is the watchdog's to reconnect,
     * not the sweep's to wait on.
     */
    private suspend fun awaitWhileConnecting() {
        while (true) {
            val device = deviceManager.device ?: return
            if (!device.connectEnabled) return
            val window = device.windowStatus ?: return
            val establishing = window.providerStateAdded <= 0L && !window.failed
            if (!establishing) return
            delay(SWEEP_CONNECT_YIELD_MILLIS)
        }
    }

    // the automatic sweep runs once per process (custom build): the list
    // carries the network's own ranking the first time it opens, without a
    // tap, and every later sweep is the user's own
    private var autoQualitySweepDone = false

    /**
     * Starts the quality sweep on its own when the list first opens with
     * countries and nothing measured yet (custom build), once per process:
     * the locations order themselves by their real measured ping without the
     * test button being found first.
     */
    fun autoTestLocationQualitiesIfNeeded() {
        if (autoQualitySweepDone) return
        if (qualitySweepRunning) return
        if (locationQualities.isNotEmpty()) return
        if (connectCountries.isEmpty()) return
        autoQualitySweepDone = true
        testAllLocationQualities()
    }

    // one measured answer lands: the badge state and, with it, the network's
    // own round-trip time — the header keeps the BEST round trip the sweep
    // has paid (the cleanest sample, not the last straggler a concurrent
    // sweep answered slowest), which is the honest read of the answer time
    // this device's network really carries
    private fun recordQuality(key: String, result: Result<Pair<List<ProviderQuality>, Long>>) {
        val measured = result.getOrNull()
        Snapshot.withMutableSnapshot {
            if (measured != null) {
                networkRttMillis = if (networkRttMillis == null) {
                    measured.second
                } else {
                    minOf(networkRttMillis!!, measured.second)
                }
                locationQualities[key] = LocationQualityState.Measured(
                    LocationQuality.of(measured.first, measured.second),
                )
            } else {
                locationQualities[key] = LocationQualityState.Failed
            }
        }
    }

    // while the home screen shows, fetch the locations again so the selected
    // location's provider count follows the network
    private val refreshTicker = LocationsRefreshTicker(
        scope = viewModelScope,
        intervalMillis = LOCATIONS_REFRESH_INTERVAL_MILLIS,
        isFetching = { _filterLocationsState.value == FilterLocationsState.Loading },
        refresh = { refreshLocations() },
    )

    val setHomeVisible: (Boolean) -> Unit = { visible ->
        refreshTicker.setVisible(visible)
    }

    val filterLocations:(String) -> Unit = { search ->

        if (
            // we don't want to re-run the same query, if we're not in an error state
            (search != currentSearchQuery && _filterLocationsState.value != FilterLocationsState.Error) ||
            // but if we're in an error state, run the query
            _filterLocationsState.value == FilterLocationsState.Error)
        {
            currentSearchQuery = search
            locationsVc?.filterLocations(search)
        }
    }

    val getLocationColor: (String) -> Color = { color ->
        val hex = locationsVc?.getColorHex(color)
        if (hex != null) {
            try {
                Color(android.graphics.Color.parseColor("#$hex"))
            } catch (_: IllegalArgumentException) {
                Color.White
            }
        } else {
            Color.White
        }
    }

    private val makeConnectLocationCollection: (ConnectLocationList) -> Collection<ConnectLocation> = { list ->
        val locations = mutableListOf<ConnectLocation>()
        val n = list.len()

        for (i in 0 until n) {
            locations.add(list.get(i))
        }

        locations
    }

    private fun addFilteredLocationsListener(vc: LocationsViewController) {
        filteredLocationsSub = vc.addFilteredLocationsListener { filteredLocation, state ->
            viewModelScope.launch {
                if (locationsVc !== vc) {
                    return@launch
                }

                val newBestSearchMatches = mutableListOf<ConnectLocation>()
                val newConnectCountries = mutableListOf<ConnectLocation>()
                val newDevices = mutableListOf<ConnectLocation>()
                val newCities = mutableListOf<ConnectLocation>()
                val newRegions = mutableListOf<ConnectLocation>()

                filteredLocation?.let {
                    newBestSearchMatches.addAll(makeConnectLocationCollection(it.bestMatches))
                    newConnectCountries.addAll(makeConnectLocationCollection(it.countries))
                    newDevices.addAll(makeConnectLocationCollection(it.devices))
                    newCities.addAll(makeConnectLocationCollection(it.cities))
                    newRegions.addAll(makeConnectLocationCollection(it.regions))
                }

                Snapshot.withMutableSnapshot {
                    bestSearchMatches.clear()
                    bestSearchMatches.addAll(newBestSearchMatches)
                    connectCountries.clear()
                    connectCountries.addAll(newConnectCountries)
                    devices.clear()
                    devices.addAll(newDevices)
                    cities.clear()
                    cities.addAll(newCities)
                    regions.clear()
                    regions.addAll(newRegions)
                }

                FilterLocationsState.fromString(state)?.let {
                    _filterLocationsState.value = it
                }
            }
        }
    }

    init {
        processLifecycle.addObserver(this)
        controllerOwner.setForeground(
            processLifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        removeDeviceChangeListener = deviceManager.addDeviceChangeListener { device ->
            viewModelScope.launch {
                clearLocations()
                controllerOwner.setDevice(device)
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        controllerOwner.setForeground(true)
    }

    override fun onStop(owner: LifecycleOwner) {
        controllerOwner.setForeground(false)
    }

    private fun clearLocations() {
        _filterLocationsState.value = FilterLocationsState.Loading
        qualitySweepJob?.cancel()
        qualitySweepJob = null
        Snapshot.withMutableSnapshot {
            bestSearchMatches.clear()
            connectCountries.clear()
            devices.clear()
            cities.clear()
            regions.clear()
            // a device change ends the sweep and drops its badges
            locationQualities.clear()
            qualitySweepRunning = false
            qualitySweepDone = 0
            qualitySweepTotal = 0
            networkRttMillis = null
        }
    }

    private fun openLocationsViewController(device: DeviceLocal): LocationsViewController {
        val vc = device.openLocationsViewController()
        locationsVc = vc
        addFilteredLocationsListener(vc)
        vc.start()
        if (currentSearchQuery.isNotEmpty()) {
            vc.filterLocations(currentSearchQuery)
        }
        return vc
    }

    private fun closeLocationsViewController(
        device: DeviceLocal,
        vc: LocationsViewController,
    ) {
        filteredLocationsSub?.close()
        filteredLocationsSub = null
        vc.stop()
        device.closeViewController(vc)
        if (locationsVc === vc) {
            locationsVc = null
        }
    }

    override fun onCleared() {
        removeDeviceChangeListener?.invoke()
        removeDeviceChangeListener = null
        processLifecycle.removeObserver(this)
        controllerOwner.close()
        super.onCleared()
    }
}

enum class FilterLocationsState {
    Loading,
    Loaded,
    Error;

    companion object {
        fun fromString(value: String): FilterLocationsState? {
            return when (value.uppercase()) {
                "LOCATIONS_LOADING" -> Loading
                "LOCATIONS_LOADED" -> Loaded
                "LOCATIONS_ERROR" -> Error
                else -> null
            }
        }
    }
}

/**
 * The smart pick's row state (custom build): quiet, checking, one chosen
 * exit ready for the screen to connect to, or refused.
 */
sealed interface SmartRecommendState {
    data object Idle : SmartRecommendState
    data object Checking : SmartRecommendState
    data class Ready(val pinned: ConnectLocation) : SmartRecommendState
    data object Failed : SmartRecommendState
}

// one GET /network/provider-locations a minute while the home screen shows
const val LOCATIONS_REFRESH_INTERVAL_MILLIS = 60_000L
