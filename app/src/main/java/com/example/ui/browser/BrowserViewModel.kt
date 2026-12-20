package com.example.ui.browser

import android.app.Application
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuraDatabase
import com.example.data.BookmarkEntity
import com.example.data.BookmarkFolderEntity
import com.example.data.BrowserRepository
import com.example.data.BrowserScreen
import com.example.data.DownloadEntity
import com.example.data.DownloadStatus
import com.example.data.HistoryEntity
import com.example.data.PinSecurity
import com.example.data.ProfileEntity
import com.example.data.ProfileStorageIsolator
import com.example.data.ReadingListEntity
import com.example.data.SearchEngine
import com.example.data.ShortcutEntity
import com.example.data.StartupMode
import com.example.data.TabEntity
import com.example.data.TabUiModel
import com.example.data.ThemeMode
import com.example.data.UrlUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URI
import java.util.UUID

sealed class WebViewCommand {
    data class LoadUrl(val tabId: String, val url: String) : WebViewCommand()
    data class Reload(val tabId: String) : WebViewCommand()
    data class Stop(val tabId: String) : WebViewCommand()
    data class GoBack(val tabId: String) : WebViewCommand()
    data class GoForward(val tabId: String) : WebViewCommand()
    data class FindAll(val tabId: String, val query: String) : WebViewCommand()
    data class FindNext(val tabId: String, val forward: Boolean) : WebViewCommand()
    data class ClearFind(val tabId: String) : WebViewCommand()
    data class DestroyTab(val tabId: String) : WebViewCommand()
    data object DestroyAll : WebViewCommand()
}

data class BrowserUiState(
    val isReady: Boolean = false,
    val currentScreen: BrowserScreen = BrowserScreen.ProfilePicker,
    val profiles: List<ProfileEntity> = emptyList(),
    val activeProfile: ProfileEntity? = null,
    val startupMode: StartupMode = StartupMode.ASK_EVERY_TIME,
    val pendingUnlockProfile: ProfileEntity? = null,
    val pinError: String? = null,
    val tabs: List<TabUiModel> = emptyList(),
    val activeTabId: String? = null,
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val bookmarkFolders: List<BookmarkFolderEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val readingList: List<ReadingListEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val shortcuts: List<ShortcutEntity> = emptyList(),
    val isFindInPageOpen: Boolean = false,
    val findQuery: String = "",
    val findActiveMatch: Int = 0,
    val findTotalMatches: Int = 0,
    val toastMessage: String? = null,
    val showPrivateInSwitcher: Boolean = false
) {
    val activeTab: TabUiModel? get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val normalTabs: List<TabUiModel> get() = tabs.filter { !it.isPrivate }.sortedBy { it.orderIndex }
    val privateTabs: List<TabUiModel> get() = tabs.filter { it.isPrivate }.sortedBy { it.orderIndex }
    val isCurrentTabBookmarked: Boolean
        get() {
            val url = activeTab?.url ?: return false
            if (url == UrlUtils.NEW_TAB_URL) return false
            return bookmarks.any { it.url == url }
        }
    val isCurrentTabInReadingList: Boolean
        get() {
            val url = activeTab?.url ?: return false
            if (url == UrlUtils.NEW_TAB_URL) return false
            return readingList.any { it.url == url }
        }
    val searchEngine: SearchEngine
        get() = SearchEngine.fromName(activeProfile?.searchEngine ?: SearchEngine.GOOGLE.name)
    val themeMode: ThemeMode
        get() = ThemeMode.fromName(activeProfile?.themeMode ?: ThemeMode.SYSTEM.name)
}

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val isolator = ProfileStorageIsolator(application)
    private val dao = AuraDatabase.getInstance(application).auraDao()
    val repository = BrowserRepository(dao, isolator)

    private val _uiState = MutableStateFlow(BrowserUiState(startupMode = isolator.startupMode))
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val _commands = MutableSharedFlow<WebViewCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<WebViewCommand> = _commands.asSharedFlow()

    private val activeProfileIdFlow = MutableStateFlow<String?>(null)

    // In-memory runtime metadata per tab (back/forward, progress, error, private tabs!)
    private val privateTabsMemory = mutableListOf<TabUiModel>()
    private val runtimeTabMeta = mutableMapOf<String, TabRuntimeMeta>()
    private var lastPersistedHistoryUrlByTab = mutableMapOf<String, String>()
    private var pendingExternalUrl: String? = null

    private data class TabRuntimeMeta(
        val canGoBack: Boolean = false,
        val canGoForward: Boolean = false,
        val isLoading: Boolean = false,
        val progress: Int = 0,
        val errorMessage: String? = null
    )

    init {
        observeProfiles()
        observeScopedProfileData()
        initializeApp()
    }

    private fun initializeApp() {
        viewModelScope.launch {
            repository.ensureSeedProfiles()
            repository.wipeGuestProfileData(onlyIfDirty = true)
            val mode = isolator.startupMode
            val targetId: String? = when (mode) {
                StartupMode.ASK_EVERY_TIME -> null
                StartupMode.DEFAULT_PROFILE -> repository.getDefaultProfile()?.id
                    ?: isolator.defaultProfileId
                StartupMode.LAST_USED -> isolator.lastUsedProfileId
                    ?: repository.getDefaultProfile()?.id
            }

            if (targetId != null && isolator.hasCompletedFirstLaunch) {
                val profile = repository.getProfileById(targetId)
                if (profile != null && !profile.isGuest) {
                    if (profile.hasPin) {
                        _uiState.update {
                            it.copy(
                                isReady = true,
                                currentScreen = BrowserScreen.ProfilePicker,
                                pendingUnlockProfile = profile
                            )
                        }
                    } else {
                        activateProfileInternal(profile)
                        _uiState.update { it.copy(isReady = true) }
                    }
                    return@launch
                }
            }

            _uiState.update {
                it.copy(
                    isReady = true,
                    currentScreen = BrowserScreen.ProfilePicker
                )
            }
        }
    }

    private fun observeProfiles() {
        viewModelScope.launch {
            repository.profiles.collect { list ->
                val currentActiveId = _uiState.value.activeProfile?.id
                val updatedActive = if (currentActiveId != null) {
                    list.firstOrNull { it.id == currentActiveId }
                } else null
                _uiState.update {
                    it.copy(
                        profiles = list,
                        activeProfile = updatedActive ?: it.activeProfile
                    )
                }
            }
        }
    }

    private fun observeScopedProfileData() {
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeTabs(id) }
                .collect { dbTabs -> rebuildCombinedTabs(dbTabs) }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeBookmarks(id) }
                .collect { list -> _uiState.update { it.copy(bookmarks = list) } }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeBookmarkFolders(id) }
                .collect { list -> _uiState.update { it.copy(bookmarkFolders = list) } }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeHistory(id) }
                .collect { list -> _uiState.update { it.copy(history = list) } }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeReadingList(id) }
                .collect { list -> _uiState.update { it.copy(readingList = list) } }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeDownloads(id) }
                .collect { list -> _uiState.update { it.copy(downloads = list) } }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeShortcuts(id) }
                .collect { list -> _uiState.update { it.copy(shortcuts = list) } }
        }
    }

    private fun rebuildCombinedTabs(dbTabs: List<TabEntity>) {
        val activeProfileId = activeProfileIdFlow.value ?: return
        val normalModels = dbTabs.map { entity ->
            val meta = runtimeTabMeta[entity.id] ?: TabRuntimeMeta()
            TabUiModel(
                id = entity.id,
                profileId = entity.profileId,
                url = entity.url,
                title = entity.title,
                isPrivate = false,
                orderIndex = entity.orderIndex,
                canGoBack = meta.canGoBack,
                canGoForward = meta.canGoForward,
                isLoading = meta.isLoading,
                progress = meta.progress,
                errorMessage = meta.errorMessage,
                desktopSite = entity.desktopSite,
                updatedAt = entity.updatedAt
            )
        }
        val privateModels = privateTabsMemory
            .filter { it.profileId == activeProfileId }
            .map { tab ->
                val meta = runtimeTabMeta[tab.id] ?: TabRuntimeMeta()
                tab.copy(
                    canGoBack = meta.canGoBack,
                    canGoForward = meta.canGoForward,
                    isLoading = meta.isLoading,
                    progress = meta.progress,
                    errorMessage = meta.errorMessage
                )
            }

        val combined = normalModels + privateModels
        val desiredTabId = _uiState.value.activeTabId
            ?: isolator.getActiveTabId(activeProfileId)
        val resolvedActiveId = combined.firstOrNull { it.id == desiredTabId }?.id
            ?: normalModels.firstOrNull()?.id
            ?: privateModels.firstOrNull()?.id

        _uiState.update {
            it.copy(
                tabs = combined,
                activeTabId = resolvedActiveId
            )
        }
    }

    private fun syncCurrentTabsFromMemory() {
        val activeProfileId = activeProfileIdFlow.value ?: return
        val currentNormal = _uiState.value.tabs.filter { !it.isPrivate && it.profileId == activeProfileId }
        val updatedNormals = currentNormal.map { tab ->
            val meta = runtimeTabMeta[tab.id] ?: TabRuntimeMeta()
            tab.copy(
                canGoBack = meta.canGoBack,
                canGoForward = meta.canGoForward,
                isLoading = meta.isLoading,
                progress = meta.progress,
                errorMessage = meta.errorMessage
            )
        }
        val updatedPrivates = privateTabsMemory
            .filter { it.profileId == activeProfileId }
            .map { tab ->
                val meta = runtimeTabMeta[tab.id] ?: TabRuntimeMeta()
                tab.copy(
                    canGoBack = meta.canGoBack,
                    canGoForward = meta.canGoForward,
                    isLoading = meta.isLoading,
                    progress = meta.progress,
                    errorMessage = meta.errorMessage
                )
            }
        val combined = updatedNormals + updatedPrivates
        _uiState.update { state ->
            val resolvedId = combined.firstOrNull { it.id == state.activeTabId }?.id
                ?: combined.firstOrNull()?.id
            state.copy(tabs = combined, activeTabId = resolvedId)
        }
    }

    // --- Profile Management ---

    fun handleIncomingExternalUrl(url: String?) {
        if (url.isNullOrBlank()) return
        val active = _uiState.value.activeProfile
        if (active != null && _uiState.value.currentScreen != BrowserScreen.ProfilePicker) {
            createNewTab(url = url, isPrivate = false)
        } else {
            pendingExternalUrl = url
        }
    }

    fun requestSelectProfile(profile: ProfileEntity) {
        if (profile.id == _uiState.value.activeProfile?.id) {
            _uiState.update { it.copy(currentScreen = BrowserScreen.Browser) }
            return
        }
        if (profile.hasPin) {
            _uiState.update { it.copy(pendingUnlockProfile = profile, pinError = null) }
        } else {
            viewModelScope.launch { activateProfileInternal(profile) }
        }
    }

    fun submitPinUnlock(pin: String) {
        val target = _uiState.value.pendingUnlockProfile ?: return
        if (PinSecurity.verifyPin(pin, target.pinHash, target.pinSalt)) {
            _uiState.update { it.copy(pendingUnlockProfile = null, pinError = null) }
            viewModelScope.launch { activateProfileInternal(target) }
        } else {
            _uiState.update { it.copy(pinError = "Incorrect PIN. Try again.") }
        }
    }

    fun dismissPinUnlock() {
        _uiState.update { it.copy(pendingUnlockProfile = null, pinError = null) }
    }

    private suspend fun activateProfileInternal(incoming: ProfileEntity) {
        val outgoing = _uiState.value.activeProfile

        // Wipe outgoing Guest session completely when leaving it!
        if (outgoing != null && outgoing.isGuest && outgoing.id != incoming.id) {
            _commands.tryEmit(WebViewCommand.DestroyAll)
            privateTabsMemory.clear()
            runtimeTabMeta.clear()
            repository.wipeGuestProfileData()
        } else if (outgoing != null && outgoing.id != incoming.id) {
            // Destroy outgoing profile's WebViews and private tabs so nothing bleeds over
            _commands.tryEmit(WebViewCommand.DestroyAll)
            privateTabsMemory.clear()
            runtimeTabMeta.clear()
        }

        // Swap isolated WebView cookies & storage
        isolator.switchWebViewSession(
            outgoingProfileId = outgoing?.id,
            outgoingIsGuest = outgoing?.isGuest ?: false,
            incomingProfileId = incoming.id,
            incomingIsGuest = incoming.isGuest
        )

        isolator.hasCompletedFirstLaunch = true
        repository.touchProfileUsed(incoming.id, incoming.isGuest)
        val firstTab = repository.ensureInitialTab(incoming.id)
        val savedActiveTabId = isolator.getActiveTabId(incoming.id) ?: firstTab.id

        lastPersistedHistoryUrlByTab.clear()
        activeProfileIdFlow.value = incoming.id

        _uiState.update {
            it.copy(
                activeProfile = incoming,
                activeTabId = savedActiveTabId,
                currentScreen = BrowserScreen.Browser,
                isFindInPageOpen = false,
                findQuery = "",
                showPrivateInSwitcher = false
            )
        }

        val extUrl = pendingExternalUrl
        if (!extUrl.isNullOrBlank()) {
            pendingExternalUrl = null
            createNewTab(url = extUrl, isPrivate = false)
        }
    }

    fun openProfilePicker() {
        _uiState.update {
            it.copy(
                currentScreen = BrowserScreen.ProfilePicker,
                isFindInPageOpen = false
            )
        }
    }

    fun exitGuestSessionIfActive() {
        val active = _uiState.value.activeProfile ?: return
        if (!active.isGuest) return
        viewModelScope.launch {
            _commands.tryEmit(WebViewCommand.DestroyAll)
            privateTabsMemory.clear()
            runtimeTabMeta.clear()
            repository.wipeGuestProfileData()
            activeProfileIdFlow.value = null
            _uiState.update {
                it.copy(
                    activeProfile = null,
                    tabs = emptyList(),
                    activeTabId = null,
                    currentScreen = BrowserScreen.ProfilePicker,
                    toastMessage = "Guest session wiped"
                )
            }
        }
    }

    fun createProfile(name: String, colorHex: Long, avatarText: String, pin: String?, switchNow: Boolean = true) {
        viewModelScope.launch {
            val created = repository.createProfile(name, colorHex, avatarText, pin)
            if (switchNow) {
                activateProfileInternal(created)
            } else {
                showToast("Profile \"${created.name}\" created")
            }
        }
    }

    fun updateProfileIdentity(profile: ProfileEntity, name: String, colorHex: Long, avatarText: String) {
        viewModelScope.launch {
            val updated = profile.copy(
                name = name.trim().ifBlank { profile.name },
                colorHex = colorHex,
                avatarText = avatarText.trim().ifBlank { profile.avatarText }
            )
            repository.updateProfile(updated)
            showToast("Profile updated")
        }
    }

    fun setProfilePin(profile: ProfileEntity, newPin: String?) {
        viewModelScope.launch {
            val (hash, salt) = if (newPin.isNullOrBlank()) {
                null to null
            } else {
                PinSecurity.createStoredPin(newPin)
            }
            repository.updateProfile(profile.copy(pinHash = hash, pinSalt = salt))
            showToast(if (newPin.isNullOrBlank()) "PIN removed" else "PIN lock enabled")
        }
    }

    fun setDefaultProfile(profileId: String) {
        viewModelScope.launch {
            repository.setDefaultProfile(profileId)
            showToast("Default profile updated")
        }
    }

    fun deleteProfile(profile: ProfileEntity) {
        if (profile.isGuest) return
        viewModelScope.launch {
            val wasActive = _uiState.value.activeProfile?.id == profile.id
            if (wasActive) {
                _commands.tryEmit(WebViewCommand.DestroyAll)
                activeProfileIdFlow.value = null
            }
            repository.deleteProfile(profile.id)
            if (wasActive) {
                _uiState.update {
                    it.copy(
                        activeProfile = null,
                        tabs = emptyList(),
                        activeTabId = null,
                        currentScreen = BrowserScreen.ProfilePicker
                    )
                }
            }
            showToast("Profile deleted")
        }
    }

    // --- Navigation between app screens ---

    fun navigateTo(screen: BrowserScreen) {
        _uiState.update {
            it.copy(
                currentScreen = screen,
                isFindInPageOpen = if (screen != BrowserScreen.Browser) false else it.isFindInPageOpen,
                showPrivateInSwitcher = if (screen == BrowserScreen.TabSwitcher) {
                    it.activeTab?.isPrivate == true
                } else {
                    it.showPrivateInSwitcher
                }
            )
        }
    }

    fun setSwitcherMode(isPrivate: Boolean) {
        _uiState.update { it.copy(showPrivateInSwitcher = isPrivate) }
    }

    // --- Tabs ---

    fun createNewTab(url: String = UrlUtils.NEW_TAB_URL, isPrivate: Boolean = false) {
        val profile = _uiState.value.activeProfile ?: return
        val tabId = UUID.randomUUID().toString()
        val resolvedUrl = if (url == UrlUtils.NEW_TAB_URL) UrlUtils.NEW_TAB_URL else UrlUtils.resolveInput(url, _uiState.value.searchEngine)
        val initialTitle = if (resolvedUrl == UrlUtils.NEW_TAB_URL) {
            if (isPrivate) "Private Tab" else "New Tab"
        } else {
            UrlUtils.extractHost(resolvedUrl)
        }

        if (isPrivate) {
            val nextOrder = privateTabsMemory.count { it.profileId == profile.id }
            val privateTab = TabUiModel(
                id = tabId,
                profileId = profile.id,
                url = resolvedUrl,
                title = initialTitle,
                isPrivate = true,
                orderIndex = nextOrder,
                desktopSite = profile.desktopSiteDefault
            )
            privateTabsMemory.add(privateTab)
            _uiState.update {
                it.copy(
                    activeTabId = tabId,
                    currentScreen = BrowserScreen.Browser,
                    showPrivateInSwitcher = true
                )
            }
            syncCurrentTabsFromMemory()
        } else {
            viewModelScope.launch {
                val nextOrder = _uiState.value.normalTabs.size
                val entity = TabEntity(
                    id = tabId,
                    profileId = profile.id,
                    url = resolvedUrl,
                    title = initialTitle,
                    orderIndex = nextOrder,
                    desktopSite = profile.desktopSiteDefault
                )
                isolator.setActiveTabId(profile.id, tabId)
                _uiState.update {
                    it.copy(
                        activeTabId = tabId,
                        currentScreen = BrowserScreen.Browser,
                        showPrivateInSwitcher = false
                    )
                }
                repository.upsertTab(entity)
            }
        }
    }

    fun selectTab(tabId: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (!tab.isPrivate) {
            isolator.setActiveTabId(profileId, tabId)
        }
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                currentScreen = BrowserScreen.Browser,
                isFindInPageOpen = false,
                findQuery = ""
            )
        }
    }

    fun swipeToAdjacentTab(delta: Int) {
        val current = _uiState.value.activeTab ?: return
        val pool = if (current.isPrivate) _uiState.value.privateTabs else _uiState.value.normalTabs
        if (pool.size < 2) return
        val idx = pool.indexOfFirst { it.id == current.id }
        if (idx < 0) return
        val nextIdx = (idx + delta + pool.size) % pool.size
        selectTab(pool[nextIdx].id)
    }

    fun closeTab(tabId: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        val target = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _commands.tryEmit(WebViewCommand.DestroyTab(tabId))
        runtimeTabMeta.remove(tabId)
        lastPersistedHistoryUrlByTab.remove(tabId)

        if (target.isPrivate) {
            privateTabsMemory.removeAll { it.id == tabId }
            // If that was the last private tab, wipe live cookies/cache for safety
            if (privateTabsMemory.none { it.profileId == profileId }) {
                isolator.clearLiveCookiesAndStorage()
            }
            syncCurrentTabsFromMemory()
        } else {
            viewModelScope.launch {
                val remaining = _uiState.value.normalTabs.filter { it.id != tabId }
                repository.deleteTab(profileId, tabId)
                if (remaining.isEmpty()) {
                    createNewTab(UrlUtils.NEW_TAB_URL, isPrivate = false)
                } else if (_uiState.value.activeTabId == tabId) {
                    val nextId = remaining.last().id
                    isolator.setActiveTabId(profileId, nextId)
                    _uiState.update { it.copy(activeTabId = nextId) }
                }
            }
        }
    }

    fun closeAllTabs(isPrivate: Boolean) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        if (isPrivate) {
            val ids = privateTabsMemory.filter { it.profileId == profileId }.map { it.id }
            ids.forEach {
                _commands.tryEmit(WebViewCommand.DestroyTab(it))
                runtimeTabMeta.remove(it)
            }
            privateTabsMemory.removeAll { it.profileId == profileId }
            isolator.clearLiveCookiesAndStorage()
            syncCurrentTabsFromMemory()
            showToast("All private tabs closed")
        } else {
            val ids = _uiState.value.normalTabs.map { it.id }
            ids.forEach {
                _commands.tryEmit(WebViewCommand.DestroyTab(it))
                runtimeTabMeta.remove(it)
            }
            viewModelScope.launch {
                repository.deleteAllTabs(profileId)
                val fresh = repository.ensureInitialTab(profileId)
                isolator.setActiveTabId(profileId, fresh.id)
                _uiState.update { it.copy(activeTabId = fresh.id) }
            }
        }
    }

    fun moveTab(tabId: String, direction: Int, isPrivate: Boolean) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        if (isPrivate) {
            val list = privateTabsMemory.filter { it.profileId == profileId }.sortedBy { it.orderIndex }.toMutableList()
            val idx = list.indexOfFirst { it.id == tabId }
            val newIdx = (idx + direction).coerceIn(0, list.lastIndex)
            if (idx < 0 || idx == newIdx) return
            val moved = list.removeAt(idx)
            list.add(newIdx, moved)
            privateTabsMemory.removeAll { it.profileId == profileId }
            list.forEachIndexed { index, tab ->
                privateTabsMemory.add(tab.copy(orderIndex = index))
            }
            syncCurrentTabsFromMemory()
        } else {
            val list = _uiState.value.normalTabs.toMutableList()
            val idx = list.indexOfFirst { it.id == tabId }
            val newIdx = (idx + direction).coerceIn(0, list.lastIndex)
            if (idx < 0 || idx == newIdx) return
            val moved = list.removeAt(idx)
            list.add(newIdx, moved)
            viewModelScope.launch {
                val updated = list.mapIndexed { index, tab ->
                    TabEntity(
                        id = tab.id,
                        profileId = profileId,
                        url = tab.url,
                        title = tab.title,
                        orderIndex = index,
                        desktopSite = tab.desktopSite,
                        updatedAt = tab.updatedAt
                    )
                }
                repository.upsertTabs(updated)
            }
        }
    }

    // --- Browsing Actions ---

    fun submitAddress(input: String) {
        val tab = _uiState.value.activeTab ?: return
        val targetUrl = UrlUtils.resolveInput(input, _uiState.value.searchEngine)
        runtimeTabMeta[tab.id] = (runtimeTabMeta[tab.id] ?: TabRuntimeMeta()).copy(
            errorMessage = null,
            isLoading = targetUrl != UrlUtils.NEW_TAB_URL,
            progress = if (targetUrl == UrlUtils.NEW_TAB_URL) 0 else 15
        )
        updateTabContent(
            tabId = tab.id,
            url = targetUrl,
            title = if (targetUrl == UrlUtils.NEW_TAB_URL) {
                if (tab.isPrivate) "Private Tab" else "New Tab"
            } else {
                UrlUtils.extractHost(targetUrl)
            },
            isPrivate = tab.isPrivate
        )
        if (targetUrl != UrlUtils.NEW_TAB_URL) {
            _commands.tryEmit(WebViewCommand.LoadUrl(tab.id, targetUrl))
        }
        _uiState.update { it.copy(currentScreen = BrowserScreen.Browser, isFindInPageOpen = false) }
    }

    fun openUrlInActiveTab(url: String) {
        submitAddress(url)
    }

    fun goHome() {
        val home = _uiState.value.activeProfile?.homepageUrl ?: UrlUtils.NEW_TAB_URL
        submitAddress(home)
    }

    fun goBack() {
        val tab = _uiState.value.activeTab ?: return
        _commands.tryEmit(WebViewCommand.GoBack(tab.id))
    }

    fun goForward() {
        val tab = _uiState.value.activeTab ?: return
        _commands.tryEmit(WebViewCommand.GoForward(tab.id))
    }

    fun reloadOrStop() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.isNewTab) return
        if (tab.isLoading) {
            _commands.tryEmit(WebViewCommand.Stop(tab.id))
        } else {
            runtimeTabMeta[tab.id] = (runtimeTabMeta[tab.id] ?: TabRuntimeMeta()).copy(errorMessage = null)
            syncCurrentTabsFromMemory()
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
    }

    fun toggleDesktopSiteForActiveTab() {
        val tab = _uiState.value.activeTab ?: return
        val newDesktop = !tab.desktopSite
        if (tab.isPrivate) {
            val idx = privateTabsMemory.indexOfFirst { it.id == tab.id }
            if (idx >= 0) privateTabsMemory[idx] = privateTabsMemory[idx].copy(desktopSite = newDesktop)
            syncCurrentTabsFromMemory()
        } else {
            viewModelScope.launch {
                repository.upsertTab(
                    TabEntity(
                        id = tab.id,
                        profileId = tab.profileId,
                        url = tab.url,
                        title = tab.title,
                        orderIndex = tab.orderIndex,
                        desktopSite = newDesktop,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        if (!tab.isNewTab) {
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
        showToast(if (newDesktop) "Desktop site enabled" else "Mobile site enabled")
    }

    // --- WebView callbacks ---

    fun onWebPageStarted(tabId: String, url: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        runtimeTabMeta[tabId] = (runtimeTabMeta[tabId] ?: TabRuntimeMeta()).copy(
            isLoading = true,
            progress = 12,
            errorMessage = null
        )
        if (!tab.isPrivate && tab.profileId == _uiState.value.activeProfile?.id) {
            val isGuest = _uiState.value.activeProfile?.isGuest == true
            runCatching {
                val uri = URI(url)
                if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                    isolator.recordVisitedOrigin(tab.profileId, isGuest, "${uri.scheme}://${uri.host}")
                }
            }
        }
        updateTabContent(tabId, url, tab.title.ifBlank { UrlUtils.extractHost(url) }, tab.isPrivate)
    }

    fun onWebProgressChanged(tabId: String, progress: Int) {
        runtimeTabMeta[tabId] = (runtimeTabMeta[tabId] ?: TabRuntimeMeta()).copy(
            progress = progress,
            isLoading = progress in 1..99
        )
        syncCurrentTabsFromMemory()
    }

    fun onWebPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        runtimeTabMeta[tabId] = (runtimeTabMeta[tabId] ?: TabRuntimeMeta()).copy(
            isLoading = false,
            progress = 100,
            canGoBack = canGoBack,
            canGoForward = canGoForward
        )
        val cleanTitle = title.ifBlank { UrlUtils.extractHost(url) }
        updateTabContent(tabId, url, cleanTitle, tab.isPrivate)

        // Never persist history or cookies for Private/Incognito tabs!
        if (!tab.isPrivate && url != UrlUtils.NEW_TAB_URL && url.startsWith("http")) {
            val isGuest = _uiState.value.activeProfile?.isGuest == true
            if (!isGuest) {
                runCatching {
                    val uri = URI(url)
                    if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                        isolator.recordVisitedOrigin(tab.profileId, false, "${uri.scheme}://${uri.host}")
                    }
                }
                isolator.flushCookiesAndSnapshot(tab.profileId, false)
            }
            val lastUrl = lastPersistedHistoryUrlByTab[tabId]
            if (lastUrl != url) {
                lastPersistedHistoryUrlByTab[tabId] = url
                viewModelScope.launch {
                    repository.addHistory(tab.profileId, cleanTitle, url)
                }
            }
        }
    }

    fun persistActiveSession() {
        val active = _uiState.value.activeProfile ?: return
        if (active.isGuest) return
        val activeTab = _uiState.value.activeTab
        if (activeTab?.isPrivate == true) return
        isolator.flushCookiesAndSnapshot(active.id, isGuest = false)
    }

    fun onWebTitleReceived(tabId: String, title: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (title.isBlank()) return
        updateTabContent(tabId, tab.url, title, tab.isPrivate)
    }

    fun onWebError(tabId: String, errorDescription: String) {
        runtimeTabMeta[tabId] = (runtimeTabMeta[tabId] ?: TabRuntimeMeta()).copy(
            isLoading = false,
            progress = 0,
            errorMessage = errorDescription
        )
        syncCurrentTabsFromMemory()
    }

    fun onFindMatchesUpdated(activeMatchOrdinal: Int, numberOfMatches: Int) {
        _uiState.update {
            it.copy(
                findActiveMatch = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0,
                findTotalMatches = numberOfMatches
            )
        }
    }

    private fun updateTabContent(tabId: String, url: String, title: String, isPrivate: Boolean) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        if (isPrivate) {
            val idx = privateTabsMemory.indexOfFirst { it.id == tabId }
            if (idx >= 0) {
                privateTabsMemory[idx] = privateTabsMemory[idx].copy(
                    url = url,
                    title = title,
                    updatedAt = System.currentTimeMillis()
                )
            }
            syncCurrentTabsFromMemory()
        } else if (tab != null) {
            val unchanged = tab.url == url && tab.title == title
            if (!unchanged) {
                viewModelScope.launch {
                    repository.upsertTab(
                        TabEntity(
                            id = tab.id,
                            profileId = tab.profileId,
                            url = url,
                            title = title,
                            orderIndex = tab.orderIndex,
                            desktopSite = tab.desktopSite,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            } else {
                syncCurrentTabsFromMemory()
            }
        }
    }

    // --- Find in Page ---

    fun toggleFindInPage(open: Boolean) {
        val tab = _uiState.value.activeTab
        if (!open && tab != null) {
            _commands.tryEmit(WebViewCommand.ClearFind(tab.id))
        }
        _uiState.update {
            it.copy(
                isFindInPageOpen = open,
                findQuery = if (open) it.findQuery else "",
                findActiveMatch = 0,
                findTotalMatches = 0
            )
        }
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findQuery = query) }
        val tab = _uiState.value.activeTab ?: return
        if (query.isBlank()) {
            _commands.tryEmit(WebViewCommand.ClearFind(tab.id))
            _uiState.update { it.copy(findActiveMatch = 0, findTotalMatches = 0) }
        } else {
            _commands.tryEmit(WebViewCommand.FindAll(tab.id, query))
        }
    }

    fun findNext(forward: Boolean) {
        val tab = _uiState.value.activeTab ?: return
        if (_uiState.value.findQuery.isBlank()) return
        _commands.tryEmit(WebViewCommand.FindNext(tab.id, forward))
    }

    // --- Bookmarks, Folders, History, Reading List, Downloads, Shortcuts ---

    fun addBookmark(title: String, url: String, folderId: String?) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.addBookmark(profileId, title, url, folderId)
            showToast("Saved to bookmarks")
        }
    }

    fun removeBookmarkByUrl(url: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.deleteBookmarkByUrl(profileId, url)
            showToast("Bookmark removed")
        }
    }

    fun deleteBookmark(id: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteBookmark(profileId, id) }
    }

    fun createBookmarkFolder(name: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.addBookmarkFolder(profileId, name)
            showToast("Folder created")
        }
    }

    fun deleteBookmarkFolder(folderId: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteBookmarkFolder(profileId, folderId) }
    }

    fun deleteHistoryItem(id: Long) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteHistoryItem(profileId, id) }
    }

    fun clearHistory() {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.clearHistory(profileId)
            showToast("History cleared")
        }
    }

    fun saveCurrentPageToReadingList() {
        val profileId = _uiState.value.activeProfile?.id ?: return
        val tab = _uiState.value.activeTab ?: return
        if (tab.isNewTab) return
        viewModelScope.launch {
            repository.saveToReadingList(profileId, tab.displayTitle, tab.url)
            showToast("Added to Reading List")
        }
    }

    fun toggleReadingItemRead(item: ReadingListEntity) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.toggleReadingItemRead(profileId, item.id, !item.isRead)
        }
    }

    fun deleteReadingItem(id: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteReadingItem(profileId, id) }
    }

    fun recordDownload(fileName: String, url: String, mimeType: String, sizeBytes: Long, systemDownloadId: Long, status: DownloadStatus) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.addDownload(
                DownloadEntity(
                    id = UUID.randomUUID().toString(),
                    profileId = profileId,
                    fileName = fileName,
                    url = url,
                    mimeType = mimeType,
                    sizeBytes = sizeBytes,
                    status = status.name,
                    systemDownloadId = systemDownloadId
                )
            )
            showToast("Downloading $fileName")
        }
    }

    fun deleteDownload(id: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteDownload(profileId, id) }
    }

    fun clearDownloads() {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.clearDownloads(profileId) }
    }

    fun addShortcut(title: String, url: String, colorHex: Long) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.addShortcut(profileId, title, url, colorHex)
            showToast("Shortcut added")
        }
    }

    fun deleteShortcut(shortcutId: String) {
        val profileId = _uiState.value.activeProfile?.id ?: return
        viewModelScope.launch { repository.deleteShortcut(profileId, shortcutId) }
    }

    // --- Per-Profile Settings ---

    fun setSearchEngine(engine: SearchEngine) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch { repository.updateProfile(profile.copy(searchEngine = engine.name)) }
    }

    fun setThemeMode(mode: ThemeMode) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch { repository.updateProfile(profile.copy(themeMode = mode.name)) }
    }

    fun setHomepageUrl(url: String) {
        val profile = _uiState.value.activeProfile ?: return
        val normalized = if (url.isBlank() || url == UrlUtils.NEW_TAB_URL) {
            UrlUtils.NEW_TAB_URL
        } else {
            UrlUtils.resolveInput(url, _uiState.value.searchEngine)
        }
        viewModelScope.launch {
            repository.updateProfile(profile.copy(homepageUrl = normalized))
            showToast("Homepage updated")
        }
    }

    fun setTextZoom(percent: Int) {
        val profile = _uiState.value.activeProfile ?: return
        val clamped = percent.coerceIn(75, 150)
        viewModelScope.launch { repository.updateProfile(profile.copy(textZoomPercent = clamped)) }
    }

    fun setDesktopSiteDefault(enabled: Boolean) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch { repository.updateProfile(profile.copy(desktopSiteDefault = enabled)) }
    }

    fun setStartupMode(mode: StartupMode) {
        isolator.startupMode = mode
        _uiState.update { it.copy(startupMode = mode) }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearTabs: Boolean
    ) {
        val profile = _uiState.value.activeProfile ?: return
        viewModelScope.launch {
            if (clearHistory) repository.clearHistory(profile.id)
            if (clearCookies) {
                isolator.clearProfileCookieSnapshot(profile.id)
                isolator.clearLiveCookiesAndStorage()
            }
            if (clearCache) {
                runCatching {
                    val tempWebView = WebView(getApplication())
                    tempWebView.clearCache(true)
                    tempWebView.destroy()
                }
            }
            if (clearTabs) {
                closeAllTabs(isPrivate = false)
                closeAllTabs(isPrivate = true)
            }
            showToast("Selected data cleared")
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
