# Custom build notes — TunPort VPN (TPORT)

This is **TunPort VPN**, a fully rebranded custom build (official brand
**TUNPORT**, display name *TunPort VPN*, conceptual name *Tunnel Port*,
slogan *Your Private Gateway*, short identifier **TPORT**, technical id
`tunport`). It is a distinct app from the upstream build it derives from:
its own package name (`com.tunport.vpn`), its own name, icon and brand, and
its own versioning. The changes below were applied on top of upstream
`main` (2026-11-24).

## What changed

1. **Sign-in** — the login screen offers only **Create Instant Account**
   (instant, seedphrase-backed account). SSO (Google/Apple), wallet sign-ins
   (Solana, Bittensor), the auth-code and seedphrase tiles, the email field
   and the network API selector were removed from the login screen
   (the underlying flows remain in the code but are unreachable).
2. **No subscriptions** — every purchase and plan surface is gone: the
   upgrade route and screens, plan cards, Get Pro/Get Plus banners, gift
   and redeem-code UI, purchase dialogs and the onboarding sales funnel.
   Data still refreshes with the daily free grant.
3. **Three tabs + navigation styles** — the bottom bar is Connect, Account
   and **IP check** (v2026.11.26-4), with three selectable styles in
   **Settings → Navigation style** (سبک ناوبری): the classic full-width
   suite (default; bar on phones, rail on wide windows), a floating
   **Morphing** pill bar whose highlight glides between tabs with a spring
   while the chosen icon pops, and an icon-only floating **Capsule** whose
   circular fill springs in and whose name pill swaps with a soft slide
   (v2026.11.27-1). The vertical **Side Dock** of v2026.11.26-4 was
   **removed** at the owner's request — a saved Side Dock choice falls back
   to Classic. Tab switches crossfade with a whisper of scale (all styles).
   Leaderboard, Earnings/Top 200, Referrals, Support/Feedback and Balance
   codes screens and their entries were removed.
4. **Locations** — country rows show the **full flag** (the standard
   flagcdn art at its true aspect ratio, kept un-cropped) in a **rounded
   rectangle** (28dp tall, 6dp corners, hairline border — v2026.11.26-4;
   the v3 center-square-crop circles were replaced at the owner's request):
   `res/drawable/flag_*.webp`, 252 of 265 codes; the residual
   non-ISO/retired codes keep the colored circle. Best available shows a
   globe, and the connect screen's location card shows the **selected
   country's flag** instead of the globe. The per-country ping test was
   **removed**: the sdk names a regional resolver endpoint for only a
   handful of countries (cn/ru/ir/kz), so a pre-connection "real latency"
   test cannot cover the list's countries.
5. **Persian (فارسی) + language picker** — full fa translation
   (res/values-fa), per-app language selection (Settings → Language) with
   **System default** and every shipped language, applied through
   AppCompatDelegate with `autoStoreLocales`, plus `locales_config` for
   Android 13+ per-app language settings.
6. **Dark-only appearance** — the app is always dark (the light/system
   modes and the Settings → Appearance picker shipped in v2026.11.26-2
   were reverted at the owner's request; the AppTheme semantic tokens stay
   and now always resolve to the dark palette).

7. **Social channels** — Account lists the network's **Telegram**
   (t.me/Aliem_061) and **Instagram** (instagram.com/Aliem061) channels,
   each row with the platform's own glyph in its brand color.
8. **Smaller APK** — the release build shrinks unused code and resources
   (R8 tree-shaving with names kept for the Go JNI bridge, and resource
   shrinking), and the GitHub release attaches the per-ABI APKs
   (arm64-v8a, armeabi-v7a) beside the universal one.
9. **No client-side paywalls** — every location in the network's provider
   list is selectable (the app has no plan gate), and the only account
   limits left are the ones the TunPort **servers** enforce (bandwidth
   balance, device count), which the app cannot and does not try to
   bypass.
10. **Right-to-left layout (v2026.11.26-4)** — when the running locale is
    an RTL language (fa, ar, …), the whole app lays out right-to-left: rows
    mirror (labels at the right, chevrons and values at the left), lists
    scroll from the right, and Persian text aligns right. Technical strings
    — the social handles, the post-quantum identity key hash and client
    id, and the public IP — pin themselves as clean left-to-right runs
    (`TextDirection.Ltr`), so their characters never reorder.
11. **IP check tab (v2026.11.26-4)** — a third tab showing the app's own
    connection state (connected / connecting / disconnected, with the
    selected location and its flag) and the **public IP** with the location
    and ISP the internet reads it from (ipwho.is, api.ipify.org as the
    IP-only fallback; the read travels the tunnel while connected, so it
    names the exit node), with a re-read button.
12. **Settings trimmed (v2026.11.26-4)** — the **stay-in-touch** section
    (product-updates email preference, support email, Discord, DePIN Hub)
    was removed at the owner's request; the social channels stay in the
    Account tab. The **Use WireGuard / SOCKS / HTTPS proxy** row was also
    removed (v2026.11.27-1).
13. **VLESS relay servers (v2026.11.27-1)** — Settings → VLESS gained a
    **relay library**: the current server can be saved under its name, and
    any number of servers can be imported at once from pasted `vless://`
    links **or a subscription** — a URL whose body is the list, plain or
    base64 (fetched in-app, capped at 200, duplicates skipped, each named
    by its `#fragment` remark or its address). Tapping a saved server
    activates it at once (its link fills the form and is saved to the
    space, which applies it live), the active one carries a badge, and a
    row's trash icon removes it. The library persists in the app's
    preferences and survives restarts.
14. **App-wide motion (v2026.11.27-1)** — one soft motion kit
    (`ui/components/Motion.kt`) is shared by every screen: a press bounce
    on every button and tappable row (URButton, settings rows, the location
    selector and list rows, social rows, the nav bars, the IP check's
    re-read pill, VLESS rows), a staggered fade-and-rise cascade on
    sections and pickers (settings sections, language and navigation-style
    lists, the VLESS card, the login screen, the IP check cards), breathing
    status dots, crossfading values (connection state, public IP), sliding
    name pills, animated list placement (location rows), size-follows-
    content cards, and haptic ticks on tab taps — the "soft, clean, smooth"
    pass the owner asked for, everywhere.
15. **Relays hub removed (v2026.11.28-1)** — the shared relay network and the
    relays hub shipped in v2026.11.27-2 were **removed** at the owner's
    request; the fetch/caching/RTT machinery went with it. In its place,
    Settings carries a **Proxy mode** row (حالت پروکسی) that opens the VLESS
    proxy settings — the enable switch, the pasted `vless://` link, the
    manual form, and the saved-servers library (import links or a
    subscription, tap to activate, badge on the active one). The screen's
    title reads **Proxy mode**; the library is "saved servers".
16. **Page transitions (v2026.11.27-2)** — every page change now animates
    softly: forward navigation slides the page in from the trailing edge
    (the edge the reading direction travels toward — mirrored for RTL
    Persian) with a spring settle and a quiet fade while the covered page
    slips toward the leading edge; back navigation mirrors it. The three
    top tabs keep their quiet crossfade. The screen-switch animation the
    owner asked for, without a hard cut anywhere.
17. **Settings copy (v2026.11.27-2)** — the navigation-style row lost its
    label ("سبک ناوبری"): the row now shows the style's name (e.g.
    "کلاسیک") with its own note ("the look of the bottom bar"), and the
    picker sheet lost its title too, so the two words appear nowhere.
18. **Two more navigation styles (v2026.11.28-1)** — beside Classic,
    Morphing and Capsule, Settings → the navigation-style row now offers
    **Neon** (نئون): a floating icon bar whose selected tab carries a soft
    neon aura of light that breathes and glides from tab to tab with the
    same springy glide, and **Bubble** (حبابی): a floating bar of round
    bubbles where the chosen one inflates with a springy overshoot into a
    pill carrying the tab's name inside, lifting a touch above its
    siblings. Five styles in all, each with its press bounce and haptic
    tick.
19. **Every location lists without a search (v2026.11.28-1)** — the
    network's provider-locations answer carries regions and cities too,
    but the SDK's grouping showed them only while searching (the reason
    most of the 108 locations were invisible until searched). The build's
    workflow patches the SDK at the pinned ref so the idle list shows
    **every country, region and city** the network carries, each row with
    the country's **full flag** (regions included, all one treatment),
    country rows named in the app's language («آلمان» on a Persian
    interface), a line under the search box counting the locations
    (۱۰۸ لوکیشن), and a **refresh-servers** button that re-asks the
    network and spins while the answer is away. The connect card's
    location row and the ip check's selected-location line read the same
    localized name as the list.
20. **Persian plurals (v2026.11.28-1)** — the fa translation shipped no
    plurals, so every plural string fell back to English inside the
    Persian UI ("1 provider" and friends). values-fa now carries the
    Persian forms of every plural the base file declares (39 + the new
    locations count), and the two English style names in the picker read
    Persian: مورفینگ and کپسول.
21. **Real measured location quality (v2026.11.30-1)** — beside the
    locations count a **test-latency** button (the speedometer glyph)
    sweeps every country of the list and asks the network itself which
    of its providers are best right now — find-providers2 with the
    speed rank, the same continuous speed-test data the network routes
    a speed window by, which is the strongest quality signal it carries.
    Each measured row then shows a badge in the tier's color with the
    tier word and the best measured speed («عالی · ۲۴ Mbps»), pulsing
    pink while its check is away, and the count line reads the network's
    real answer time in milliseconds («۱۰۸ لوکیشن · تاخیر شبکه ۸۵
    میلی‌ثانیه») — the round trip this device pays to reach the
    network's servers, timed while the check ran. The sweep runs a
    bounded six requests at a time and its progress counts up in the
    count line («بررسی ۱۲ از ۶۴…»).
22. **The city-and-IP picker (v2026.11.30-1)** — every country row now
    carries a city glyph that opens its picker sheet: the country's
    cities with their provider counts, a **check-the-best-IP** button
    that asks the network to rank that country's exit IPs by its own
    speed tests, and a **smart pick** button that takes the check's best
    IP and connects to it in one tap. A tapped city unfolds its exit
    IPs — each row with its measured speed, its address family (IPv4 /
    IPv6 / both) and its short network id, the country's best wearing
    the medal — and one more tap connects to exactly that exit IP, the
    same fixed client-id connection "stay on this exit" uses, so the
    picked IP is honored rather than re-discovered. A whole-country row
    connects to the full scope as the list row's own click always did,
    and when a city holds no admitted provider the network's answer
    still groups what it found, so nothing reads empty without a reason.
23. **The build's hidden signature (v2026.11.30-1)** — the build carries
    «ادیت شده توسط aliem» as a hidden layer: seven taps on the version
    number in Settings reveal it once, a hidden string resource and a
    hidden `aliem.build` asset file carries it inside the package, and the
    manifest carries it as metadata nothing in the app displays.
24. **Light mode and a coordinated palette (v2026.11.30-2)** — Settings
    gained an **Appearance** row (match the system / light / dark, applied
    live through a stored preference). The theme grew its light half: a
    paper ground, white cards, ink text, and the brand's accents and status
    colors taking the deeper stops of their own ramps so tier words, status
    dots and the connect button's rings read as loudly at noon as they did
    at midnight. The status bar's icon contrast follows the palette, and
    the screens the user lives in — connect, locations, city picker, ip
    check, settings, account — read the palette through the theme's own
    tokens instead of fixed dark-era constants.
25. **One navigation (v2026.11.30-2)** — the four floating navigation styles
    (morphing, capsule, neon, bubble) are gone; the classic full-width bar
    on phones and the rail on wide windows is the app's one navigation, and
    the Settings row that picked between them is gone with them.
26. **The locations list, recomposed (v2026.11.30-2)** — every location
    row is now a roomy two-line card: the flag spanning both lines on the
    left, the country's name alone on the first line, and the whole second
    line carrying the meta — the server count, the scope's marks, the
    measured-quality badge — with the selected row told by its accent
    border and check. The list's sections carry quiet headers, and nothing
    crowds anything anymore.
27. **Recommended locations and IP (v2026.11.30-2)** — the locations
    screen opens with a **پیشنهادی** section: the best-available row it
    always had, joined by a **smart pick** row that asks the network for
    its own best exits anywhere (the BestAvailable spec, ranked by the
    network's real speed tests) and connects to exactly the one at the
    top. In the city picker, the country's best exit IP now wears a
    «پیشنهادی» pill in the accent, beside its measured speed.
28. **The latency-test glyph (v2026.11.30-2)** — the quality sweep's button
    and the city picker's check button draw the network-check glyph (the
    system's own latency mark) instead of the speedometer that read as
    nothing in particular.
29. **The IP check, made real (v2026.11.30-2)** — the ip check tab now
    reads the public IP **through the tunnel itself**: a TCP+TLS
    connection dialed by the SDK's direct-socket API through the device's
    packet path, which the app's own VPN self-exclusion cannot bypass, so
    while connected it answers with the exit node's real address — the
    exact address the internet sees — labeled «از مسیر تونل». A second
    card shows the direct read («آی‌پی بدون فیلترشکن») for the comparison
    the page exists for. Before this, the app's own exclusion from its
    VPN meant the check always answered with the ISP's address even while
    connected.
30. **Hotspot sharing (v2026.11.30-2)** — a real, no-root way to share
    the connection with the phones on this phone's hotspot: a combined
    SOCKS5 + HTTP CONNECT proxy server inside the app (one port, protocol
    sniffed from the first byte, no-auth, both CONNECT and plain
    proxying), whose every upstream connection is dialed through the UR
    network's packet path — the same direct-socket API — so the shared
    devices ride exactly what the phone rides. The screen shows the bound
    port, the hotspot's own address to type, the connected devices (live
    from the arp table), the active connection count, and a full Persian
    connection guide for Android, iPhone and Windows, step by numbered
    step, with the notes that matter (the VPN must be on; apps that
    ignore the system proxy can set this same port as SOCKS5 inside
    themselves; battery; be careful in crowds). The toggle survives
    restarts — the application start brings the server back when it was
    left on.

31. **Rebrand to TunPort (v2026.11.30-3)** — the brand is renamed everywhere
    it appears, and the build is its own app: package and applicationId
    `com.bringyour.network` -> `com.tunport.vpn` (namespace, all source
    sets, manifest, shortcuts, provider authorities), app name **TunPort
    VPN** in every locale, `TunPort` replacing the old brand in all 22
    locales' strings, `Theme.TunPort` / `TunPortTheme`, the VpnService
    session string, the notification channel (it reads the app name), the
    Quick Settings tile and status-bar icons (the tunnel-portal mark), a new
    launcher icon set (adaptive vector + monochrome + legacy bitmaps + TV
    banner + play-store art: a green tunnel portal with a white arrow
    through its opening), the sign-in screen's **brand lockup** (mark,
    TUNNEL PORT overline, TunPort VPN, "Your Private Gateway") replacing
    the upstream onboarding carousel and its artwork, and **TPORT** leading
    the version row. What deliberately keeps the old names: the Go SDK's
    own java package `com.bringyour.sdk` (an external AAR built from the
    pinned sdk repo), the `ur://` deep links and `ur.io` / `bringyour.com`
    network endpoints (they are the live network this client speaks to),
    and the "Uses the UR Protocol" line (a factual credit).
32. **Direct connect (v2026.11.30-3)** — a connect the user starts runs the
    sdk's connect command within milliseconds of the tap: the start gate no
    longer fetches the account balance first (it answered the admissibility
    question at once and never refuses; there is no upgrade flow to route
    to anyway). A manually picked location, a manually pinned IP from the
    city picker, the smart pick, the big button, the tile, the shortcuts
    and the widgets all connect directly with the least delay this
    client can give.
33. **No sudden disconnects (v2026.11.30-3)** — a reconnect watchdog keeps
    a connection the user asked for alive: when the sdk's connect window
    gives out (its outcome deadlines pass with no provider) the connect is
    re-issued by itself on the app's serial connect queue, to the saved
    location (a manually chosen location and IP above all) or the best
    available provider, backing off 3, 6, 12, 30 and then 60 seconds while
    the network keeps failing, starting over the moment the window is
    healthy again, and standing down completely whenever the user
    disconnects. Together with the existing battery-optimization exemption
    toggle (Settings) and the sdk's own transport recovery, a tunnel that
    dies no longer waits for a manual retry.

34. **Light-mode connect button corners (v2026.11.30-4)** — the big connect
    button's corner mask (the four wedges that shape its squircle face)
    was painted the dark theme's near-black `#101010` unconditionally, so
    the light palette showed black corner wedges around the button's face.
    The mask is now tinted with the running theme's background color: on
    the dark palette it is the same `#101010` it always was, on the light
    one the paper ground — the corners melt into the page on either theme.
    No icon or artwork changed.

35. **Faster, steadier reconnection (v2026.11.30-4)** — the reconnect
    watchdog's backoff ladder now starts at 1 s (1, 3, 6, 12, 30, then
    every 60 s), so a failed window gets its first retry almost at once;
    and when a physical network path returns after there was none (or the
    physical default changes, or a link strands) while the connection is
    wanted and the window has already given out, the connect is re-issued
    immediately, ladder reset — a tunnel that died while the phone was
    offline comes back with the network instead of waiting out the
    backoff's step. A window that is healthy or still working towards its
    deadlines is left to the sdk's own transport recovery, so the core
    connection machinery is untouched.

36. **Locations ordered by their real ping (v2026.11.30-4)** — the quality
    sweep's per-country round trip (the device-timed discovery answer) is
    kept per location and shown on the row as a colored ping chip
    («۱۲۳ ms»; green under 120 ms, amber under 220, red beyond), and the
    countries section sorts by it as the answers land — measured rows rise
    by their real round trip with the placement animation riding the
    reorder, the unmeasured keep the network's order behind them. The
    sweep also starts on its own the first time the list opens with
    countries and nothing measured (once per process), so the list reads
    "ordered by the real ping" without finding the test button first.
37. **The original launcher icon back (v2026.11.30-5)** — the launch icon is
    the upstream artwork again: the adaptive foreground and background, the
    legacy launcher bitmaps, the TV banner and the Play-store art are all
    restored from upstream, with only the Android 13+ monochrome layer
    regenerated as that same art's silhouette so themed icons keep working.
    No other artwork changed: the in-app paintings, masks and marks are the
    ones the app always had.
38. **No compressed words, on any page (v2026.11.30-5)** — a layout rule the
    row now embodies on purpose: whatever must stay whole (the measured
    rail, the badges, the marks, the city button) carries no weight, and
    whatever may flex does. On the location row the ping and the tier badge
    moved into their own right rail sized by their content — the tier word
    reads whole instead of clipping to «Bus» or «E» — while the country
    name and the provider count flex and wrap before they ever clip. The
    city picker's button gained its own round tinted ground so it reads as
    a button on either palette, and the smart-pick note wraps instead of
    being cut mid-sentence.
39. **The yellow that survived daylight (v2026.11.30-5)** — every pale
    dark-theme yellow is now theme-aware or carries fixed ink: the
    seed-phrase warning, the insecure-endpoint and API-key warnings and the
    locations error icon read the theme's deep light-mode amber; the
    celebration cards (Nicely done, transfer submitted, onboarding) keep
    their fixed yellow but their words, strokes and globe now read in the
    fixed near-black ink, so they hold contrast on the light palette too.
    The provide-indicator dots, the extender gossip dot and the connect
    celebration's pale-yellow point resolve through the theme the same way.
40. **The welcome reveal's corners (v2026.11.30-5)** — the artwork reveal
    animation after a fresh account paints its mask's corner wedges in the
    page's own background color (the same tint the connect button's mask
    took in the last round), so the animation no longer shows black
    scalloped corners on the light palette.
41. **The original release's core, exactly (v2026.11.30-6)** — the Go SDK
    and every sibling the AAR builds from are pinned to the state the
    official release v2026.11.28-1111074470 carries (published 2026-11-29):
    the ECH merge — each network space owns an ECH store for the edge's
    names, so the platform's TLS handshakes hide their SNI from the filters
    between the device and the network — the blocker network updates, the
    int64 share-limit spelling, and the local-proxy and userwireguard
    siblings the sdk's go.mod now requires. The previous pins sat four days
    behind the official release and predated ECH, which every filtered
    network pays for on every handshake. Verified against the official
    APK's own libgojni.so: the ECH store is present, the dependency count
    matches (190), the compiled function set is identical (9300 names,
    none added or removed), the gvisor netstack's compiled packages are
    byte-identical (none of the upstream gvisor changes in that window
    touch the packages the sdk builds), and the whole .text section sits
    within 464 bytes of the official's 21.2 MB — the locations-list patch
    and the version stamp's width. The transport is the original's.
42. **The honest locations ranking (v2026.11.30-6)** — the per-row
    «۱۲۳ ms» ping chip is retired: that number was the find-providers API
    round trip this device pays to reach the network's servers — from a
    filtered network it reads ~300 ms for every country and says nothing
    about the tunnel's own latency to that country, and a list that sorts
    by it is noise-sorted (a two-provider country can ride 12 ms of jitter
    to the top). The rows now carry the network's own ranking alone — the
    tier word its speed tests put the location in (excellent, good, fair,
    congested) with the measured Mbps in the city picker — and the
    countries sort by that tier, then speed, as the sweep's answers land;
    the header still shows the one honest round trip, the device-to-network
    answer time. The sweep also yields while a connection is being
    established, so it never competes with the user's own connect.

43. **The locations list is flat again (v2026.11.30-7)** — the rows went
    card-shaped somewhere along the way (a rounded elevated ground, a border,
    gaps between boxes); they are the original flat rows again, exactly the
    list's own look: transparent ground, a quiet tint only while focused,
    the original 64 dp row height with the original 16 dp gutter, no border,
    no card. Everything the custom build added stays — the rect flag, the
    tier badge rail, the city-and-IP picker button, the two-line wrap that
    never clips a long name — and the smart-pick row reads the same flat
    way.
44. **Nothing overlaps, nothing staggers (v2026.11.30-7)** — the city
    picker's two buttons drew their loading spinner ON TOP of their own
    words (URButton's processing overlay parks a ring at the label's end);
    while the check runs the spinner now takes the icon's own slot — a clean
    swap in place, the words untouched. The exit-IP rows are a proper table
    now: the name leads every row at the same edge with the recommended
    mark beside it on the same line, the address under it, the family pill
    and the speed badge at the row's end — the best IP no longer pushes its
    column sideways — and the rows stack with one standard step between
    them.
45. **Battery: idle screens animate nothing (v2026.11.30-7)** — three
    infinite animations ran unconditionally while their screens were merely
    visible: the quality-test button's pulse and the refresh button's spin
    animated their values even when nothing was running, and PulseDot (the
    ip check's and the hotspot page's live dot) kept its transition alive
    even in its settled non-pulsing state. Each now exists only while its
    state is actually active — a settled screen draws zero animation frames.
    The quality sweep also runs four countries at a time instead of six,
    leaving the session headroom for the user's own connect and the radio
    less simultaneous work.
46. **The connect keeps the session to itself (v2026.11.30-7)** — every
    quality query (the sweep, a row's test, the city picker's check, the
    smart pick) now waits while a connection is being established, not just
    the sweep: the gate moved into the one function they all call, so a
    tapped connect never shares its window's first seconds with a burst of
    ranked-providers requests. The header's network delay now reads the BEST
    round trip the sweep paid rather than whichever straggler answered last,
    so concurrent answers no longer inflate the number the page leads with.
47. **Tunnel speed test (v2026.11.30-7)** — a new card on the ip check tab:
    one tap downloads a bounded burst (at most 12 MB, at most 8 seconds,
    whichever ends it first) through the SDK's own direct-socket packet
    path — the same road the tunnel's traffic rides — and reads the
    megabits-per-second the wall clock measured, with the megabytes and
    seconds under it and the route the burst traveled (through the tunnel,
    or direct while it stands off) told beside the title. The arithmetic is
    pure and unit-tested (TunnelSpeedTestTest); the burst reports its bytes
    as they land, and a tap while one runs never stacks another.
48. **Live Updates notification (v2026.11.30-8)** — the VPN's foreground
    notification became a live one, ported from ZedSecure's live
    notification (CluvexStudio/ZedSecure `VpnNotifications.kt` /
    `ZedVpnService.kt`) onto TunPort's own real state, without touching the
    service's structure: while **connected** it shows the tunnel's real
    download and upload speeds (↓/↑), the session's transferred totals and
    its duration — the chronometer ticks with no re-post — and asks the
    platform to promote it as a **Live Update** (`setRequestPromotedOngoing`,
    the status-bar chip / the Dynamic Island on Android 16, via
    `setShortCriticalText`); while **connecting** a segmented progress bar
    (NotificationCompat.ProgressStyle; a plain bar before Android 16)
    fills by the sdk's own stages — the TUN, the window's providers, the
    window satisfied. The Disconnect action is unchanged. The numbers come
    from the sdk's packet counters (`DeviceLocal.getPacketStats()`, remote
    ingress/egress — the same feed the dashboard widgets read;
    `VpnLiveStatsTracker`), not from TrafficStats guesses. Every speed line
    is bidi-isolated so the Persian interface keeps "1.4 MB/s" in order.
    **Battery**: no polling of its own (the sdk's rate-limited listener
    drives it), the shade's refresh stops while the screen is off (a
    SCREEN_ON broadcast takes one fresh sample), unchanged readings never
    re-post (a dedupe key over the printed numbers) and posts are at most
    one per second. The words and numbers are pure and unit-tested
    (VpnLiveNotificationTest).
49. **Country flag as the notification's icon (v2026.11.30-8)** — the
    connected notification's large icon is the selected location's flag:
    the project's own `res/drawable/flag_<cc>` art, center-cropped and
    rounded — **never an emoji flag** (an emoji renders as the wrong art or
    a letter pair on many shades). One bitmap is cached per country code;
    codes with no bundled art leave the icon unset.
50. **The Live Updates chip actually promotes now (v2026.12.01-2)** — the
    missing piece behind "my phone supports the Dynamic Island but nothing
    shows": Android 16 **silently ignores `setRequestPromotedOngoing` for
    an app that does not declare the
    `android.permission.POST_PROMOTED_NOTIFICATIONS` permission** (ZedSecure's
    manifest declares it; ours did not). The permission is declared in the
    manifest now — a normal install-time permission, no runtime grant.
    With it, the connected VPN notification's chip (the status-bar pill /
    the Dynamic Island on Android 16+, the Now Bar on One UI 8) finally
    appears. On Android 15 and older no app can draw an island — there the
    live speeds, totals, chronometer and Disconnect stay in the shade — and
    the connecting stages now draw a plain determinate bar there too
    (`setProgress` alongside the ProgressStyle, which only Android 16
    renders). The whole live notification is `VISIBILITY_PUBLIC`, so the
    speeds and the chronometer read on the lock screen as well.
51. **The speeds stay while the connection is slow (v2026.12.01-2)** — the
    slow-internet notice used to REPLACE the live speeds; now it rides
    under them in the expanded notification. Exactly when the connection
    feels slow is when "is data actually flowing?" needs its answer on the
    screen: the slow level keeps its icon and its words, and the ↓/↑ line
    keeps counting. (This is also the honest diagnostic for a tunnel that
    connects but moves nothing — a zero that never moves while the level
    icon climbs says the problem is the exit, not the app.)
52. **Live speeds on/off + the chip's content (v2026.12.01-2)** — two new
    Settings rows under Notifications: **Live speeds in the notification**
    (turn off for battery: the notification goes back to the plain status
    it always showed, stops re-posting on readings and asks for no
    promotion — applied the moment it is toggled, the service observes the
    choice) and **Status chip content** — what the Live Updates chip reads:
    the download speed (default), the session's duration ("1h 23m") or the
    data it moved ("13.9 MB"), ported from ZedSecure's NotifChip. The words
    and numbers are pure and unit-tested (VpnLiveNotificationTest).
53. **Pinned locations (v2026.12.01-2)** — a country row's context menu
    (right click / long press) gains **Pin to top**: the pinned countries
    list in their own section at the very top of the locations list — above
    the recommendations — with the same flat rows, measured badges and city
    pickers, and a pinned country stands down from the alphabetical list so
    nothing lists twice (under a search every answer still belongs to the
    question). Unpin lets it go back. Pinned by ISO country code in its own
    SharedPreferences (`LocationFavorites`), so the pins survive a
    provider-list refresh and re-render everywhere the moment they change.
    Pure and unit-tested (LocationFavoritesTest, LocationMenuActionsTest).

## Build

The target flavor is **github** (the direct APK, no Play services):

```
./gradlew clean buildSdk assembleGithubRelease
```

See the `Build APKs (github flavor)` GitHub Actions workflow in
`.github/workflows/` (added by this fork) — it clones the Go SDK sibling
repos at pinned refs, builds the AAR and the APKs, signs them with the
repo's release keystore (from Actions secrets) and publishes a GitHub
Release.

Note: the play/solana_dapp/ethos_dapp flavors still reference removed
symbols and do not compile until adapted; only the github flavor is
built and supported by this fork.

## Licenses

- Upstream app: MPL-2.0 (see LICENSE).
- Flags: the standard flag art served by flagcdn.com (Wikimedia
  Commons-derived; national flags are public domain) — the
  res/drawable/flag_*.webp drawables are rendered from those designs; the
  residual flag_*.xml files for non-ISO/retired codes derive from the
  circle-flags collection (MIT, © 2021-2025 HatScripts).
- The Telegram and Instagram glyphs (res/drawable/ic_telegram.xml,
  ic_instagram.xml) are the platforms' own logo outlines in monochrome
  form, tinted with their brand colors.
