package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Multi-profile isolation schema:
 * Every browsing record table carries a non-null `profileId` foreign key referencing
 * `profiles.id` with `ON DELETE CASCADE`. Combined with strict `WHERE profileId = :profileId`
 * queries in [AuraDao], each profile's tabs, bookmarks, folders, history, reading list,
 * shortcuts, and downloads remain strictly isolated from every other profile.
 */

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val avatarText: String,
    val isGuest: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val isDefault: Boolean = false,
    val searchEngine: String = SearchEngine.GOOGLE.name,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val homepageUrl: String = UrlUtils.DEFAULT_HOMEPAGE,
    val textZoomPercent: Int = 100,
    val desktopSiteDefault: Boolean = false,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val hasPin: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
}

@Entity(
    tableName = "tabs",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class TabEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val url: String,
    val title: String,
    val orderIndex: Int,
    val desktopSite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmark_folders",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class BookmarkFolderEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("folderId")]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val folderId: String? = null,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "history",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("visitedAt")]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: String,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reading_list",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class ReadingListEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val title: String,
    val url: String,
    val isRead: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class DownloadEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val status: String = DownloadStatus.COMPLETED.name,
    val systemDownloadId: Long = -1L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shortcuts",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class ShortcutEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val title: String,
    val url: String,
    val colorHex: Long,
    val orderIndex: Int
)
