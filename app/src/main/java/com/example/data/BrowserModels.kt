package com.example.data

import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

enum class SearchEngine(
    val displayName: String,
    val baseUrl: String,
    val shortCode: String
) {
    GOOGLE("Google", "https://www.google.com/search?q=", "G"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=", "D"),
    BING("Bing", "https://www.bing.com/search?q=", "B");

    fun buildSearchUrl(query: String): String {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return "$baseUrl$encoded"
    }

    companion object {
        fun fromName(name: String): SearchEngine =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: GOOGLE
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
    }
}

enum class StartupMode(val displayName: String, val subtitle: String) {
    ASK_EVERY_TIME("Ask on launch", "Always show the profile picker"),
    DEFAULT_PROFILE("Default profile", "Open your chosen default profile"),
    LAST_USED("Last used", "Resume the profile used most recently");

    companion object {
        fun fromName(name: String): StartupMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ASK_EVERY_TIME
    }
}

enum class DownloadStatus(val label: String) {
    IN_PROGRESS("Downloading"),
    COMPLETED("Completed"),
    FAILED("Failed")
}

sealed class BrowserScreen {
    data object ProfilePicker : BrowserScreen()
    data object Browser : BrowserScreen()
    data object TabSwitcher : BrowserScreen()
    data object Bookmarks : BrowserScreen()
    data object History : BrowserScreen()
    data object ReadingList : BrowserScreen()
    data object Downloads : BrowserScreen()
    data object Settings : BrowserScreen()
}

data class ProfileColorOption(val name: String, val hex: Long)

val ProfileColorPalette = listOf(
    ProfileColorOption("Ocean", 0xFF1A73E8),
    ProfileColorOption("Cyan", 0xFF0097A7),
    ProfileColorOption("Emerald", 0xFF0F9D58),
    ProfileColorOption("Amber", 0xFFD97706),
    ProfileColorOption("Coral", 0xFFE5484D),
    ProfileColorOption("Rose", 0xFFD81B60),
    ProfileColorOption("Plum", 0xFF7C3AED),
    ProfileColorOption("Indigo", 0xFF4338CA)
)

val ProfileAvatarEmojis = listOf(
    "🚀", "🦊", "🌿", "⚡", "🎨", "📚", "🎧", "🌙", "💼", "☕", "🧭", "🛡️"
)

data class TabUiModel(
    val id: String,
    val profileId: String,
    val url: String,
    val title: String,
    val isPrivate: Boolean,
    val orderIndex: Int,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val errorMessage: String? = null,
    val desktopSite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isNewTab: Boolean get() = url.isBlank() || url == UrlUtils.NEW_TAB_URL
    val isSecure: Boolean get() = url.startsWith("https://", ignoreCase = true)
    val displayHost: String get() = if (isNewTab) "aura://newtab" else UrlUtils.extractHost(url)
    val displayTitle: String
        get() = when {
            title.isNotBlank() -> title
            isNewTab -> if (isPrivate) "Private Tab" else "New Tab"
            else -> UrlUtils.extractHost(url)
        }
}

object UrlUtils {
    const val NEW_TAB_URL = "aura://newtab"
    const val DEFAULT_HOMEPAGE = "aura://newtab"

    fun resolveInput(raw: String, searchEngine: SearchEngine): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == NEW_TAB_URL) return NEW_TAB_URL
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            return trimmed
        }
        val looksLikeUrl = !trimmed.contains(' ') &&
            (trimmed.contains('.') || trimmed.startsWith("localhost", true))
        return if (looksLikeUrl) {
            "https://$trimmed"
        } else {
            searchEngine.buildSearchUrl(trimmed)
        }
    }

    fun extractHost(url: String): String {
        if (url.isBlank() || url == NEW_TAB_URL) return "New Tab"
        return try {
            val host = URI(url).host
            if (host.isNullOrBlank()) url else host.removePrefix("www.")
        } catch (_: Exception) {
            url.removePrefix("https://").removePrefix("http://").substringBefore('/')
        }
    }

    fun isHttps(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "Unknown size"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= 1024 && unitIndex < units.lastIndex) {
            value /= 1024.0
            unitIndex++
        }
        return if (unitIndex == 0) {
            "${bytes} B"
        } else {
            String.format(Locale.getDefault(), "%.1f %s", value, units[unitIndex])
        }
    }
}

/**
 * Salted SHA-256 PIN hashing so profile PINs are never persisted in plaintext.
 */
object PinSecurity {
    private val secureRandom = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun createStoredPin(pin: String): Pair<String, String> {
        val salt = generateSalt()
        return hashPin(pin, salt) to salt
    }

    fun verifyPin(pin: String, expectedHash: String?, salt: String?): Boolean {
        if (expectedHash.isNullOrBlank() || salt.isNullOrBlank()) return true
        val actual = hashPin(pin, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
