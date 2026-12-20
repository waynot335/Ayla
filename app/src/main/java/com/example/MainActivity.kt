package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BrowserScreen
import com.example.data.ThemeMode
import com.example.ui.browser.BrowserShellScreen
import com.example.ui.browser.BrowserViewModel
import com.example.ui.browser.TabSwitcherScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfilePickerScreen
import com.example.ui.screens.ReadingListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AuraTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleViewIntent(intent)

        setContent {
            AuraApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    override fun onPause() {
        super.onPause()
        viewModel.persistActiveSession()
    }

    override fun onStop() {
        super.onStop()
        viewModel.persistActiveSession()
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString?.let { url ->
                viewModel.handleIncomingExternalUrl(url)
            }
        }
    }
}

@Composable
private fun AuraApp(viewModel: BrowserViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val accent = state.activeProfile?.let { Color(it.colorHex) } ?: Color(0xFF1A73E8)
    val isPrivate = state.currentScreen == BrowserScreen.Browser && state.activeTab?.isPrivate == true ||
        state.currentScreen == BrowserScreen.TabSwitcher && state.showPrivateInSwitcher

    AuraTheme(
        accentColor = accent,
        darkTheme = isDark,
        isPrivate = isPrivate
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            if (!state.isReady) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Surface
            }

            val activeProfile = state.activeProfile
            when (state.currentScreen) {
                BrowserScreen.ProfilePicker -> {
                    ProfilePickerScreen(
                        profiles = state.profiles,
                        activeProfileId = activeProfile?.id,
                        startupMode = state.startupMode,
                        pendingUnlockProfile = state.pendingUnlockProfile,
                        pinError = state.pinError,
                        onSelectProfile = viewModel::requestSelectProfile,
                        onCreateProfile = { name, colorHex, avatar, pin ->
                            viewModel.createProfile(name, colorHex, avatar, pin, switchNow = true)
                        },
                        onUpdateProfile = viewModel::updateProfileIdentity,
                        onDeleteProfile = viewModel::deleteProfile,
                        onSetDefaultProfile = viewModel::setDefaultProfile,
                        onSetStartupMode = viewModel::setStartupMode,
                        onSubmitPin = viewModel::submitPinUnlock,
                        onDismissPin = viewModel::dismissPinUnlock,
                        onBackToBrowser = if (activeProfile != null) {
                            { viewModel.navigateTo(BrowserScreen.Browser) }
                        } else null
                    )
                }

                BrowserScreen.Browser -> {
                    BrowserShellScreen(
                        state = state,
                        commands = viewModel.commands,
                        onSubmitAddress = viewModel::submitAddress,
                        onGoBack = viewModel::goBack,
                        onGoForward = viewModel::goForward,
                        onGoHome = viewModel::goHome,
                        onReloadOrStop = viewModel::reloadOrStop,
                        onSwipeTab = viewModel::swipeToAdjacentTab,
                        onOpenTabSwitcher = { viewModel.navigateTo(BrowserScreen.TabSwitcher) },
                        onOpenProfilePicker = viewModel::openProfilePicker,
                        onExitGuest = viewModel::exitGuestSessionIfActive,
                        onNavigate = viewModel::navigateTo,
                        onNewTab = { isPriv -> viewModel.createNewTab(isPrivate = isPriv) },
                        onToggleDesktopSite = viewModel::toggleDesktopSiteForActiveTab,
                        onToggleFindInPage = viewModel::toggleFindInPage,
                        onFindQueryChange = viewModel::updateFindQuery,
                        onFindNext = viewModel::findNext,
                        onAddBookmark = viewModel::addBookmark,
                        onRemoveBookmarkByUrl = viewModel::removeBookmarkByUrl,
                        onSaveToReadingList = viewModel::saveCurrentPageToReadingList,
                        onAddShortcut = viewModel::addShortcut,
                        onDeleteShortcut = viewModel::deleteShortcut,
                        onWebPageStarted = viewModel::onWebPageStarted,
                        onWebProgressChanged = viewModel::onWebProgressChanged,
                        onWebPageFinished = viewModel::onWebPageFinished,
                        onWebTitleReceived = viewModel::onWebTitleReceived,
                        onWebError = viewModel::onWebError,
                        onFindResult = viewModel::onFindMatchesUpdated,
                        onDownloadStarted = viewModel::recordDownload
                    )
                }

                BrowserScreen.TabSwitcher -> {
                    if (activeProfile != null) {
                        TabSwitcherScreen(
                            profile = activeProfile,
                            normalTabs = state.normalTabs,
                            privateTabs = state.privateTabs,
                            activeTabId = state.activeTabId,
                            showPrivate = state.showPrivateInSwitcher,
                            onToggleMode = viewModel::setSwitcherMode,
                            onSelectTab = viewModel::selectTab,
                            onNewTab = { isPriv -> viewModel.createNewTab(isPrivate = isPriv) },
                            onCloseTab = viewModel::closeTab,
                            onCloseAll = viewModel::closeAllTabs,
                            onMoveTab = viewModel::moveTab,
                            onBack = { viewModel.navigateTo(BrowserScreen.Browser) }
                        )
                    }
                }

                BrowserScreen.Bookmarks -> {
                    if (activeProfile != null) {
                        BookmarksScreen(
                            profileName = activeProfile.name,
                            bookmarks = state.bookmarks,
                            folders = state.bookmarkFolders,
                            onOpenUrl = viewModel::openUrlInActiveTab,
                            onCreateFolder = viewModel::createBookmarkFolder,
                            onDeleteFolder = viewModel::deleteBookmarkFolder,
                            onDeleteBookmark = viewModel::deleteBookmark,
                            onBack = { viewModel.navigateTo(BrowserScreen.Browser) }
                        )
                    }
                }

                BrowserScreen.History -> {
                    if (activeProfile != null) {
                        HistoryScreen(
                            profileName = activeProfile.name,
                            history = state.history,
                            onOpenUrl = viewModel::openUrlInActiveTab,
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearHistory,
                            onBack = { viewModel.navigateTo(BrowserScreen.Browser) }
                        )
                    }
                }

                BrowserScreen.ReadingList -> {
                    if (activeProfile != null) {
                        ReadingListScreen(
                            profileName = activeProfile.name,
                            itemsList = state.readingList,
                            onOpenUrl = viewModel::openUrlInActiveTab,
                            onToggleRead = viewModel::toggleReadingItemRead,
                            onDeleteItem = viewModel::deleteReadingItem,
                            onBack = { viewModel.navigateTo(BrowserScreen.Browser) }
                        )
                    }
                }

                BrowserScreen.Downloads -> {
                    if (activeProfile != null) {
                        DownloadsScreen(
                            profileName = activeProfile.name,
                            downloads = state.downloads,
                            onDeleteDownload = viewModel::deleteDownload,
                            onClearAll = viewModel::clearDownloads,
                            onBack = { viewModel.navigateTo(BrowserScreen.Browser) }
                        )
                    }
                }

                BrowserScreen.Settings -> {
                    if (activeProfile != null) {
                        SettingsScreen(
                            profile = activeProfile,
                            startupMode = state.startupMode,
                            onSetSearchEngine = viewModel::setSearchEngine,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetHomepage = viewModel::setHomepageUrl,
                            onSetTextZoom = viewModel::setTextZoom,
                            onSetDesktopDefault = viewModel::setDesktopSiteDefault,
                            onSetStartupMode = viewModel::setStartupMode,
                            onUpdateProfileIdentity = { name, colorHex, avatar ->
                                viewModel.updateProfileIdentity(activeProfile, name, colorHex, avatar)
                            },
                            onSetPin = { pin -> viewModel.setProfilePin(activeProfile, pin) },
                            onClearBrowsingData = viewModel::clearBrowsingData,
                            onBack = { viewModel.navigateTo(BrowserScreen.Browser) }
                        )
                    }
                }
            }
        }
    }
}
