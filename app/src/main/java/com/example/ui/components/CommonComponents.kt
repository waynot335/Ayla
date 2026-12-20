package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.BookmarkFolderEntity
import com.example.data.ProfileAvatarEmojis
import com.example.data.ProfileColorPalette
import com.example.data.ProfileEntity
import com.example.data.TabUiModel
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SecureGreen
import com.example.ui.theme.WarningAmber

@Composable
fun AuraLogoMark(
    size: Dp = 44.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = this.size.minDimension * 0.17f
        val radius = (this.size.minDimension - stroke) / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    accentColor,
                    Color(0xFF38BDF8),
                    Color(0xFF818CF8),
                    accentColor
                ),
                center = center
            ),
            radius = radius,
            center = center,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ProfileAvatar(
    avatarText: String,
    colorHex: Long,
    size: Dp = 36.dp,
    ringColor: Color = Color(colorHex),
    isGuest: Boolean = false,
    showRing: Boolean = true,
    isLocked: Boolean = false
) {
    val bgColor = Color(colorHex)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (showRing) {
                        Modifier.border(
                            width = 2.dp,
                            color = if (isGuest) MaterialTheme.colorScheme.outline else ringColor,
                            shape = CircleShape
                        )
                    } else Modifier
                )
                .padding(if (showRing) 3.dp else 0.dp)
                .clip(CircleShape)
                .background(if (isGuest) MaterialTheme.colorScheme.surfaceVariant else bgColor),
            contentAlignment = Alignment.Center
        ) {
            if (isGuest) {
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = "Guest profile",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                Text(
                    text = avatarText.take(2),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.38f).sp
                )
            }
        }
        if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.38f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "PIN protected",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(size * 0.23f)
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun PinKeypadDialog(
    title: String,
    subtitle: String,
    errorText: String? = null,
    onDismiss: () -> Unit,
    onPinComplete: (String) -> Unit
) {
    var entered by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { index ->
                        val filled = index < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    1.dp,
                                    if (errorText != null) DangerRed
                                    else if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                        )
                    }
                }

                AnimatedVisibility(visible = !errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }

                Spacer(Modifier.height(20.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            Surface(
                                onClick = {
                                    when (key) {
                                        "C" -> entered = ""
                                        "⌫" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> {
                                            if (entered.length < 4) {
                                                entered += key
                                                if (entered.length == 4) {
                                                    val completed = entered
                                                    entered = ""
                                                    onPinComplete(completed)
                                                }
                                            }
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = if (key == "C" || key == "⌫") Color.Transparent
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(60.dp)
                                    .testTag("pin_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "⌫") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                            contentDescription = "Backspace",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (key == "C") MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorSheet(
    existingProfile: ProfileEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: Long, avatarText: String, pin: String?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val dismissAndRun: (() -> Unit) -> Unit = { action ->
        keyboardController?.hide()
        coroutineScope.launch {
            runCatching { sheetState.hide() }
        }.invokeOnCompletion {
            if (!sheetState.isVisible) action()
        }
    }
    var name by remember { mutableStateOf(existingProfile?.name ?: "") }
    var selectedColor by remember { mutableStateOf(existingProfile?.colorHex ?: ProfileColorPalette[0].hex) }
    var avatarText by remember { mutableStateOf(existingProfile?.avatarText ?: "P") }
    var pinInput by remember { mutableStateOf("") }
    var useEmoji by remember { mutableStateOf(existingProfile?.avatarText?.any { it.code > 127 } == true) }

    ModalBottomSheet(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existingProfile == null) "New Profile" else "Edit Profile",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = { dismissAndRun(onDismiss) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ProfileAvatar(
                    avatarText = if (useEmoji) avatarText else name.trim().firstOrNull()?.uppercase() ?: avatarText.take(1).uppercase(),
                    colorHex = selectedColor,
                    size = 76.dp
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (!useEmoji && it.isNotBlank()) {
                        avatarText = it.trim().first().uppercase()
                    }
                },
                label = { Text("Profile name") },
                placeholder = { Text("Work, Study, Travel...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )

            Text("Accent color", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileColorPalette.forEach { option ->
                    val selected = option.hex == selectedColor
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(option.hex))
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = option.hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = option.name,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !useEmoji,
                    onClick = {
                        useEmoji = false
                        avatarText = name.trim().firstOrNull()?.uppercase() ?: "P"
                    },
                    label = { Text("Initial") }
                )
                FilterChip(
                    selected = useEmoji,
                    onClick = {
                        useEmoji = true
                        if (!ProfileAvatarEmojis.contains(avatarText)) {
                            avatarText = ProfileAvatarEmojis.first()
                        }
                    },
                    label = { Text("Emoji") }
                )
            }

            if (useEmoji) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileAvatarEmojis.forEach { emoji ->
                        val selected = emoji == avatarText
                        Surface(
                            onClick = { avatarText = emoji },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, Color(selectedColor)) else null,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            if (existingProfile == null) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text("Optional 4-digit PIN lock") },
                    placeholder = { Text("Leave blank for no lock") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    val finalName = name.trim().ifBlank { "Profile" }
                    val finalAvatar = if (useEmoji) avatarText else finalName.first().uppercase()
                    val finalPin = pinInput.takeIf { it.length == 4 }
                    dismissAndRun { onSave(finalName, selectedColor, finalAvatar, finalPin) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_profile_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(selectedColor))
            ) {
                Text(if (existingProfile == null) "Create Profile" else "Save Changes", color = Color.White)
            }

            if (onDelete != null && existingProfile != null && !existingProfile.isGuest) {
                OutlinedButton(
                    onClick = { dismissAndRun(onDelete) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Profile")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddBookmarkDialog(
    initialTitle: String,
    url: String,
    folders: List<BookmarkFolderEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, folderId: String?) -> Unit,
    onRemove: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(initialTitle) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
        title = { Text(if (onRemove != null) "Edit Bookmark" else "Add Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (folders.isNotEmpty()) {
                    Text("Folder", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedFolderId == null,
                            onClick = { selectedFolderId = null },
                            label = { Text("All / None") }
                        )
                        folders.forEach { folder ->
                            FilterChip(
                                selected = selectedFolderId == folder.id,
                                onClick = { selectedFolderId = folder.id },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (onRemove != null) {
                    TextButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.textButtonColors(contentColor = DangerRed)
                    ) { Text("Remove") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title.trim().ifBlank { initialTitle }, selectedFolderId) }) {
                Text("Save")
            }
        }
    )
}

@Composable
fun ConnectionInfoDialog(
    tab: TabUiModel,
    profileName: String,
    isGuest: Boolean,
    onDismiss: () -> Unit,
    onOpenInSystemBrowser: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = when {
                    tab.isPrivate -> Icons.Outlined.Shield
                    tab.isNewTab -> Icons.Outlined.Info
                    tab.isSecure -> Icons.Filled.Lock
                    else -> Icons.Outlined.WarningAmber
                },
                contentDescription = null,
                tint = when {
                    tab.isPrivate -> MaterialTheme.colorScheme.primary
                    tab.isSecure -> SecureGreen
                    tab.isNewTab -> MaterialTheme.colorScheme.primary
                    else -> WarningAmber
                }
            )
        },
        title = {
            Text(
                when {
                    tab.isPrivate -> "Private Tab"
                    tab.isNewTab -> "Aura New Tab"
                    tab.isSecure -> "Connection is secure"
                    else -> "Connection is not secure"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (tab.isNewTab) "Built-in local start page." else tab.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Profile: $profileName" + if (isGuest) " (Temporary)" else "",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (tab.isPrivate) {
                                "History and cookies from this tab are never saved."
                            } else if (isGuest) {
                                "All Guest tabs, cookies, and history wipe on exit."
                            } else {
                                "Cookies, bookmarks, and history are isolated to this profile."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (!tab.isNewTab) {
                TextButton(onClick = onOpenInSystemBrowser) {
                    Text("Open externally")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun ClearDataDialog(
    profileName: String,
    onDismiss: () -> Unit,
    onConfirm: (history: Boolean, cookies: Boolean, cache: Boolean, tabs: Boolean) -> Unit
) {
    var clearHistory by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var clearTabs by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear data for $profileName") },
        text = {
            Column {
                Text(
                    "Only this profile's isolated browsing data will be removed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                ClearCheckRow("Browsing history", clearHistory) { clearHistory = it }
                ClearCheckRow("Cookies & site data", clearCookies) { clearCookies = it }
                ClearCheckRow("Cached pages & files", clearCache) { clearCache = it }
                ClearCheckRow("Close all open tabs", clearTabs) { clearTabs = it }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(clearHistory, clearCookies, clearCache, clearTabs) },
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text("Clear data", color = Color.White)
            }
        }
    )
}

@Composable
private fun ClearCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
