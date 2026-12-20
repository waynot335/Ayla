package com.example.ui.browser

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.BrowserScreen
import com.example.data.DownloadStatus
import com.example.data.TabUiModel
import com.example.ui.components.AddBookmarkDialog
import com.example.ui.components.ConnectionInfoDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.theme.SecureGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserShellScreen(
    state: BrowserUiState,
    commands: SharedFlow<WebViewCommand>,
    onSubmitAddress: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onGoHome: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onOpenProfilePicker: () -> Unit,
    onExitGuest: () -> Unit,
    onNavigate: (BrowserScreen) -> Unit,
    onNewTab: (isPrivate: Boolean) -> Unit,
    onToggleDesktopSite: () -> Unit,
    onToggleFindInPage: (Boolean) -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onAddBookmark: (title: String, url: String, folderId: String?) -> Unit,
    onRemoveBookmarkByUrl: (String) -> Unit,
    onSaveToReadingList: () -> Unit,
    onAddShortcut: (title: String, url: String, colorHex: Long) -> Unit,
    onDeleteShortcut: (shortcutId: String) -> Unit,
    onWebPageStarted: (String, String) -> Unit,
    onWebProgressChanged: (String, Int) -> Unit,
    onWebPageFinished: (String, String, String, Boolean, Boolean) -> Unit,
    onWebTitleReceived: (String, String) -> Unit,
    onWebError: (String, String) -> Unit,
    onFindResult: (Int, Int) -> Unit,
    onDownloadStarted: (String, String, String, Long, Long, DownloadStatus) -> Unit
) {
    val context = LocalContext.current
    val profile = state.activeProfile ?: return
    val activeTab = state.activeTab ?: return
    val isPrivate = activeTab.isPrivate
    val profileColor = Color(profile.colorHex)
    val toolbarTint = if (isPrivate) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        lerp(MaterialTheme.colorScheme.surface, profileColor, 0.08f)
    }

    var isEditingAddress by remember { mutableStateOf(false) }
    var addressInput by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showConnectionDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    val addressFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    val openInSystemBrowser: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            context.startActivity(intent)
        }
    }

    val shareCurrentPage: () -> Unit = {
        if (!activeTab.isNewTab) {
            runCatching {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_SUBJECT, activeTab.displayTitle)
                    putExtra(Intent.EXTRA_TEXT, activeTab.url)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share page"))
            }
        }
    }

    val openPlayStore: () -> Unit = {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            "market://".toUri()
        ).setPackage("com.android.vending")
        val openedNative = runCatching {
            if (marketIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(marketIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!openedNative) {
            onSubmitAddress("https://play.google.com/store/apps")
        }
    }

    val installSiteToHomeScreen: () -> Unit = {
        if (!activeTab.isNewTab) {
            if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                val launchIntent = Intent(Intent.ACTION_VIEW, activeTab.url.toUri()).apply {
                    setPackage(context.packageName)
                }
                val shortcut = ShortcutInfoCompat.Builder(context, "web_${activeTab.url.hashCode()}")
                    .setShortLabel(activeTab.displayTitle.take(24))
                    .setLongLabel(activeTab.displayTitle)
                    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                    .setIntent(launchIntent)
                    .build()
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            } else {
                Toast.makeText(context, "Home screen shortcuts not supported on this launcher", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            isEditingAddress -> isEditingAddress = false
            state.isFindInPageOpen -> onToggleFindInPage(false)
            activeTab.canGoBack && !activeTab.isNewTab -> onGoBack()
            else -> onOpenProfilePicker()
        }
    }

    LaunchedEffect(isEditingAddress) {
        if (isEditingAddress) {
            addressInput = if (activeTab.isNewTab) "" else activeTab.url
            runCatching { addressFocusRequester.requestFocus() }
        } else {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomBrowserToolbar(
                profileAvatar = profile.avatarText,
                profileColorHex = profile.colorHex,
                isGuest = profile.isGuest,
                tab = activeTab,
                tabCount = if (isPrivate) state.privateTabs.size else state.normalTabs.size,
                toolbarColor = toolbarTint,
                isEditing = isEditingAddress,
                addressInput = addressInput,
                focusRequester = addressFocusRequester,
                onAddressInputChange = { addressInput = it },
                onStartEditing = { isEditingAddress = true },
                onCancelEditing = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    isEditingAddress = false
                },
                onSubmitAddress = {
                    val trimmed = addressInput.trim()
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    isEditingAddress = false
                    if (trimmed.isNotEmpty()) onSubmitAddress(trimmed)
                },
                onSecurityIconClick = { showConnectionDialog = true },
                onReloadOrStop = onReloadOrStop,
                onBack = onGoBack,
                onForward = onGoForward,
                onHome = onGoHome,
                onOpenTabs = onOpenTabSwitcher,
                onOpenProfiles = onOpenProfilePicker,
                onOpenMenu = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    isEditingAddress = false
                    showOverflowMenu = true
                },
                onSwipeTab = onSwipeTab
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
        ) {
            // Guest temporary banner
            AnimatedVisibility(visible = profile.isGuest && !state.isFindInPageOpen) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Guest mode · All data wipes on exit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onExitGuest) {
                            Text("Exit & wipe", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Find in page bar
            AnimatedVisibility(
                visible = state.isFindInPageOpen,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                FindInPageBar(
                    query = state.findQuery,
                    activeMatch = state.findActiveMatch,
                    totalMatches = state.findTotalMatches,
                    onQueryChange = onFindQueryChange,
                    onPrev = { onFindNext(false) },
                    onNext = { onFindNext(true) },
                    onClose = { onToggleFindInPage(false) }
                )
            }

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    activeTab.isNewTab -> {
                        NewTabPage(
                            profile = profile,
                            isPrivate = isPrivate,
                            searchEngine = state.searchEngine,
                            shortcuts = state.shortcuts,
                            bookmarks = state.bookmarks,
                            readingList = state.readingList,
                            onSearchSubmit = onSubmitAddress,
                            onOpenUrl = onSubmitAddress,
                            onOpenProfilePicker = onOpenProfilePicker,
                            onAddShortcut = onAddShortcut,
                            onDeleteShortcut = onDeleteShortcut,
                            onOpenBookmarks = { onNavigate(BrowserScreen.Bookmarks) },
                            onOpenReadingList = { onNavigate(BrowserScreen.ReadingList) }
                        )
                    }

                    activeTab.errorMessage != null -> {
                        PageErrorFallback(
                            url = activeTab.url,
                            errorMessage = activeTab.errorMessage,
                            onRetry = onReloadOrStop,
                            onOpenInSystemBrowser = { openInSystemBrowser(activeTab.url) }
                        )
                    }

                    else -> {
                        PullToRefreshBox(
                            isRefreshing = activeTab.isLoading && activeTab.progress < 70,
                            onRefresh = onReloadOrStop,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            key(activeTab.id) {
                                WebViewHost(
                                    tab = activeTab,
                                    textZoomPercent = profile.textZoomPercent,
                                    commands = commands,
                                    onPageStarted = onWebPageStarted,
                                    onProgressChanged = onWebProgressChanged,
                                    onPageFinished = onWebPageFinished,
                                    onTitleReceived = onWebTitleReceived,
                                    onError = onWebError,
                                    onFindResult = onFindResult,
                                    onDownloadStarted = onDownloadStarted,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Three-dot Overflow Menu Bottom Sheet
    if (showOverflowMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dismissMenuAndRun: (() -> Unit) -> Unit = { action ->
            keyboardController?.hide()
            coroutineScope.launch {
                runCatching { sheetState.hide() }
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    showOverflowMenu = false
                    action()
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                keyboardController?.hide()
                showOverflowMenu = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Active Profile Switcher Header Card
                Surface(
                    onClick = { dismissMenuAndRun { onOpenProfilePicker() } },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isPrivate) MaterialTheme.colorScheme.primaryContainer
                    else profileColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            avatarText = profile.avatarText,
                            colorHex = profile.colorHex,
                            size = 44.dp,
                            isGuest = profile.isGuest
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (profile.isGuest) "Temporary Guest session · tap to switch"
                                else "Isolated profile · tap to switch",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Switch",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Quick actions strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickMenuButton(
                        icon = Icons.Filled.Add,
                        label = "New Tab",
                        onClick = { dismissMenuAndRun { onNewTab(false) } },
                        modifier = Modifier.weight(1f)
                    )
                    QuickMenuButton(
                        icon = Icons.Outlined.Shield,
                        label = "Private",
                        onClick = { dismissMenuAndRun { onNewTab(true) } },
                        modifier = Modifier.weight(1f)
                    )
                    QuickMenuButton(
                        icon = if (state.isCurrentTabBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = if (state.isCurrentTabBookmarked) "Saved" else "Bookmark",
                        enabled = !activeTab.isNewTab,
                        onClick = { dismissMenuAndRun { showBookmarkDialog = true } },
                        modifier = Modifier.weight(1f)
                    )
                    QuickMenuButton(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        enabled = !activeTab.isNewTab,
                        onClick = { dismissMenuAndRun { shareCurrentPage() } },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                MenuListRow(Icons.Outlined.Bookmarks, "Bookmarks", "${state.bookmarks.size}") {
                    dismissMenuAndRun { onNavigate(BrowserScreen.Bookmarks) }
                }
                MenuListRow(Icons.Outlined.History, "History", "${state.history.size}") {
                    dismissMenuAndRun { onNavigate(BrowserScreen.History) }
                }
                MenuListRow(Icons.Outlined.AutoStories, "Reading List", "${state.readingList.count { !it.isRead }} unread") {
                    dismissMenuAndRun { onNavigate(BrowserScreen.ReadingList) }
                }
                MenuListRow(Icons.Outlined.Download, "Downloads", "${state.downloads.size}") {
                    dismissMenuAndRun { onNavigate(BrowserScreen.Downloads) }
                }
                MenuListRow(Icons.Outlined.Shop, "Play Store", "Install apps") {
                    dismissMenuAndRun { openPlayStore() }
                }

                if (!activeTab.isNewTab) {
                    MenuListRow(Icons.Outlined.AddToHomeScreen, "Install to Home screen", null) {
                        dismissMenuAndRun { installSiteToHomeScreen() }
                    }
                    MenuListRow(Icons.Outlined.AutoStories, "Save to Reading List", null) {
                        dismissMenuAndRun { onSaveToReadingList() }
                    }
                    MenuListRow(Icons.Outlined.FindInPage, "Find in Page", null) {
                        dismissMenuAndRun { onToggleFindInPage(true) }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleDesktopSite() }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.DesktopWindows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(14.dp))
                    Text("Desktop site", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(
                        checked = activeTab.desktopSite,
                        onCheckedChange = { onToggleDesktopSite() }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                MenuListRow(Icons.Outlined.Settings, "Settings", profile.name) {
                    dismissMenuAndRun { onNavigate(BrowserScreen.Settings) }
                }
            }
        }
    }

    if (showConnectionDialog) {
        ConnectionInfoDialog(
            tab = activeTab,
            profileName = profile.name,
            isGuest = profile.isGuest,
            onDismiss = { showConnectionDialog = false },
            onOpenInSystemBrowser = {
                showConnectionDialog = false
                openInSystemBrowser(activeTab.url)
            }
        )
    }

    if (showBookmarkDialog && !activeTab.isNewTab) {
        AddBookmarkDialog(
            initialTitle = activeTab.displayTitle,
            url = activeTab.url,
            folders = state.bookmarkFolders,
            onDismiss = { showBookmarkDialog = false },
            onSave = { title, folderId ->
                onAddBookmark(title, activeTab.url, folderId)
                showBookmarkDialog = false
            },
            onRemove = if (state.isCurrentTabBookmarked) {
                {
                    onRemoveBookmarkByUrl(activeTab.url)
                    showBookmarkDialog = false
                }
            } else null
        )
    }
}

@Composable
private fun BottomBrowserToolbar(
    profileAvatar: String,
    profileColorHex: Long,
    isGuest: Boolean,
    tab: TabUiModel,
    tabCount: Int,
    toolbarColor: Color,
    isEditing: Boolean,
    addressInput: String,
    focusRequester: FocusRequester,
    onAddressInputChange: (String) -> Unit,
    onStartEditing: () -> Unit,
    onCancelEditing: () -> Unit,
    onSubmitAddress: () -> Unit,
    onSecurityIconClick: () -> Unit,
    onReloadOrStop: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenMenu: () -> Unit,
    onSwipeTab: (Int) -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (tab.isLoading) (tab.progress / 100f).coerceIn(0.08f, 1f) else 0f,
        label = "page_progress"
    )
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    Surface(
        color = toolbarColor,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            // Slim loading progress bar along top edge of toolbar
            if (tab.isLoading) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = if (tab.isPrivate) MaterialTheme.colorScheme.primary else Color(profileColorHex),
                    trackColor = Color.Transparent
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
            }

            // Address / Search Omnibox pill (supports horizontal swipe to switch tabs!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isEditing) 1.5.dp else 1.dp,
                        color = if (isEditing) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pointerInput(isEditing) {
                            if (!isEditing) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragAccumulated = 0f },
                                    onDragEnd = {
                                        if (dragAccumulated > 90f) onSwipeTab(-1)
                                        else if (dragAccumulated < -90f) onSwipeTab(1)
                                        dragAccumulated = 0f
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccumulated += dragAmount
                                    }
                                )
                            }
                        }
                        .testTag("address_bar_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 2.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onSecurityIconClick) {
                            Icon(
                                imageVector = when {
                                    tab.isPrivate -> Icons.Outlined.Shield
                                    tab.isNewTab -> Icons.Outlined.Home
                                    tab.isSecure -> Icons.Filled.Lock
                                    else -> Icons.Outlined.WarningAmber
                                },
                                contentDescription = "Connection info",
                                tint = when {
                                    tab.isPrivate -> MaterialTheme.colorScheme.primary
                                    tab.isNewTab -> MaterialTheme.colorScheme.onSurfaceVariant
                                    tab.isSecure -> SecureGreen
                                    else -> WarningAmber
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (isEditing) {
                            BasicTextField(
                                value = addressInput,
                                onValueChange = onAddressInputChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { onSubmitAddress() }),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (addressInput.isEmpty()) {
                                            Text(
                                                "Search or enter URL",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .testTag("address_bar_input")
                            )
                            IconButton(
                                onClick = {
                                    if (addressInput.isNotEmpty()) onAddressInputChange("")
                                    else onCancelEditing()
                                }
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Clear or cancel",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { onStartEditing() },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (tab.isNewTab) "Search or enter address" else tab.displayHost,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (tab.isNewTab) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!tab.isNewTab) {
                                IconButton(onClick = onReloadOrStop) {
                                    Icon(
                                        imageVector = if (tab.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                                        contentDescription = if (tab.isLoading) "Stop" else "Reload",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom quick action row (thumb zone)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = tab.canGoBack && !tab.isNewTab,
                    modifier = Modifier.testTag("nav_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onForward,
                    enabled = tab.canGoForward && !tab.isNewTab,
                    modifier = Modifier.testTag("nav_forward_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Forward",
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("nav_home_button")
                ) {
                    Icon(
                        Icons.Outlined.Home,
                        contentDescription = "Home",
                        modifier = Modifier.size(23.dp)
                    )
                }

                // Tab switcher badge
                IconButton(
                    onClick = onOpenTabs,
                    modifier = Modifier.testTag("nav_tabs_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(
                                width = 1.8.dp,
                                color = if (tab.isPrivate) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tabCount > 99) "∞" else tabCount.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (tab.isPrivate) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Profile switcher avatar button with colored ring
                IconButton(
                    onClick = onOpenProfiles,
                    modifier = Modifier.testTag("nav_profile_button")
                ) {
                    ProfileAvatar(
                        avatarText = profileAvatar,
                        colorHex = profileColorHex,
                        size = 30.dp,
                        isGuest = isGuest
                    )
                }

                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("nav_menu_button")
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                "Find in page...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            if (query.isNotEmpty()) {
                Text(
                    text = "$activeMatch/$totalMatches",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            IconButton(onClick = onPrev) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close find bar")
            }
        }
    }
}

@Composable
private fun PageErrorFallback(
    url: String,
    errorMessage: String,
    onRetry: () -> Unit,
    onOpenInSystemBrowser: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Can't open this page",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = url,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth(0.75f).height(48.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Retry")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenInSystemBrowser,
            modifier = Modifier.fillMaxWidth(0.75f).height(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open in system browser")
        }
    }
}

@Composable
private fun QuickMenuButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.7f else 0.35f),
        modifier = modifier.height(74.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuListRow(
    icon: ImageVector,
    title: String,
    badge: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
