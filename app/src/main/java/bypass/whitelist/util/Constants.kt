package bypass.whitelist.util

import androidx.annotation.StringRes
import bypass.whitelist.BuildConfig
import bypass.whitelist.R
import java.security.SecureRandom

object Net {
    const val LOCALHOST = "127.0.0.1"
}

object Ports {
    const val DEFAULT_SOCKS = 1080L
    const val DC_WS = 9000L
    const val PION_SIGNALING = 9001L
}

enum class SocksAuthMode { AUTO, MANUAL }

object SocksAuth {
    private val autoUser: String
    private val autoPass: String

    init {
        val random = SecureRandom()
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        fun randomString(length: Int) = buildString {
            repeat(length) { append(chars[random.nextInt(chars.length)]) }
        }
        autoUser = randomString(16)
        autoPass = randomString(24)
    }

    val user: String
        get() = if (Prefs.socksAuthMode == SocksAuthMode.MANUAL) Prefs.socksUser else autoUser

    val pass: String
        get() = if (Prefs.socksAuthMode == SocksAuthMode.MANUAL) Prefs.socksPass else autoPass
}

enum class DnsMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.dns_mode_system),
    CUSTOM(R.string.dns_mode_custom),
}

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_mode_system),
    LIGHT(R.string.theme_mode_light),
    DARK(R.string.theme_mode_dark),
}

/**
 * The language the interface is drawn in.
 *
 * [tag] is the BCP-47 tag handed to AppCompat; SYSTEM carries an empty one,
 * which is how AppCompat spells "no override, follow the system". The set is
 * deliberately the same as res/xml/locales_config.xml — the system picker on
 * Android 13+ reads that file and this list feeds the in-app picker, and a
 * language offered in one place but not the other would be a bug the user
 * sees rather than one the compiler catches.
 */
enum class LanguageMode(@StringRes val labelRes: Int, val tag: String) {
    SYSTEM(R.string.language_mode_system, ""),
    RUSSIAN(R.string.language_mode_ru, "ru"),
    ENGLISH(R.string.language_mode_en, "en"),
}

object PrefsKeys {
    const val CONNECT_ON_START = "connect_on_start"
    const val TUNNEL_MODE = "tunnel_mode"
    const val SPLIT_TUNNELING_MODE = "split_tunneling_mode"
    const val SPLIT_TUNNELING_PACKAGES = "split_tunneling_packages"
    const val AUTOFILL_ENABLED = "autofill_enabled"
    const val AUTOFILL_NAME = "autofill_name"
    const val HEADLESS = "headless"
    const val SOCKS_HOST = "socks_host"
    const val SOCKS_PORT = "socks_port"
    const val SOCKS_AUTH_MODE = "socks_auth_mode"
    const val SOCKS_USER = "socks_user"
    const val SOCKS_PASS = "socks_pass"
    const val PROXY_ONLY = "proxy_only"
    const val DNS_MODE = "dns_mode"
    const val DNS_PRIMARY = "dns_primary"
    const val DNS_SECONDARY = "dns_secondary"
    const val VP8_FPS = "vp8_fps"
    const val VP8_BATCH = "vp8_batch"
    const val DUAL_TRACK = "dual_track"
    const val SPLIT_ROUTING = "split_routing_enabled"
    const val SESSION_USED_POOL = "session_used_pool"
    const val ROUTING_REVISION = "routing_rules_revision"
    const val ROUTING_PROXY_RULES = "routing_proxy_rules"
    const val ROUTING_DIRECT_RULES = "routing_direct_rules"
    const val ROUTING_BLOCK_RULES = "routing_block_rules"
    const val SPLIT_ROUTING_FORCE = "split_routing_force"
    const val RELIABLE = "reliable"
    /** Set once 1.3.21 has switched KCP on for an existing install; see Prefs.init. */
    const val RELIABLE_KCP_MIGRATED = "reliable_kcp_migrated_1321"
    const val DEBUG = "debug"
    const val SAVED_DESTINATIONS = "saved_destinations"
    const val ACTIVE_DESTINATION_ID = "active_destination_id"
    const val THEME_MODE = "theme_mode"

    // Cached answer of the sideload update check
    const val UPDATE_VERSION = "update_version"
    const val UPDATE_NOTES = "update_notes"
    const val UPDATE_ASSET_NAME = "update_asset_name"
    const val UPDATE_DOWNLOAD_URL = "update_download_url"
    const val UPDATE_PAGE_URL = "update_page_url"
    const val UPDATE_SIZE_BYTES = "update_size_bytes"
    const val UPDATE_SHA256 = "update_sha256"
    const val UPDATE_CHECKED_AT = "update_checked_at"

    // Prometheus Connect service
    const val CORS_BASE_URL = "cors_base_url"
    const val CORS_TG_INIT_DATA = "cors_tg_init_data"
    const val CORS_INSTANCE_ID = "cors_instance_id"
    const val CORS_CLAIM_TOKEN = "cors_claim_token"
    const val CORS_SESSION_TOKEN = "cors_session_token"
    const val CORS_USERNAME = "cors_username"
    const val CORS_GUEST_STATE = "cors_guest_state"
    const val CORS_SUBSCRIPTION_BOT = "cors_subscription_bot"
}

object VP8Defaults {
    // Measured sweet spot for the Telemost joiner: pushing either value higher
    // does not raise throughput and makes the call less stable.
    const val FPS = 30
    const val BATCH = 90
}

const val BLANK_URL = "about:blank"

const val DESKTOP_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

object Vpn {
    const val ADDRESS = "10.0.0.2"
    const val PREFIX_LENGTH = 32
    const val ROUTE = "0.0.0.0"
    const val ADDRESS6 = "fd00::2"
    const val PREFIX_LENGTH6 = 128
    const val ROUTE6 = "::"
    const val MTU = 1500
    const val DNS_PRIMARY = "8.8.8.8"
    const val DNS_SECONDARY = "8.8.4.4"
    const val SESSION_NAME = "CorsConnect"
}
