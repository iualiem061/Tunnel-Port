package com.tunport.vpn.ui.connect

import com.bringyour.sdk.Api
import com.bringyour.sdk.ConnectLocation
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.FindProviders2Args
import com.bringyour.sdk.FindProvidersProvider
import com.bringyour.sdk.ProviderSpec
import com.bringyour.sdk.ProviderSpecList
import com.bringyour.sdk.Sdk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * The real, measured quality of one provider (one exit IP) of a location, as
 * the network itself measured it: find-providers2 with the speed rank mode
 * returns the providers the network's own speed tests scored — the same
 * numbers the network uses to route a speed window — so "which IP is better"
 * is answered with the strongest data the network carries, not a guess.
 *
 * Each provider is one distinct exit IP of the country, carrying the fields
 * the picker rows show: the speed-test estimate (Mbps), the tier band the
 * rank put it in (0 best), the proven address family, and the city it sits
 * in when the network knows it.
 */
data class ProviderQuality(
    /** the provider's client id, as the pinned connect needs it (Sdk.parseId) */
    val clientIdStr: String,
    /** 0 is the best band of the requested rank mode */
    val tier: Int,
    /** the network's measured speed of this provider, when it has a test */
    val estimatedMbps: Double?,
    /** "dualstack", "v4-only" or "v6-only"; empty when unproven */
    val ipFamily: String,
    /** the provider's own city, when the network knows it */
    val city: String,
    val region: String,
    val country: String,
    val countryCode: String,
    /** "region" or "country" when the provider was found outside the
     * requested city because that city held no admitted provider */
    val match: String,
) {
    val isBest: Boolean get() = tier <= 0
}

/** One measured location: the best of its providers, the network's own
 * answer time, and the real round trip this device paid to reach it. */
data class LocationQuality(
    /** the best tier among the sampled providers (0 best) */
    val bestTier: Int,
    /** the highest measured speed among them, when any has a test */
    val bestMbps: Double?,
    /** how many providers the sample carried */
    val providerCount: Int,
    /** the real round-trip milliseconds this device measured for the
     * location's discovery answer (custom build): what the rows sort by */
    val rttMillis: Long? = null,
) {
    companion object {
        fun of(providers: List<ProviderQuality>, rttMillis: Long? = null): LocationQuality {
            val bestTier = providers.minOfOrNull { it.tier } ?: -1
            val bestMbps = providers
                .filter { it.estimatedMbps != null }
                .maxOfOrNull { it.estimatedMbps!! }
            return LocationQuality(
                bestTier = bestTier,
                bestMbps = bestMbps,
                providerCount = providers.size,
                rttMillis = rttMillis,
            )
        }
    }
}

/** The sweep's per-location readout, badge first: not tested yet, away, or measured. */
sealed interface LocationQualityState {
    data object NotTested : LocationQualityState
    data object Testing : LocationQualityState
    data class Measured(val quality: LocationQuality) : LocationQualityState
    data object Failed : LocationQualityState
}

/**
 * The quality tester: find-providers2 against the network's own speed-test
 * ranking, bridged to a suspend call (the sdk reports on its own thread; the
 * continuation resumes on it, and every value is copied out of the gomobile
 * objects before it answers — an exception thrown out of the callback cannot
 * cross JNI and aborts the process).
 *
 * The first call of a check is also timed end to end, which reads as the
 * network's real answer time from this device (the round trip the app's own
 * traffic pays to reach the network's servers), shown beside the badges.
 */
object LocationQualityTester {

    // the sample size of one country check: enough to fill the picker's
    // per-city groups and to rank the best exits, one request
    const val COUNTRY_SAMPLE_COUNT = 60

    // the sweep over the list's countries samples fewer: the badge only
    // needs the best few of each country
    const val SWEEP_SAMPLE_COUNT = 4

    // how many countries the sweep asks at once: enough to finish a list
    // quickly, few enough to stay polite to the api
    const val SWEEP_CONCURRENCY = 6

    // the smart pick asks the network for its own best exits anywhere: a
    // short ranked list is all it needs to pin the one at the top
    const val SMART_RECOMMEND_COUNT = 12

    /**
     * Asks the network for [count] providers of [location] ranked by its own
     * speed tests. Returns the providers in the network's order (best band
     * first) together with the real elapsed millis of the round trip.
     */
    suspend fun findProviders(
        device: DeviceLocal?,
        location: ConnectLocation,
        count: Int,
        requireModernProvider: Boolean = false,
    ): Result<Pair<List<ProviderQuality>, Long>> = withContext(Dispatchers.IO) {
        val api: Api = device?.api ?: return@withContext Result.failure(IllegalStateException("no device"))
        val started = android.os.SystemClock.elapsedRealtime()

        val providers = suspendCancellableCoroutine { continuation ->
            val args = FindProviders2Args()
            val specs = ProviderSpecList()
            val spec = ProviderSpec()
            // a city, region or country spec: the network ranks the
            // providers it holds for exactly that scope
            spec.locationId = location.connectLocationId?.locationId
                ?: location.cityLocationId
                ?: location.regionLocationId
                ?: location.countryLocationId
            specs.add(spec)
            args.specs = specs
            // gomobile binds go's int as long
            args.count = count.toLong()
            args.rankMode = Sdk.RankModeSpeed
            if (requireModernProvider) {
                args.requireModernProvider = true
            }

            api.findProviders2(args) { result, err ->
                // copied off the gomobile objects here, off the sdk's thread
                val copied: Result<List<ProviderQuality>> = runCatching {
                    if (err != null) throw err
                    val list = result?.providerStats
                        ?: throw IllegalStateException("no providers in the answer")
                    val n = list.len()
                    (0 until n).mapNotNull { i -> providerQualityOf(list.get(i)) }
                }
                if (continuation.isActive) {
                    continuation.resume(copied)
                }
            }
        }

        providers.map { it to (android.os.SystemClock.elapsedRealtime() - started) }
    }

    /**
     * Asks the network for its own best exits anywhere — the BestAvailable
     * spec, ranked by the network's speed tests — and pins the connection to
     * the single best one. Returns the pinned location with a display name,
     * together with the real elapsed millis of the round trip.
     */
    suspend fun findBestAvailable(
        device: DeviceLocal?,
        count: Int,
        requireModernProvider: Boolean = false,
    ): Result<Pair<ConnectLocation, Long>> = withContext(Dispatchers.IO) {
        val api: Api = device?.api ?: return@withContext Result.failure(IllegalStateException("no device"))
        val started = android.os.SystemClock.elapsedRealtime()

        val providers = suspendCancellableCoroutine { continuation ->
            val args = FindProviders2Args()
            val specs = ProviderSpecList()
            val spec = ProviderSpec()
            // the network's own pick: no location asked for, the best it has
            spec.bestAvailable = true
            specs.add(spec)
            args.specs = specs
            // gomobile binds go's int as long
            args.count = count.toLong()
            args.rankMode = Sdk.RankModeSpeed
            if (requireModernProvider) {
                args.requireModernProvider = true
            }

            api.findProviders2(args) { result, err ->
                // copied off the gomobile objects here, off the sdk's thread
                val copied: Result<List<ProviderQuality>> = runCatching {
                    if (err != null) throw err
                    val list = result?.providerStats
                        ?: throw IllegalStateException("no providers in the answer")
                    val n = list.len()
                    (0 until n).mapNotNull { i -> providerQualityOf(list.get(i)) }
                }
                if (continuation.isActive) {
                    continuation.resume(copied)
                }
            }
        }

        providers.fold(
            onSuccess = { list ->
                // the network's order is the ranking; the first admitted
                // provider is the best exit it holds right now
                val best = list.firstOrNull()
                    ?: return@fold Result.failure<Pair<ConnectLocation, Long>>(IllegalStateException("no best provider"))
                val fallbackName = best.country.ifBlank {
                    best.countryCode.ifBlank { "UR" }
                }
                val pinned = pinnedLocation(best, fallbackName)
                    ?: return@fold Result.failure<Pair<ConnectLocation, Long>>(IllegalStateException("unparsable provider id"))
                Result.success(pinned to (android.os.SystemClock.elapsedRealtime() - started))
            },
            onFailure = { Result.failure(it) },
        )
    }

    /** Reads one gomobile provider into a plain value; a row without a client id is dropped. */
    private fun providerQualityOf(provider: FindProvidersProvider): ProviderQuality? {
        val clientIdStr = provider.clientId?.idStr ?: return null
        val location = provider.location
        return ProviderQuality(
            clientIdStr = clientIdStr,
            tier = provider.tier.toInt(),
            estimatedMbps = if (provider.hasEstimatedBytesPerSecond) {
                provider.estimatedBytesPerSecond / 1_000_000.0
            } else {
                null
            },
            ipFamily = provider.ipFamily.orEmpty(),
            city = location?.city.orEmpty(),
            region = location?.region.orEmpty(),
            country = location?.country.orEmpty(),
            countryCode = location?.countryCode.orEmpty(),
            match = provider.match.orEmpty(),
        )
    }

    /**
     * Builds the pinned location that connects to exactly one provider — one
     * chosen exit IP — the same fixed client-id path the "stay on this exit"
     * connection uses, so a picked IP is honored, not re-discovered.
     */
    fun pinnedLocation(provider: ProviderQuality, fallbackName: String): ConnectLocation? {
        val clientId = try {
            Sdk.parseId(provider.clientIdStr)
        } catch (_: Exception) {
            return null
        }
        val location = ConnectLocation()
        val locationId = com.bringyour.sdk.ConnectLocationId()
        locationId.clientId = clientId
        location.connectLocationId = locationId
        location.name = provider.city.ifBlank { fallbackName }
        location.city = provider.city
        location.region = provider.region
        location.country = provider.country
        location.countryCode = provider.countryCode
        location.locationType = Sdk.LocationTypeCity
        // a public exit, not one of the user's own devices
        location.networkPeer = false
        return location
    }

    /** The provider's speed as the rows show it, e.g. "24 Mbps"; null when unproven. */
    fun speedLabel(mbps: Double?): String? =
        mbps?.let { if (it >= 100.0) "${it.roundToInt()} Mbps" else "%.1f Mbps".format(it) }
}

/**
 * The tier a location's best provider sits in, as the badge reads it: the
 * network's own band of that scope (0 best), so the same word means the same
 * quality everywhere it shows.
 */
fun locationTierLabelKey(tier: Int): String = when {
    tier <= 0 -> "excellent"
    tier == 1 -> "good"
    tier == 2 -> "fair"
    else -> "congested"
}

/**
 * The real round trip's bucket, as the ping chip colors it (custom build):
 * 0 fast, 1 middling, 2 far. Pure, for tests; the rows map the bucket onto
 * the theme's success / warning / danger tones.
 */
fun locationPingBucket(rttMillis: Long): Int = when {
    rttMillis < 120L -> 0
    rttMillis < 220L -> 1
    else -> 2
}
