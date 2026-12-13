package bypass.whitelist.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import bypass.whitelist.BuildConfig
import bypass.whitelist.routing.RoutingConfig
import bypass.whitelist.tunnel.CallConfig
import bypass.whitelist.tunnel.SplitTunnelingMode
import bypass.whitelist.tunnel.TunnelMode
import bypass.whitelist.update.AppUpdate

object Prefs {

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        migrateReliableDefault()
    }

    /**
     * 1.3.21 turns KCP on, once, for every existing install.
     *
     * Telemost drops VP8 frames, and without KCP's retransmission every loss
     * kills the TCP streams riding the tunnel: pages hang mid-load and the
     * tunnel goes quiet for good while still showing "connected" (S23,
     * 2026-12-13: 0 of 20 requests after the first burst on every pool call
     * tried; 60 of 60 with KCP). The old default was off, and anyone who ever
     * pressed Save in the VP8 sheet has that off *stored*, so changing the
     * default alone would miss exactly the people who tinkered. Runs once: a
     * user who turns it off afterwards keeps that choice.
     */
    private fun migrateReliableDefault() {
        if (prefs.getBoolean(PrefsKeys.RELIABLE_KCP_MIGRATED, false)) return
        val stored = prefs.getString(PrefsKeys.SAVED_DESTINATIONS, null)
        prefs.edit {
            putBoolean(PrefsKeys.RELIABLE, true)
            if (stored != null) {
                val destinations = CallConfig.listFromJson(stored).map {
                    if (it.reliable == false) it.copy(reliable = null) else it
                }
                putString(PrefsKeys.SAVED_DESTINATIONS, CallConfig.listToJson(destinations))
            }
            putBoolean(PrefsKeys.RELIABLE_KCP_MIGRATED, true)
        }
    }

    var connectOnStart: Boolean
        get() = prefs.getBoolean(PrefsKeys.CONNECT_ON_START, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.CONNECT_ON_START, value) }

    var tunnelMode: TunnelMode
        get() {
            val name = prefs.getString(PrefsKeys.TUNNEL_MODE, TunnelMode.DC.name)!!
            return try {
                TunnelMode.valueOf(name)
            } catch (_: IllegalArgumentException) {
                TunnelMode.DC
            }
        }
        set(value) = prefs.edit { putString(PrefsKeys.TUNNEL_MODE, value.name) }

    var splitTunnelingMode: SplitTunnelingMode
        get() {
            val title = prefs.getString(PrefsKeys.SPLIT_TUNNELING_MODE, SplitTunnelingMode.NONE.name)!!
            return try {
                SplitTunnelingMode.valueOf(title)
            } catch (_: IllegalArgumentException) {
                SplitTunnelingMode.NONE
            }
        }
        set(value) = prefs.edit { putString(PrefsKeys.SPLIT_TUNNELING_MODE, value.name) }

    var splitTunnelingPackages: Set<String>
        get() = prefs.getStringSet(PrefsKeys.SPLIT_TUNNELING_PACKAGES, emptySet()) ?: emptySet()
        set(value) = prefs.edit { putStringSet(PrefsKeys.SPLIT_TUNNELING_PACKAGES, value) }

    var autofillEnabled: Boolean
        get() = prefs.getBoolean(PrefsKeys.AUTOFILL_ENABLED, true)
        set(value) = prefs.edit { putBoolean(PrefsKeys.AUTOFILL_ENABLED, value) }

    var autofillName: String
        get() = prefs.getString(PrefsKeys.AUTOFILL_NAME, "Hello")!!
        set(value) = prefs.edit { putString(PrefsKeys.AUTOFILL_NAME, value) }

    var headless: Boolean
        get() = prefs.getBoolean(PrefsKeys.HEADLESS, true)
        set(value) = prefs.edit { putBoolean(PrefsKeys.HEADLESS, value) }

    var socksHost: String
        get() = prefs.getString(PrefsKeys.SOCKS_HOST, Net.LOCALHOST) ?: Net.LOCALHOST
        set(value) = prefs.edit { putString(PrefsKeys.SOCKS_HOST, value) }

    var socksPort: Long
        get() = prefs.getLong(PrefsKeys.SOCKS_PORT, Ports.DEFAULT_SOCKS)
        set(value) = prefs.edit { putLong(PrefsKeys.SOCKS_PORT, value) }

    var socksAuthMode: SocksAuthMode
        get() {
            val name = prefs.getString(PrefsKeys.SOCKS_AUTH_MODE, SocksAuthMode.AUTO.name)!!
            return try {
                SocksAuthMode.valueOf(name)
            } catch (_: IllegalArgumentException) {
                SocksAuthMode.AUTO
            }
        }
        set(value) = prefs.edit { putString(PrefsKeys.SOCKS_AUTH_MODE, value.name) }

    var socksUser: String
        get() = prefs.getString(PrefsKeys.SOCKS_USER, "")!!
        set(value) = prefs.edit { putString(PrefsKeys.SOCKS_USER, value) }

    var socksPass: String
        get() = prefs.getString(PrefsKeys.SOCKS_PASS, "")!!
        set(value) = prefs.edit { putString(PrefsKeys.SOCKS_PASS, value) }

    var proxyOnly: Boolean
        get() = prefs.getBoolean(PrefsKeys.PROXY_ONLY, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.PROXY_ONLY, value) }

    var dnsMode: DnsMode
        get() {
            val name = prefs.getString(PrefsKeys.DNS_MODE, DnsMode.CUSTOM.name)!!
            return try {
                DnsMode.valueOf(name)
            } catch (_: IllegalArgumentException) {
                DnsMode.CUSTOM
            }
        }
        set(value) = prefs.edit { putString(PrefsKeys.DNS_MODE, value.name) }

    var dnsPrimary: String
        get() = prefs.getString(PrefsKeys.DNS_PRIMARY, Vpn.DNS_PRIMARY)!!
        set(value) = prefs.edit { putString(PrefsKeys.DNS_PRIMARY, value) }

    var dnsSecondary: String
        get() = prefs.getString(PrefsKeys.DNS_SECONDARY, Vpn.DNS_SECONDARY)!!
        set(value) = prefs.edit { putString(PrefsKeys.DNS_SECONDARY, value) }

    var vp8Fps: Int
        get() = prefs.getInt(PrefsKeys.VP8_FPS, VP8Defaults.FPS)
        set(value) = prefs.edit { putInt(PrefsKeys.VP8_FPS, value) }

    var vp8Batch: Int
        get() = prefs.getInt(PrefsKeys.VP8_BATCH, VP8Defaults.BATCH)
        set(value) = prefs.edit { putInt(PrefsKeys.VP8_BATCH, value) }

    /**
     * Send only blocked destinations through the tunnel, everything else direct.
     *
     * Off by default and deliberately so: "direct" only means "reaches the
     * internet" on an ordinary censored network. On a whitelist tariff direct
     * traffic reaches nothing but the operator's own list, so turning this on
     * there costs the user most of the web. [splitRoutingUsable] is the guard.
     */
    var splitRoutingEnabled: Boolean
        get() = prefs.getBoolean(PrefsKeys.SPLIT_ROUTING, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.SPLIT_ROUTING, value) }

    /**
     * Set when a session bootstrapped off the public pool, which only happens
     * when the API was unreachable — i.e. on precisely the kind of filtered
     * network where split routing must not be used.
     */
    var lastSessionUsedPool: Boolean
        get() = prefs.getBoolean(PrefsKeys.SESSION_USED_POOL, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.SESSION_USED_POOL, value) }

    /**
     * Debug override for the [lastSessionUsedPool] guard.
     *
     * On some networks every session bootstraps from the pool, which makes the
     * guard permanent and split routing impossible to exercise even once. This
     * lifts it — and nothing else — so the feature can be tested at all. It is
     * reachable only with [debug] on, and the guard stays the default.
     */
    var splitRoutingForce: Boolean
        get() = prefs.getBoolean(PrefsKeys.SPLIT_ROUTING_FORCE, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.SPLIT_ROUTING_FORCE, value) }

    /** The toggle only takes effect when the network can carry direct traffic. */
    val splitRoutingUsable: Boolean
        get() = splitRoutingEnabled && (!lastSessionUsedPool || splitRoutingForce)

    /**
     * The three rule lists, one rule per line.
     *
     * An absent key means the user has never opened the screen, so the shipped
     * profile is handed back; an empty string means they emptied the list on
     * purpose and is returned as it stands.
     */
    var routingProxyRules: String
        get() = prefs.getString(PrefsKeys.ROUTING_PROXY_RULES, null)
            ?: RoutingConfig.formatList(RoutingConfig.DEFAULT.proxy)
        set(value) = prefs.edit { putString(PrefsKeys.ROUTING_PROXY_RULES, value) }

    var routingDirectRules: String
        get() = prefs.getString(PrefsKeys.ROUTING_DIRECT_RULES, null)
            ?: RoutingConfig.formatList(RoutingConfig.DEFAULT.direct)
        set(value) = prefs.edit { putString(PrefsKeys.ROUTING_DIRECT_RULES, value) }

    var routingBlockRules: String
        get() = prefs.getString(PrefsKeys.ROUTING_BLOCK_RULES, null)
            ?: RoutingConfig.formatList(RoutingConfig.DEFAULT.block)
        set(value) = prefs.edit { putString(PrefsKeys.ROUTING_BLOCK_RULES, value) }

    var routingConfig: RoutingConfig
        get() = RoutingConfig(
            splitRouting = splitRoutingEnabled,
            proxy = RoutingConfig.parseList(routingProxyRules),
            direct = RoutingConfig.parseList(routingDirectRules),
            block = RoutingConfig.parseList(routingBlockRules),
        )
        set(value) {
            splitRoutingEnabled = value.splitRouting
            routingProxyRules = RoutingConfig.formatList(value.proxy)
            routingDirectRules = RoutingConfig.formatList(value.direct)
            routingBlockRules = RoutingConfig.formatList(value.block)
        }

    /** Upstream revision the cached rule blob was built from. */
    var routingRulesRevision: String
        get() = prefs.getString(PrefsKeys.ROUTING_REVISION, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.ROUTING_REVISION, value) }

    var dualTrack: Boolean
        get() = prefs.getBoolean(PrefsKeys.DUAL_TRACK, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.DUAL_TRACK, value) }

    /** KCP over the VP8 tunnel. On by default since 1.3.21, see [migrateReliableDefault]. */
    var reliable: Boolean
        get() = prefs.getBoolean(PrefsKeys.RELIABLE, true)
        set(value) = prefs.edit { putBoolean(PrefsKeys.RELIABLE, value) }

    var debug: Boolean
        get() = prefs.getBoolean(PrefsKeys.DEBUG, false)
        set(value) = prefs.edit { putBoolean(PrefsKeys.DEBUG, value) }

    var savedDestinations: List<CallConfig>
        get() = CallConfig.listFromJson(prefs.getString(PrefsKeys.SAVED_DESTINATIONS, "") ?: "")
        set(value) = prefs.edit { putString(PrefsKeys.SAVED_DESTINATIONS, CallConfig.listToJson(value)) }

    var activeDestinationId: String
        get() = prefs.getString(PrefsKeys.ACTIVE_DESTINATION_ID, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.ACTIVE_DESTINATION_ID, value) }

    // ---- Prometheus Connect service state -------------------------------------

    /**
     * Base URL of the Prometheus Connect instance API. Overridable at runtime from
     * Settings; falls back to the build-time default (`CORS_BASE_URL`). Note the
     * Telegram App Link callback host is *not* derived from this — it is fixed
     * by the manifest intent-filter (see [cc.cors.connect.cors.TelegramAuth]).
     */
    var corsBaseUrl: String
        get() = prefs.getString(PrefsKeys.CORS_BASE_URL, BuildConfig.PC_BASE_URL)
            ?.takeIf { it.isNotBlank() } ?: BuildConfig.PC_BASE_URL
        set(value) = prefs.edit { putString(PrefsKeys.CORS_BASE_URL, value.trim().trimEnd('/')) }

    /** Telegram WebApp initData for the claim/login flow (replay window ~24h). */
    var corsTgInitData: String
        get() = prefs.getString(PrefsKeys.CORS_TG_INIT_DATA, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.CORS_TG_INIT_DATA, value) }

    /** Active temp-instance id (before/after claim), 0 if none. */
    var corsInstanceId: Int
        get() = prefs.getInt(PrefsKeys.CORS_INSTANCE_ID, 0)
        set(value) = prefs.edit { putInt(PrefsKeys.CORS_INSTANCE_ID, value) }

    /** One-time claim token returned when the temp instance is created. */
    var corsClaimToken: String
        get() = prefs.getString(PrefsKeys.CORS_CLAIM_TOKEN, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.CORS_CLAIM_TOKEN, value) }

    /** Bearer session token returned by claim/login (persisted across sessions). */
    var corsSessionToken: String
        get() = prefs.getString(PrefsKeys.CORS_SESSION_TOKEN, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.CORS_SESSION_TOKEN, value) }

    /** Telegram username resolved by the server during claim/login. */
    var corsUsername: String
        get() = prefs.getString(PrefsKeys.CORS_USERNAME, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.CORS_USERNAME, value) }

    val corsSignedIn: Boolean get() = corsUsername.isNotEmpty()

    /**
     * Why a Telegram user who did sign in is still held to 5 minutes:
     * [GUEST_UNREGISTERED] (never started the subscription bot, so there is
     * no account at all) or [GUEST_NO_SUBSCRIPTION]. Empty otherwise.
     */
    var corsGuestState: String
        get() = prefs.getString(PrefsKeys.CORS_GUEST_STATE, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.CORS_GUEST_STATE, value) }

    /** The bot that registers people and sells subscriptions, without "@". */
    var corsSubscriptionBot: String
        get() = prefs.getString(PrefsKeys.CORS_SUBSCRIPTION_BOT, "") ?: ""
        set(value) = prefs.edit { putString(PrefsKeys.CORS_SUBSCRIPTION_BOT, value) }

    const val GUEST_UNREGISTERED = "unregistered"
    const val GUEST_NO_SUBSCRIPTION = "no_subscription"

    var themeMode: ThemeMode
        get() {
            val name = prefs.getString(PrefsKeys.THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
            return try { ThemeMode.valueOf(name) } catch (_: IllegalArgumentException) { ThemeMode.SYSTEM }
        }
        set(value) = prefs.edit { putString(PrefsKeys.THEME_MODE, value.name) }

    // ---- Sideload update notice -----------------------------------------------

    /**
     * What the last successful update check found, or null when it found
     * nothing newer.
     *
     * Cached rather than asked for on every screen: GitHub is reachable only
     * sometimes on these networks, so a notice that lived only in memory would
     * vanish the moment the user left the screen it appeared on. Written as a
     * whole — including as null — so the record can never be half of one
     * release and half of another.
     */
    var cachedUpdate: AppUpdate?
        get() {
            val version = prefs.getString(PrefsKeys.UPDATE_VERSION, "") ?: ""
            val downloadUrl = prefs.getString(PrefsKeys.UPDATE_DOWNLOAD_URL, "") ?: ""
            if (version.isEmpty() || downloadUrl.isEmpty()) return null
            return AppUpdate(
                version = version,
                notes = prefs.getString(PrefsKeys.UPDATE_NOTES, "") ?: "",
                assetName = prefs.getString(PrefsKeys.UPDATE_ASSET_NAME, "") ?: "",
                downloadUrl = downloadUrl,
                sizeBytes = prefs.getLong(PrefsKeys.UPDATE_SIZE_BYTES, 0L),
                sha256 = prefs.getString(PrefsKeys.UPDATE_SHA256, "") ?: "",
                pageUrl = prefs.getString(PrefsKeys.UPDATE_PAGE_URL, "") ?: "",
            )
        }
        set(value) = prefs.edit {
            putString(PrefsKeys.UPDATE_VERSION, value?.version ?: "")
            putString(PrefsKeys.UPDATE_NOTES, value?.notes ?: "")
            putString(PrefsKeys.UPDATE_ASSET_NAME, value?.assetName ?: "")
            putString(PrefsKeys.UPDATE_DOWNLOAD_URL, value?.downloadUrl ?: "")
            putString(PrefsKeys.UPDATE_PAGE_URL, value?.pageUrl ?: "")
            putLong(PrefsKeys.UPDATE_SIZE_BYTES, value?.sizeBytes ?: 0L)
            putString(PrefsKeys.UPDATE_SHA256, value?.sha256 ?: "")
        }

    /** When the last check got an answer; 0 when none ever has. */
    var updateCheckedAtMs: Long
        get() = prefs.getLong(PrefsKeys.UPDATE_CHECKED_AT, 0L)
        set(value) = prefs.edit { putLong(PrefsKeys.UPDATE_CHECKED_AT, value) }

    val activeDestination: CallConfig?
        get() {
            val id = activeDestinationId
            if (id.isEmpty()) return null
            return savedDestinations.firstOrNull { it.id == id }
        }

    val activeTunnelMode: TunnelMode
        get() = activeDestination?.tunnelMode ?: tunnelMode

    val activeVp8Fps: Int
        get() = activeDestination?.vp8Fps ?: vp8Fps

    val activeVp8Batch: Int
        get() = activeDestination?.vp8Batch ?: vp8Batch

    val activeDualTrack: Boolean
        get() = activeDestination?.dualTrack ?: dualTrack

    val activeReliable: Boolean
        get() = activeDestination?.reliable ?: reliable

    fun updateDestination(config: CallConfig) {
        val list = savedDestinations.toMutableList()
        val index = list.indexOfFirst { it.id == config.id }
        if (index != -1) {
            list[index] = config
            savedDestinations = list
        }
    }

    fun addDestination(config: CallConfig) {
        val list = savedDestinations.toMutableList()
        list.removeAll { it.id == config.id }
        list.add(0, config)
        savedDestinations = list
        activeDestinationId = config.id
    }

    fun removeDestination(id: String) {
        val list = savedDestinations.filter { it.id != id }
        savedDestinations = list
        if (activeDestinationId == id) {
            activeDestinationId = list.firstOrNull()?.id ?: ""
        }
    }

    fun renameDestination(id: String, newName: String) {
        val list = savedDestinations.map { if (it.id == id) it.copy(name = newName) else it }
        savedDestinations = list
    }

    fun resetAllSettings() {
        val keepDestinations = prefs.getString(PrefsKeys.SAVED_DESTINATIONS, null)
        val keepActiveId = prefs.getString(PrefsKeys.ACTIVE_DESTINATION_ID, null)
        prefs.edit {
            clear()
            if (keepDestinations != null) putString(PrefsKeys.SAVED_DESTINATIONS, keepDestinations)
            if (keepActiveId != null) putString(PrefsKeys.ACTIVE_DESTINATION_ID, keepActiveId)
        }
    }

    /** Clears the stored Prometheus Connect instance + session (keeps Telegram initData). */
    fun forgetCorsInstance() {
        prefs.edit {
            remove(PrefsKeys.CORS_INSTANCE_ID)
            remove(PrefsKeys.CORS_CLAIM_TOKEN)
            remove(PrefsKeys.CORS_SESSION_TOKEN)
            remove(PrefsKeys.CORS_USERNAME)
            remove(PrefsKeys.CORS_GUEST_STATE)
        }
    }

    /** Full sign-out: clears session, username and initData. */
    fun corsSignOut() {
        prefs.edit {
            remove(PrefsKeys.CORS_SESSION_TOKEN)
            remove(PrefsKeys.CORS_USERNAME)
            remove(PrefsKeys.CORS_TG_INIT_DATA)
            remove(PrefsKeys.CORS_INSTANCE_ID)
            remove(PrefsKeys.CORS_CLAIM_TOKEN)
            remove(PrefsKeys.CORS_GUEST_STATE)
        }
    }
}
