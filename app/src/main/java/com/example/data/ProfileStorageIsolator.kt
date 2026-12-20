package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import android.webkit.WebStorage

/**
 * Namespaced storage & WebView session isolation layer for Aura profiles.
 *
 * How isolation works in Aura:
 * 1. Global launcher preferences (`startup_mode`, `last_used_profile_id`, `default_profile_id`)
 *    live under the `global_` key prefix.
 * 2. Every per-profile runtime key (active tab ID, per-profile cookie jar metadata, etc.)
 *    is strictly namespaced as `profile_<profileId>_<key>`.
 * 3. Every Room table (`tabs`, `bookmarks`, `bookmark_folders`, `history`, `reading_list`,
 *    `downloads`, `shortcuts`) is partitioned by `profileId` with `ON DELETE CASCADE`.
 * 4. WebView session isolation: Android only allows one `setDataDirectorySuffix` per process,
 *    so Aura snapshots each profile's cookies into a private namespaced preference map when
 *    switching away, wipes `CookieManager` and `WebStorage`, and restores only the incoming
 *    profile's cookie jar. Guest profiles and Private/Incognito tabs never persist cookies
 *    and clear session storage immediately upon exit.
 */
class ProfileStorageIsolator(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Global launcher preferences ---

    var startupMode: StartupMode
        get() = StartupMode.fromName(
            prefs.getString(KEY_STARTUP_MODE, StartupMode.ASK_EVERY_TIME.name)
                ?: StartupMode.ASK_EVERY_TIME.name
        )
        set(value) {
            prefs.edit().putString(KEY_STARTUP_MODE, value.name).apply()
        }

    var lastUsedProfileId: String?
        get() = prefs.getString(KEY_LAST_USED_PROFILE_ID, null)
        set(value) {
            prefs.edit().putString(KEY_LAST_USED_PROFILE_ID, value).apply()
        }

    var defaultProfileId: String?
        get() = prefs.getString(KEY_DEFAULT_PROFILE_ID, null)
        set(value) {
            prefs.edit().putString(KEY_DEFAULT_PROFILE_ID, value).apply()
        }

    var hasCompletedFirstLaunch: Boolean
        get() = prefs.getBoolean(KEY_FIRST_LAUNCH_DONE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_FIRST_LAUNCH_DONE, value).apply()
        }

    var isGuestSessionDirty: Boolean
        get() = prefs.getBoolean(KEY_GUEST_SESSION_DIRTY, false)
        set(value) {
            prefs.edit().putBoolean(KEY_GUEST_SESSION_DIRTY, value).apply()
        }

    /**
     * Tracks which profile currently owns Android WebView's live cookie jar & WebStorage.
     * Persisted across app restarts so reopening the SAME profile preserves all HttpOnly
     * cookies, subdomain cookies, localStorage, and IndexedDB login sessions intact!
     */
    var activeLiveCookieProfileId: String?
        get() = prefs.getString(KEY_ACTIVE_LIVE_COOKIE_PROFILE_ID, null)
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_LIVE_COOKIE_PROFILE_ID, value).apply()
        }

    // --- Per-profile namespaced preferences ---

    private fun profileKey(profileId: String, key: String): String = "profile_${profileId}_$key"

    fun getActiveTabId(profileId: String): String? =
        prefs.getString(profileKey(profileId, "active_tab_id"), null)

    fun setActiveTabId(profileId: String, tabId: String?) {
        prefs.edit().putString(profileKey(profileId, "active_tab_id"), tabId).apply()
    }

    fun hasSeededPlayStoreShortcut(profileId: String): Boolean =
        prefs.getBoolean(profileKey(profileId, "play_store_shortcut_seeded"), false)

    fun markPlayStoreShortcutSeeded(profileId: String) {
        prefs.edit().putBoolean(profileKey(profileId, "play_store_shortcut_seeded"), true).apply()
    }

    fun getSavedCookieOrigins(profileId: String): Set<String> =
        prefs.getStringSet(profileKey(profileId, "cookie_origins"), emptySet())?.toSet() ?: emptySet()

    fun recordVisitedOrigin(profileId: String, isGuest: Boolean, origin: String) {
        if (isGuest || origin.isBlank()) return
        val existing = getSavedCookieOrigins(profileId).toMutableSet()
        if (existing.add(origin)) {
            // Keep bounded to avoid unbounded preference growth
            val trimmed = if (existing.size > 100) existing.take(100).toSet() else existing
            prefs.edit().putStringSet(profileKey(profileId, "cookie_origins"), trimmed).apply()
        }
    }

    /**
     * Snapshot outgoing profile's cookies into its namespaced store so they don't bleed
     * into the next profile. Never snapshots Guest profiles.
     */
    fun snapshotCookiesForProfile(profileId: String, isGuest: Boolean) {
        if (isGuest) return
        val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val origins = getSavedCookieOrigins(profileId)
        val editor = prefs.edit()
        origins.forEach { origin ->
            val rawCookie = runCatching { cookieManager.getCookie(origin) }.getOrNull()
            if (!rawCookie.isNullOrBlank()) {
                editor.putString(profileKey(profileId, "cookie_${origin.hashCode()}"), "$origin|||$rawCookie")
            }
        }
        editor.apply()
    }

    fun flushCookiesAndSnapshot(profileId: String, isGuest: Boolean) {
        if (isGuest) return
        runCatching {
            CookieManager.getInstance().flush()
        }
        snapshotCookiesForProfile(profileId, isGuest = false)
        activeLiveCookieProfileId = profileId
    }

    /**
     * Clear live WebView cookies & web storage (localStorage / IndexedDB) ONLY when switching
     * to a different profile or entering/leaving Guest mode. Reopening the same regular
     * profile keeps Android's live cookies and WebStorage completely intact.
     */
    fun switchWebViewSession(
        outgoingProfileId: String?,
        outgoingIsGuest: Boolean,
        incomingProfileId: String,
        incomingIsGuest: Boolean
    ) {
        val currentLiveOwner = activeLiveCookieProfileId

        // Same regular profile that already owns live WebView storage (e.g., cold relaunch):
        // DO NOT clear CookieManager or WebStorage — preserve every login session intact!
        if (!incomingIsGuest && !isGuestSessionDirty &&
            (currentLiveOwner == incomingProfileId || currentLiveOwner == null) &&
            (outgoingProfileId == null || outgoingProfileId == incomingProfileId)
        ) {
            activeLiveCookieProfileId = incomingProfileId
            return
        }

        // Snapshot outgoing regular profile before clearing live storage for the new profile
        val profileToSnapshot = outgoingProfileId ?: currentLiveOwner
        val snapshotIsGuest = outgoingIsGuest || (outgoingProfileId == null && isGuestSessionDirty)
        if (profileToSnapshot != null && profileToSnapshot != incomingProfileId && !snapshotIsGuest) {
            runCatching { CookieManager.getInstance().flush() }
            snapshotCookiesForProfile(profileToSnapshot, isGuest = false)
        }

        // Clear asynchronously and ONLY restore incoming profile's cookies AFTER removal completes
        // (previously, calling setCookie synchronously after removeAllCookies(null) caused the
        // pending removal to immediately wipe the newly restored cookies!)
        runCatching {
            WebStorage.getInstance().deleteAllData()
        }
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies {
                if (!incomingIsGuest) {
                    restoreCookiesForProfile(incomingProfileId)
                }
                cm.flush()
            }
        }

        activeLiveCookieProfileId = if (incomingIsGuest) null else incomingProfileId
        isGuestSessionDirty = incomingIsGuest
    }

    private fun restoreCookiesForProfile(profileId: String) {
        val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val prefix = profileKey(profileId, "cookie_")
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(prefix) && value is String) {
                val sep = value.indexOf("|||")
                if (sep > 0) {
                    val origin = value.substring(0, sep)
                    val cookieLine = value.substring(sep + 3)
                    cookieLine.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { cookie ->
                        val persistentCookie = if (cookie.contains("max-age=", true) || cookie.contains("expires=", true)) {
                            cookie
                        } else {
                            "$cookie; Path=/; Max-Age=2592000"
                        }
                        runCatching { cookieManager.setCookie(origin, persistentCookie) }
                    }
                }
            }
        }
        runCatching { cookieManager.flush() }
    }

    fun clearLiveCookiesAndStorage() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
        runCatching {
            WebStorage.getInstance().deleteAllData()
        }
        activeLiveCookieProfileId = null
    }

    /**
     * Deletes every namespaced SharedPreferences key owned by [profileId].
     * Called when deleting a profile or when exiting a Guest session.
     */
    fun clearProfileNamespace(profileId: String) {
        val prefix = "profile_${profileId}_"
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.forEach { key ->
            editor.remove(key)
        }
        if (lastUsedProfileId == profileId) {
            editor.remove(KEY_LAST_USED_PROFILE_ID)
        }
        if (defaultProfileId == profileId) {
            editor.remove(KEY_DEFAULT_PROFILE_ID)
        }
        if (activeLiveCookieProfileId == profileId) {
            editor.remove(KEY_ACTIVE_LIVE_COOKIE_PROFILE_ID)
        }
        editor.apply()
    }

    fun clearProfileCookieSnapshot(profileId: String) {
        val prefix = profileKey(profileId, "cookie_")
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.remove(profileKey(profileId, "cookie_origins"))
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "aura_profile_isolation_prefs"
        private const val KEY_STARTUP_MODE = "global_startup_mode"
        private const val KEY_LAST_USED_PROFILE_ID = "global_last_used_profile_id"
        private const val KEY_DEFAULT_PROFILE_ID = "global_default_profile_id"
        private const val KEY_FIRST_LAUNCH_DONE = "global_first_launch_done"
        private const val KEY_GUEST_SESSION_DIRTY = "global_guest_session_dirty"
        private const val KEY_ACTIVE_LIVE_COOKIE_PROFILE_ID = "global_active_live_cookie_profile_id"
    }
}
