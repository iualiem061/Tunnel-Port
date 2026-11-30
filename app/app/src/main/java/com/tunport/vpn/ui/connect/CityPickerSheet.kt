package com.tunport.vpn.ui.connect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.FoldSafeModalBottomSheet
import com.tunport.vpn.ui.components.RoundedFlag
import com.tunport.vpn.ui.components.URButton
import com.tunport.vpn.ui.components.ButtonStyle
import com.tunport.vpn.ui.components.bouncyClick
import com.tunport.vpn.ui.components.countryDisplayName
import com.tunport.vpn.ui.components.rememberRoundedCountryFlag
import com.tunport.vpn.ui.components.entrance
import com.tunport.vpn.ui.theme.AppTheme
import com.bringyour.sdk.ConnectLocation
import kotlinx.coroutines.launch

/** The sentinel city of providers the network placed in no city. */
private const val OTHER_CITY = "\u0000other"

/** One country check's answer, grouped for the sheet's rows. */
private data class CityGroup(
    val city: String,
    val providers: List<ProviderQuality>,
) {
    val bestTier: Int get() = providers.minOfOrNull { it.tier } ?: -1
    val bestMbps: Double? get() = providers.filter { it.estimatedMbps != null }.maxOfOrNull { it.estimatedMbps!! }
}

/** The sheet's check: away, answered, or refused. */
private sealed interface CityCheckState {
    data object NotChecked : CityCheckState
    data object Checking : CityCheckState
    data class Done(val groups: List<CityGroup>, val bestProvider: ProviderQuality?, val rttMillis: Long?) : CityCheckState
    data object Failed : CityCheckState
}

/**
 * The country's city-and-IP picker (custom build): every country carries
 * several servers and exit IPs, so the sheet shows its cities, checks which
 * IP the network's own speed tests scored best right now, lets the user pick
 * a city's IP by hand — one tap connects to exactly that exit — or hands the
 * choice to the smart pick, which takes the best of the check.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerSheet(
    country: ConnectLocation,
    cities: List<ConnectLocation>,
    networkRttMillis: Long?,
    findProviders: suspend (ConnectLocation, Int) -> Result<Pair<List<ProviderQuality>, Long>>,
    onConnectScope: (ConnectLocation) -> Unit,
    onConnectPinned: (ConnectLocation) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val countryName = locationDisplayName(country)

    var checkState by remember(country.connectLocationId) { mutableStateOf<CityCheckState>(CityCheckState.NotChecked) }
    var expandedCity by remember(country.connectLocationId) { mutableStateOf<String?>(null) }

    // runs the country check when it has not run, and answers its providers
    fun ensureChecked(onAnswer: (List<ProviderQuality>?) -> Unit) {
        when (val state = checkState) {
            is CityCheckState.Done -> onAnswer(state.groups.flatMap { it.providers })
            is CityCheckState.Checking -> Unit
            else -> {
                checkState = CityCheckState.Checking
                scope.launch {
                    val answer = findProviders(country, LocationQualityTester.COUNTRY_SAMPLE_COUNT).getOrNull()
                    val providers = answer?.first
                    checkState = if (providers == null) {
                        CityCheckState.Failed
                    } else {
                        CityCheckState.Done(
                            groups = groupByCity(providers),
                            bestProvider = providers.minWithOrNull(compareBy { it.tier }),
                            rttMillis = answer.second,
                        )
                    }
                    onAnswer(providers)
                }
            }
        }
    }

    FoldSafeModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.bg,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .heightIn(max = 640.dp),
        ) {
            // the country's own row: its flag, its localized name, its count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rememberRoundedCountryFlag(country.countryCode)?.let { flagRes ->
                    RoundedFlag(
                        imageResourceId = flagRes,
                        height = 32.dp,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        countryName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (country.providerCount > 0) {
                        Text(
                            pluralStringResource(
                                id = R.plurals.provider_count,
                                count = country.providerCount,
                                country.providerCount,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.textMuted,
                        )
                    }
                }
            }

            // what this sheet does, in one line
            Text(
                stringResource(id = R.string.city_picker_note),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.textMuted,
                modifier = Modifier.padding(vertical = 8.dp),
            )

            // the two ways to choose: the smart pick takes the check's best,
            // the check fills the rows so the user can pick by hand. While
            // the check runs the spinner takes the icon's own slot — a clean
            // swap in place, never an overlay over the words (custom build).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                URButton(
                    onClick = {
                        ensureChecked { providers ->
                            val best = providers?.firstOrNull()
                            if (best != null) {
                                LocationQualityTester.pinnedLocation(best, countryName)?.let { pinned ->
                                    onConnectPinned(pinned)
                                    onDismiss()
                                }
                            }
                        }
                    },
                    style = ButtonStyle.PRIMARY,
                    modifier = Modifier
                        .weight(1f)
                        .entrance(0),
                ) { textStyle ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (checkState is CityCheckState.Checking) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                trackColor = Color.Transparent,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(id = R.string.city_picker_smart), style = textStyle, maxLines = 1)
                    }
                }
                URButton(
                    onClick = { ensureChecked {} },
                    style = ButtonStyle.OUTLINE,
                    borderColor = AppTheme.accentAlt,
                    modifier = Modifier
                        .weight(1f)
                        .entrance(1),
                ) { textStyle ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (checkState is CityCheckState.Checking) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = AppTheme.accentAlt,
                                trackColor = Color.Transparent,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.NetworkCheck,
                                contentDescription = null,
                                tint = AppTheme.accentAlt,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(id = R.string.city_picker_check_best),
                            style = textStyle.copy(fontSize = textStyle.fontSize * 0.72f),
                            color = AppTheme.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // the network's real answer time, read while the check ran
            val rtt = (checkState as? CityCheckState.Done)?.rttMillis ?: networkRttMillis
            if (rtt != null) {
                Text(
                    stringResource(id = R.string.network_rtt, rtt),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppTheme.textMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            when (val state = checkState) {
                is CityCheckState.Checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            color = AppTheme.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            stringResource(id = R.string.city_picker_checking),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.textMuted,
                        )
                    }
                }

                is CityCheckState.Failed -> {
                    Text(
                        stringResource(id = R.string.city_picker_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                    )
                }

                else -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = AppTheme.textFaint)
                    Spacer(modifier = Modifier.height(4.dp))

                    // the whole country, as the row's own click connects
                    ScopeRow(
                        title = stringResource(id = R.string.city_picker_connect_country),
                        icon = { tint ->
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            onConnectScope(country)
                            onDismiss()
                        },
                        index = 0,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // the country's cities: from the list model before the
                    // check, badged and openable once it answered
                    if (cities.isNotEmpty()) {
                        Text(
                            stringResource(id = R.string.cities),
                            style = MaterialTheme.typography.labelMedium,
                            color = AppTheme.textMuted,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }

                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        val done = state as? CityCheckState.Done

                        val rows: List<CityRow> = buildCityRows(cities, done?.groups)

                        itemsIndexed(rows, key = { index, row -> "$index:${row.city}" }) { index, row ->
                            Column(
                                modifier = Modifier
                                    .animateContentSize()
                                    .entrance(index.coerceAtMost(8)),
                            ) {
                                CityRowUi(
                                    row = row,
                                    expanded = expandedCity == row.city,
                                    onToggle = {
                                        // a first tap on an unchecked sheet runs
                                        // the check, then opens the city
                                        if (done == null) {
                                            ensureChecked {}
                                            expandedCity = row.city
                                        } else if (expandedCity == row.city) {
                                            expandedCity = null
                                        } else {
                                            expandedCity = row.city
                                        }
                                    },
                                )
                                AnimatedVisibility(
                                    visible = expandedCity == row.city && row.providers.isNotEmpty(),
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                ) {
                                    // the exit IPs stack with one standard
                                    // step between them — a quiet table, the
                                    // same rhythm on every row
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        row.providers.forEachIndexed { providerIndex, provider ->
                                            ProviderIpRow(
                                                provider = provider,
                                                index = providerIndex,
                                                isCountryBest = done?.bestProvider?.clientIdStr == provider.clientIdStr,
                                                onClick = {
                                                    LocationQualityTester.pinnedLocation(
                                                        provider,
                                                        fallbackName = row.city,
                                                    )?.let { pinned ->
                                                        onConnectPinned(pinned)
                                                        onDismiss()
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }
}

/** A city row of the sheet: the list model's city, or a group the check found. */
private data class CityRow(
    val city: String,
    val providerCount: Int,
    val providers: List<ProviderQuality> = listOf(),
    val bestTier: Int? = null,
    val bestMbps: Double? = null,
)

/** Merges the list model's cities with the check's per-city groups, by name. */
private fun buildCityRows(cities: List<ConnectLocation>, groups: List<CityGroup>?): List<CityRow> {
    if (cities.isEmpty() && groups == null) return emptyList()
    val rows = mutableListOf<CityRow>()
    val unmatched = (groups ?: emptyList()).toMutableList()
    for (city in cities) {
        val group = unmatched.firstOrNull { it.city.equals(city.name, ignoreCase = true) }
        if (group != null) {
            unmatched.remove(group)
            rows.add(
                CityRow(
                    city = city.name,
                    providerCount = city.providerCount,
                    providers = group.providers,
                    bestTier = group.bestTier,
                    bestMbps = group.bestMbps,
                ),
            )
        } else {
            rows.add(CityRow(city = city.name, providerCount = city.providerCount))
        }
    }
    // groups the list model did not carry — a city the network answered with
    // that the list's own fetch did not name — keep them, badged as measured
    for (group in unmatched) {
        rows.add(
            CityRow(
                city = group.city,
                providerCount = group.providers.size,
                providers = group.providers,
                bestTier = group.bestTier,
                bestMbps = group.bestMbps,
            ),
        )
    }
    return rows
}

/** Groups a check's providers by their own city; the blank city reads as "Other". */
private fun groupByCity(providers: List<ProviderQuality>): List<CityGroup> =
    providers
        .groupBy { it.city.ifBlank { "\u0000other" } }
        .map { (city, cityProviders) -> CityGroup(city = city, providers = cityProviders) }
        .sortedWith(compareBy({ it.bestTier }, { -it.providers.size }))

@Composable
private fun ScopeRow(
    title: String,
    icon: @Composable (Color) -> Unit,
    onClick: () -> Unit,
    index: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bouncyClick { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .entrance(index),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon(AppTheme.textMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AppTheme.textMuted,
        )
    }
}

@Composable
private fun CityRowUi(
    row: CityRow,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    // the tier words resolved here, so the badge label builds from a pure map
    val resolvedTierWords = mapOf(
        "excellent" to stringResource(id = R.string.quality_excellent),
        "good" to stringResource(id = R.string.quality_good),
        "fair" to stringResource(id = R.string.quality_fair),
        "congested" to stringResource(id = R.string.quality_congested),
    )
    val displayCity = if (row.city == OTHER_CITY) {
        stringResource(id = R.string.city_other)
    } else {
        row.city
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bouncyClick { onToggle() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // the city's mark: a small dot in the tier's color when measured,
        // the app's quiet accent otherwise
        val dotColor = row.bestTier?.let { locationTierColor(it) } ?: AppTheme.textFaint
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                displayCity,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                pluralStringResource(
                    id = R.plurals.provider_count,
                    count = row.providerCount,
                    row.providerCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.textMuted,
            )
        }
        if (row.bestTier != null) {
            LocationQualityBadge(
                label = locationTierLabel(
                    tier = row.bestTier,
                    bestMbps = row.bestMbps,
                    word = { key -> resolvedTierWords[key] ?: key },
                ),
                color = locationTierColor(row.bestTier),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = if (expanded) {
                Icons.Filled.KeyboardArrowDown
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = null,
            tint = AppTheme.textMuted,
        )
    }
}

/** One exit IP of the check, one clean row of the sheet's table (custom
 *  build): every row reads the same way — the name alone on the first line
 *  with the recommended mark beside it when the network scored this IP the
 *  country's best, the address under it, and the address family and the
 *  measured speed at the row's end. The leading column is the same width
 *  on every row, so the names, the addresses and the pills line up in
 *  columns down the sheet — nothing staggers, nothing clips. A tap connects
 *  to exactly this exit. */
@Composable
private fun ProviderIpRow(
    provider: ProviderQuality,
    index: Int,
    isCountryBest: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppTheme.textFaint.copy(alpha = 0.10f))
            .bouncyClick { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .entrance(index.coerceAtMost(6)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
        ) {
            // the name line: the row's own name, and the recommended mark
            // beside it — same line, same baseline, every row
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(id = R.string.city_picker_ip_row, index + 1),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isCountryBest) {
                    Spacer(modifier = Modifier.width(8.dp))
                    // the recommended mark: a bold pill in the accent, the
                    // network's own best of this country's check
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppTheme.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = stringResource(id = R.string.city_picker_recommended),
                            tint = AppTheme.accent,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            stringResource(id = R.string.city_picker_recommended),
                            style = MaterialTheme.typography.labelSmall,
                            color = AppTheme.accent,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                shortId(provider.clientIdStr),
                style = MaterialTheme.typography.labelSmall.copy(
                    // a network id reads left to right, also on a Persian
                    // interface (the app's convention for ids and codes)
                    textDirection = TextDirection.Ltr,
                ),
                color = AppTheme.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!provider.ipFamily.isBlank()) {
            Text(
                familyLabel(provider.ipFamily),
                style = MaterialTheme.typography.labelSmall,
                color = AppTheme.textMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppTheme.textFaint.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        LocationQualityBadge(
            label = LocationQualityTester.speedLabel(provider.estimatedMbps)
                ?: tierWord(locationTierLabelKey(provider.tier)),
            color = locationTierColor(provider.tier),
        )
    }
}

@Composable
private fun tierWord(key: String): String = when (key) {
    "excellent" -> stringResource(id = R.string.quality_excellent)
    "good" -> stringResource(id = R.string.quality_good)
    "fair" -> stringResource(id = R.string.quality_fair)
    else -> stringResource(id = R.string.quality_congested)
}

private fun familyLabel(ipFamily: String): String = when (ipFamily) {
    "dualstack" -> "v4+v6"
    "v4-only" -> "IPv4"
    "v6-only" -> "IPv6"
    else -> ipFamily
}

private fun shortId(clientIdStr: String): String =
    if (clientIdStr.length <= 10) clientIdStr else clientIdStr.take(4) + "…" + clientIdStr.takeLast(4)
