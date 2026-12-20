package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class BrowserRepository(
    private val dao: AuraDao,
    val isolator: ProfileStorageIsolator
) {
    val profiles: Flow<List<ProfileEntity>> = dao.observeProfiles()

    suspend fun ensureSeedProfiles() {
        val regularCount = dao.countRegularProfiles()
        if (regularCount == 0) {
            val personalId = "profile_personal"
            val personal = ProfileEntity(
                id = personalId,
                name = "Personal",
                colorHex = ProfileColorPalette[0].hex,
                avatarText = "P",
                isGuest = false,
                isDefault = true,
                searchEngine = SearchEngine.GOOGLE.name,
                themeMode = ThemeMode.SYSTEM.name,
                homepageUrl = UrlUtils.DEFAULT_HOMEPAGE,
                textZoomPercent = 100
            )
            dao.upsertProfile(personal)
            seedShortcutsForProfile(personalId)
            ensureInitialTab(personalId)
            if (isolator.defaultProfileId == null) {
                isolator.defaultProfileId = personalId
            }
            if (isolator.lastUsedProfileId == null) {
                isolator.lastUsedProfileId = personalId
            }
        }
        ensureGuestProfileExists()
        ensurePlayStoreShortcutForExistingProfiles()
    }

    private suspend fun ensureGuestProfileExists(): ProfileEntity {
        val existing = dao.getGuestProfile()
        if (existing != null) return existing
        val guest = ProfileEntity(
            id = GUEST_PROFILE_ID,
            name = "Guest",
            colorHex = 0xFF64748B,
            avatarText = "G",
            isGuest = true,
            isDefault = false,
            searchEngine = SearchEngine.DUCKDUCKGO.name,
            themeMode = ThemeMode.SYSTEM.name,
            homepageUrl = UrlUtils.DEFAULT_HOMEPAGE
        )
        dao.upsertProfile(guest)
        seedShortcutsForProfile(guest.id)
        ensureInitialTab(guest.id)
        return guest
    }

    suspend fun seedShortcutsForProfile(profileId: String) {
        if (dao.countShortcuts(profileId) > 0) return
        val defaults = listOf(
            ShortcutEntity(UUID.randomUUID().toString(), profileId, "Play Store", PLAY_STORE_URL, 0xFF01875F, 0),
            ShortcutEntity(UUID.randomUUID().toString(), profileId, "Wikipedia", "https://en.m.wikipedia.org", 0xFF475569, 1),
            ShortcutEntity(UUID.randomUUID().toString(), profileId, "DuckDuckGo", "https://duckduckgo.com", 0xFFDE5833, 2),
            ShortcutEntity(UUID.randomUUID().toString(), profileId, "GitHub", "https://github.com", 0xFF24292F, 3),
            ShortcutEntity(UUID.randomUUID().toString(), profileId, "MDN Docs", "https://developer.mozilla.org", 0xFF1D4ED8, 4),
            ShortcutEntity(UUID.randomUUID().toString(), profileId, "BBC News", "https://www.bbc.com/news", 0xFFB80000, 5)
        )
        dao.upsertShortcuts(defaults)
        isolator.markPlayStoreShortcutSeeded(profileId)
    }

    private suspend fun ensurePlayStoreShortcutForExistingProfiles() {
        dao.getAllProfilesOnce().forEach { profile ->
            if (!isolator.hasSeededPlayStoreShortcut(profile.id)) {
                val existing = dao.getShortcutsOnce(profile.id)
                if (existing.none { it.url.contains("play.google.com", ignoreCase = true) }) {
                    dao.upsertShortcut(
                        ShortcutEntity(
                            id = UUID.randomUUID().toString(),
                            profileId = profile.id,
                            title = "Play Store",
                            url = PLAY_STORE_URL,
                            colorHex = 0xFF01875F,
                            orderIndex = -1
                        )
                    )
                }
                isolator.markPlayStoreShortcutSeeded(profile.id)
            }
        }
    }

    suspend fun createProfile(
        name: String,
        colorHex: Long,
        avatarText: String,
        pin: String?
    ): ProfileEntity {
        val (hash, salt) = if (!pin.isNullOrBlank()) PinSecurity.createStoredPin(pin) else null to null
        val profile = ProfileEntity(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Profile" },
            colorHex = colorHex,
            avatarText = avatarText.trim().ifBlank { name.firstOrNull()?.uppercase() ?: "A" },
            isGuest = false,
            pinHash = hash,
            pinSalt = salt,
            isDefault = false,
            lastUsedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(profile)
        seedShortcutsForProfile(profile.id)
        ensureInitialTab(profile.id)
        return profile
    }

    suspend fun updateProfile(profile: ProfileEntity) {
        dao.updateProfile(profile)
    }

    suspend fun deleteProfile(profileId: String) {
        if (profileId == GUEST_PROFILE_ID) return
        dao.deleteProfileById(profileId)
        isolator.clearProfileNamespace(profileId)
        // Ensure at least one regular profile always exists
        if (dao.countRegularProfiles() == 0) {
            ensureSeedProfiles()
        } else if (dao.getDefaultProfile() == null) {
            val fallback = dao.getProfileById(isolator.lastUsedProfileId ?: "")
            if (fallback != null && !fallback.isGuest) {
                setDefaultProfile(fallback.id)
            }
        }
    }

    suspend fun setDefaultProfile(profileId: String) {
        if (profileId == GUEST_PROFILE_ID) return
        dao.setDefaultProfile(profileId)
        isolator.defaultProfileId = profileId
    }

    suspend fun touchProfileUsed(profileId: String, isGuest: Boolean) {
        dao.touchProfileLastUsed(profileId, System.currentTimeMillis())
        if (!isGuest) {
            isolator.lastUsedProfileId = profileId
        }
    }

    suspend fun getProfileById(profileId: String): ProfileEntity? = dao.getProfileById(profileId)
    suspend fun getDefaultProfile(): ProfileEntity? = dao.getDefaultProfile()

    // --- Scoped observers ---
    fun observeTabs(profileId: String): Flow<List<TabEntity>> = dao.observeTabs(profileId)
    fun observeBookmarkFolders(profileId: String): Flow<List<BookmarkFolderEntity>> =
        dao.observeBookmarkFolders(profileId)
    fun observeBookmarks(profileId: String): Flow<List<BookmarkEntity>> = dao.observeBookmarks(profileId)
    fun observeHistory(profileId: String): Flow<List<HistoryEntity>> = dao.observeHistory(profileId)
    fun observeReadingList(profileId: String): Flow<List<ReadingListEntity>> =
        dao.observeReadingList(profileId)
    fun observeDownloads(profileId: String): Flow<List<DownloadEntity>> = dao.observeDownloads(profileId)
    fun observeShortcuts(profileId: String): Flow<List<ShortcutEntity>> = dao.observeShortcuts(profileId)

    // --- Tab operations ---
    suspend fun ensureInitialTab(profileId: String): TabEntity {
        val existing = dao.getTabsOnce(profileId)
        if (existing.isNotEmpty()) return existing.first()
        val tab = TabEntity(
            id = UUID.randomUUID().toString(),
            profileId = profileId,
            url = UrlUtils.NEW_TAB_URL,
            title = "New Tab",
            orderIndex = 0
        )
        dao.upsertTab(tab)
        return tab
    }

    suspend fun upsertTab(tab: TabEntity) = dao.upsertTab(tab)
    suspend fun upsertTabs(tabs: List<TabEntity>) = dao.upsertTabs(tabs)
    suspend fun deleteTab(profileId: String, tabId: String) = dao.deleteTab(profileId, tabId)
    suspend fun deleteAllTabs(profileId: String) = dao.deleteAllTabs(profileId)

    // --- Bookmarks & Folders ---
    suspend fun addBookmarkFolder(profileId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        dao.upsertBookmarkFolder(
            BookmarkFolderEntity(
                id = UUID.randomUUID().toString(),
                profileId = profileId,
                name = trimmed
            )
        )
    }

    suspend fun deleteBookmarkFolder(profileId: String, folderId: String) {
        dao.clearFolderFromBookmarks(profileId, folderId)
        dao.deleteBookmarkFolder(profileId, folderId)
    }

    suspend fun addBookmark(profileId: String, title: String, url: String, folderId: String?) {
        dao.upsertBookmark(
            BookmarkEntity(
                id = UUID.randomUUID().toString(),
                profileId = profileId,
                folderId = folderId,
                title = title.ifBlank { UrlUtils.extractHost(url) },
                url = url
            )
        )
    }

    suspend fun deleteBookmark(profileId: String, bookmarkId: String) =
        dao.deleteBookmark(profileId, bookmarkId)

    suspend fun deleteBookmarkByUrl(profileId: String, url: String) =
        dao.deleteBookmarkByUrl(profileId, url)

    // --- History ---
    suspend fun addHistory(profileId: String, title: String, url: String) {
        if (url.isBlank() || url == UrlUtils.NEW_TAB_URL) return
        dao.insertHistory(
            HistoryEntity(
                profileId = profileId,
                title = title.ifBlank { UrlUtils.extractHost(url) },
                url = url,
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryItem(profileId: String, id: Long) = dao.deleteHistoryItem(profileId, id)
    suspend fun clearHistory(profileId: String) = dao.clearHistory(profileId)

    // --- Reading List ---
    suspend fun saveToReadingList(profileId: String, title: String, url: String) {
        if (url.isBlank() || url == UrlUtils.NEW_TAB_URL) return
        dao.upsertReadingItem(
            ReadingListEntity(
                id = UUID.randomUUID().toString(),
                profileId = profileId,
                title = title.ifBlank { UrlUtils.extractHost(url) },
                url = url
            )
        )
    }

    suspend fun toggleReadingItemRead(profileId: String, id: String, isRead: Boolean) =
        dao.setReadingItemRead(profileId, id, isRead)

    suspend fun deleteReadingItem(profileId: String, id: String) =
        dao.deleteReadingItem(profileId, id)

    // --- Downloads ---
    suspend fun addDownload(download: DownloadEntity) = dao.upsertDownload(download)
    suspend fun deleteDownload(profileId: String, id: String) = dao.deleteDownload(profileId, id)
    suspend fun clearDownloads(profileId: String) = dao.clearDownloads(profileId)

    // --- Shortcuts ---
    suspend fun addShortcut(profileId: String, title: String, url: String, colorHex: Long) {
        val normalized = UrlUtils.resolveInput(url, SearchEngine.GOOGLE)
        val order = dao.countShortcuts(profileId)
        dao.upsertShortcut(
            ShortcutEntity(
                id = UUID.randomUUID().toString(),
                profileId = profileId,
                title = title.trim().ifBlank { UrlUtils.extractHost(normalized) },
                url = normalized,
                colorHex = colorHex,
                orderIndex = order
            )
        )
    }

    suspend fun deleteShortcut(profileId: String, shortcutId: String) =
        dao.deleteShortcut(profileId, shortcutId)

    // --- Guest profile full wipe on exit ---
    suspend fun wipeGuestProfileData(onlyIfDirty: Boolean = false) {
        val guestId = GUEST_PROFILE_ID
        val shouldClearWebData = !onlyIfDirty || isolator.isGuestSessionDirty
        dao.deleteAllTabs(guestId)
        dao.deleteAllBookmarks(guestId)
        dao.deleteAllFolders(guestId)
        dao.clearHistory(guestId)
        dao.deleteAllReadingList(guestId)
        dao.clearDownloads(guestId)
        isolator.clearProfileNamespace(guestId)
        if (shouldClearWebData) {
            isolator.clearLiveCookiesAndStorage()
        }
        isolator.isGuestSessionDirty = false
        ensureGuestProfileExists()
        ensureInitialTab(guestId)
    }

    companion object {
        const val GUEST_PROFILE_ID = "profile_guest_ephemeral"
        const val PLAY_STORE_URL = "https://play.google.com/store/apps"
    }
}
