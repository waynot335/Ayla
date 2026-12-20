package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ProfileEntity
import com.example.data.SearchEngine
import com.example.data.StartupMode
import com.example.data.ThemeMode
import com.example.data.UrlUtils
import com.example.ui.components.ClearDataDialog
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.ProfileEditorSheet
import com.example.ui.theme.DangerRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: ProfileEntity,
    startupMode: StartupMode,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHomepage: (String) -> Unit,
    onSetTextZoom: (Int) -> Unit,
    onSetDesktopDefault: (Boolean) -> Unit,
    onSetStartupMode: (StartupMode) -> Unit,
    onUpdateProfileIdentity: (name: String, colorHex: Long, avatarText: String) -> Unit,
    onSetPin: (String?) -> Unit,
    onClearBrowsingData: (history: Boolean, cookies: Boolean, cache: Boolean, tabs: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showEditProfile by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showClearData by remember { mutableStateOf(false) }
    var showHomepageDialog by remember { mutableStateOf(false) }
    var textZoomSlider by remember(profile.textZoomPercent) {
        mutableFloatStateOf(profile.textZoomPercent.toFloat())
    }

    val currentEngine = SearchEngine.fromName(profile.searchEngine)
    val currentTheme = ThemeMode.fromName(profile.themeMode)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Profile Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(profile.colorHex).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(profile.colorHex).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            avatarText = profile.avatarText,
                            colorHex = profile.colorHex,
                            size = 52.dp,
                            isGuest = profile.isGuest,
                            isLocked = profile.hasPin
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = if (profile.isGuest) "Temporary Guest session"
                                else "Settings below apply only to this profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!profile.isGuest) {
                            IconButton(onClick = { showEditProfile = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                            }
                        }
                    }
                }
            }

            // Search Engine
            item {
                SettingsCard(title = "Search engine") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SearchEngine.entries.forEach { engine ->
                            val selected = engine == currentEngine
                            ChoicePill(
                                label = engine.displayName,
                                selected = selected,
                                onClick = { onSetSearchEngine(engine) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Theme Mode
            item {
                SettingsCard(title = "Appearance theme") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = mode == currentTheme
                            ChoicePill(
                                label = mode.displayName,
                                selected = selected,
                                onClick = { onSetThemeMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Browsing Preferences
            item {
                SettingsCard(title = "Browsing") {
                    // Homepage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable { showHomepageDialog = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Homepage", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (profile.homepageUrl == UrlUtils.NEW_TAB_URL) "New Tab page" else profile.homepageUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    // Text size slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Page text size", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${textZoomSlider.toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = textZoomSlider,
                        onValueChange = { textZoomSlider = it },
                        onValueChangeFinished = { onSetTextZoom(textZoomSlider.toInt()) },
                        valueRange = 75f..150f,
                        steps = 14
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    // Desktop site default
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { onSetDesktopDefault(!profile.desktopSiteDefault) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.DesktopWindows, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text("Request desktop site by default", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(
                            checked = profile.desktopSiteDefault,
                            onCheckedChange = onSetDesktopDefault
                        )
                    }
                }
            }

            // Security & Startup
            item {
                SettingsCard(title = "Privacy & Startup") {
                    if (!profile.isGuest) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clickable { showPinSetup = true },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Profile PIN lock", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (profile.hasPin) "4-digit PIN enabled" else "Off · tap to lock this profile",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (profile.hasPin) {
                                TextButton(onClick = { onSetPin(null) }) {
                                    Text("Remove", color = DangerRed)
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }

                    Text("Startup behavior", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StartupMode.entries.forEach { mode ->
                            ChoicePill(
                                label = when (mode) {
                                    StartupMode.ASK_EVERY_TIME -> "Ask"
                                    StartupMode.DEFAULT_PROFILE -> "Default"
                                    StartupMode.LAST_USED -> "Last used"
                                },
                                selected = mode == startupMode,
                                onClick = { onSetStartupMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable { showClearData = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DangerRed)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Clear browsing data",
                            style = MaterialTheme.typography.bodyLarge,
                            color = DangerRed
                        )
                    }
                }
            }

            // Profile isolation note
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Profile isolation: tabs, cookies, bookmarks, reading list, history, and downloads are stored strictly under this profile's namespace (${profile.id}). Switching profiles swaps your active cookie jar and clears WebStorage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        ProfileEditorSheet(
            existingProfile = profile,
            onDismiss = { showEditProfile = false },
            onSave = { name, colorHex, avatar, _ ->
                showEditProfile = false
                onUpdateProfileIdentity(name, colorHex, avatar)
            }
        )
    }

    if (showPinSetup) {
        PinKeypadDialog(
            title = if (profile.hasPin) "Change PIN" else "Set 4-digit PIN",
            subtitle = "Required whenever switching to ${profile.name}",
            onDismiss = { showPinSetup = false },
            onPinComplete = { pin ->
                showPinSetup = false
                onSetPin(pin)
            }
        )
    }

    if (showClearData) {
        ClearDataDialog(
            profileName = profile.name,
            onDismiss = { showClearData = false },
            onConfirm = { history, cookies, cache, tabs ->
                showClearData = false
                onClearBrowsingData(history, cookies, cache, tabs)
            }
        )
    }

    if (showHomepageDialog) {
        var homepageInput by remember {
            mutableStateOf(if (profile.homepageUrl == UrlUtils.NEW_TAB_URL) "" else profile.homepageUrl)
        }
        AlertDialog(
            onDismissRequest = { showHomepageDialog = false },
            title = { Text("Homepage URL") },
            text = {
                OutlinedTextField(
                    value = homepageInput,
                    onValueChange = { homepageInput = it },
                    label = { Text("URL or leave blank for New Tab") },
                    placeholder = { Text("https://duckduckgo.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { showHomepageDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    onSetHomepage(homepageInput)
                    showHomepageDialog = false
                }) { Text("Save") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
