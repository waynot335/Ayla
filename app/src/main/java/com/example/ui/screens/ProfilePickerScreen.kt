package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ProfileEntity
import com.example.data.StartupMode
import com.example.ui.components.AuraLogoMark
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.ProfileEditorSheet

@Composable
fun ProfilePickerScreen(
    profiles: List<ProfileEntity>,
    activeProfileId: String?,
    startupMode: StartupMode,
    pendingUnlockProfile: ProfileEntity?,
    pinError: String?,
    onSelectProfile: (ProfileEntity) -> Unit,
    onCreateProfile: (name: String, colorHex: Long, avatarText: String, pin: String?) -> Unit,
    onUpdateProfile: (profile: ProfileEntity, name: String, colorHex: Long, avatarText: String) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit,
    onSetDefaultProfile: (String) -> Unit,
    onSetStartupMode: (StartupMode) -> Unit,
    onSubmitPin: (String) -> Unit,
    onDismissPin: () -> Unit,
    onBackToBrowser: (() -> Unit)? = null
) {
    if (onBackToBrowser != null) {
        BackHandler(onBack = onBackToBrowser)
    }

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ProfileEntity?>(null) }

    val regularProfiles = remember(profiles) { profiles.filter { !it.isGuest } }
    val guestProfile = remember(profiles) { profiles.firstOrNull { it.isGuest } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuraLogoMark(size = 56.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Who's browsing?",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Each profile keeps its own isolated tabs, cookies, bookmarks, and history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                items(regularProfiles, key = { it.id }) { profile ->
                    ProfileCard(
                        profile = profile,
                        isActive = profile.id == activeProfileId,
                        onClick = { onSelectProfile(profile) },
                        onEdit = { editingProfile = profile },
                        onSetDefault = { onSetDefaultProfile(profile.id) },
                        onDelete = if (regularProfiles.size > 1) ({ onDeleteProfile(profile) }) else null
                    )
                }

                // Add New Profile Card
                item {
                    Surface(
                        onClick = { showCreateSheet = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_profile_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New profile",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("Add profile", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Create a separate space with its own color & PIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Ephemeral Guest Profile Card
                if (guestProfile != null) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "TEMPORARY SESSION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            onClick = { onSelectProfile(guestProfile) },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_profile_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonOutline,
                                        contentDescription = "Guest profile",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Guest", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Browses privately and wipes all data on exit",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Startup Preference Toggle Footer
                item {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "On app launch",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StartupMode.entries.forEach { mode ->
                                    val selected = mode == startupMode
                                    Surface(
                                        onClick = { onSetStartupMode(mode) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = when (mode) {
                                                    StartupMode.ASK_EVERY_TIME -> "Ask"
                                                    StartupMode.DEFAULT_PROFILE -> "Default"
                                                    StartupMode.LAST_USED -> "Last used"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (onBackToBrowser != null) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = onBackToBrowser) {
                                Text("Return to browser")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        ProfileEditorSheet(
            existingProfile = null,
            onDismiss = { showCreateSheet = false },
            onSave = { name, colorHex, avatar, pin ->
                showCreateSheet = false
                onCreateProfile(name, colorHex, avatar, pin)
            }
        )
    }

    editingProfile?.let { target ->
        ProfileEditorSheet(
            existingProfile = target,
            onDismiss = { editingProfile = null },
            onSave = { name, colorHex, avatar, _ ->
                editingProfile = null
                onUpdateProfile(target, name, colorHex, avatar)
            },
            onDelete = if (regularProfiles.size > 1) {
                {
                    editingProfile = null
                    onDeleteProfile(target)
                }
            } else null
        )
    }

    if (pendingUnlockProfile != null) {
        PinKeypadDialog(
            title = "Unlock ${pendingUnlockProfile.name}",
            subtitle = "Enter the 4-digit PIN for this profile",
            errorText = pinError,
            onDismiss = onDismissPin,
            onPinComplete = onSubmitPin
        )
    }
}

@Composable
private fun ProfileCard(
    profile: ProfileEntity,
    isActive: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: (() -> Unit)?
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val profileColor = Color(profile.colorHex)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) profileColor else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = if (isActive) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_card_${profile.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                avatarText = profile.avatarText,
                colorHex = profile.colorHex,
                size = 52.dp,
                isLocked = profile.hasPin
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (profile.isDefault) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Default profile",
                            tint = profileColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (profile.hasPin) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "PIN locked",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        if (isActive) append("Active now · ")
                        append(profile.searchEngine.lowercase().replaceFirstChar { it.uppercase() })
                        if (profile.isDefault) append(" · Default")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Profile options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename / Edit") },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    if (!profile.isDefault) {
                        DropdownMenuItem(
                            text = { Text("Set as default") },
                            onClick = {
                                menuExpanded = false
                                onSetDefault()
                            }
                        )
                    }
                    if (onDelete != null) {
                        DropdownMenuItem(
                            text = { Text("Delete profile", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
