package com.example.ui.browser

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProfileEntity
import com.example.data.TabUiModel
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProfileAvatar

@Composable
fun TabSwitcherScreen(
    profile: ProfileEntity,
    normalTabs: List<TabUiModel>,
    privateTabs: List<TabUiModel>,
    activeTabId: String?,
    showPrivate: Boolean,
    onToggleMode: (isPrivate: Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onNewTab: (isPrivate: Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAll: (isPrivate: Boolean) -> Unit,
    onMoveTab: (tabId: String, direction: Int, isPrivate: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var reorderMode by remember { mutableStateOf(false) }

    val displayedTabs = if (showPrivate) privateTabs else normalTabs
    val accentColor = if (showPrivate) MaterialTheme.colorScheme.primary else Color(profile.colorHex)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileAvatar(
                            avatarText = profile.avatarText,
                            colorHex = profile.colorHex,
                            size = 34.dp,
                            isGuest = profile.isGuest
                        )
                        Column {
                            Text("Tabs", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "${profile.name} · ${displayedTabs.size} open",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (displayedTabs.size > 1) {
                            IconButton(
                                onClick = { reorderMode = !reorderMode },
                                modifier = Modifier.testTag("reorder_tabs_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapHoriz,
                                    contentDescription = "Reorder tabs",
                                    tint = if (reorderMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (displayedTabs.isNotEmpty()) {
                            IconButton(
                                onClick = { onCloseAll(showPrivate) },
                                modifier = Modifier.testTag("close_all_tabs_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = "Close all tabs",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Segmented Normal / Private switcher
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        SwitcherSegment(
                            label = "Tabs (${normalTabs.size})",
                            icon = Icons.Filled.Public,
                            selected = !showPrivate,
                            selectedColor = MaterialTheme.colorScheme.surface,
                            onClick = {
                                reorderMode = false
                                onToggleMode(false)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SwitcherSegment(
                            label = "Private (${privateTabs.size})",
                            icon = Icons.Outlined.Shield,
                            selected = showPrivate,
                            selectedColor = MaterialTheme.colorScheme.surface,
                            onClick = {
                                reorderMode = false
                                onToggleMode(true)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) {
                        Text("Done")
                    }
                    Button(
                        onClick = { onNewTab(showPrivate) },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("switcher_new_tab_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (showPrivate) "New Private Tab" else "New Tab")
                    }
                }
            }
        }
    ) { padding ->
        if (displayedTabs.isEmpty()) {
            EmptyStateView(
                icon = if (showPrivate) Icons.Outlined.Shield else Icons.Filled.Public,
                title = if (showPrivate) "No private tabs" else "No tabs open",
                subtitle = if (showPrivate) {
                    "Private tabs never save browsing history or cookies to ${profile.name}."
                } else {
                    "Open a new tab to start browsing."
                },
                actionLabel = if (showPrivate) "New Private Tab" else "New Tab",
                onAction = { onNewTab(showPrivate) },
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(displayedTabs, key = { _, tab -> tab.id }) { index, tab ->
                    TabCard(
                        tab = tab,
                        isActive = tab.id == activeTabId,
                        accentColor = accentColor,
                        reorderMode = reorderMode,
                        canMovePrev = index > 0,
                        canMoveNext = index < displayedTabs.lastIndex,
                        onSelect = { onSelectTab(tab.id) },
                        onClose = { onCloseTab(tab.id) },
                        onMovePrev = { onMoveTab(tab.id, -1, showPrivate) },
                        onMoveNext = { onMoveTab(tab.id, 1, showPrivate) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitcherSegment(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedColor else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TabCard(
    tab: TabUiModel,
    isActive: Boolean,
    accentColor: Color,
    reorderMode: Boolean,
    canMovePrev: Boolean,
    canMoveNext: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 2.5.dp else 1.dp,
            color = if (isActive) accentColor else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = if (isActive) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Card header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isActive) accentColor.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (tab.isPrivate) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Text(
                            text = tab.displayTitle.take(1).uppercase(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tab.displayTitle,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Close tab",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Minimalist page preview body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (tab.isPrivate) Icons.Outlined.Shield else Icons.Filled.Public,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = tab.displayHost,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tab.isLoading) {
                        Text(
                            text = "Loading ${tab.progress}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = accentColor
                        )
                    }
                }
            }

            // Reorder controls when reorder mode is active
            if (reorderMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = onMovePrev, enabled = canMovePrev) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Move tab earlier",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onMoveNext, enabled = canMoveNext) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Move tab later",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
