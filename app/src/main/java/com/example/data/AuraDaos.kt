package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuraDao {
    // Profiles
    @Query("SELECT * FROM profiles ORDER BY isGuest ASC, lastUsedAt DESC")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles")
    suspend fun getAllProfilesOnce(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE isDefault = 1 AND isGuest = 0 LIMIT 1")
    suspend fun getDefaultProfile(): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE isGuest = 1 LIMIT 1")
    suspend fun getGuestProfile(): ProfileEntity?

    @Query("SELECT COUNT(*) FROM profiles WHERE isGuest = 0")
    suspend fun countRegularProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Query("UPDATE profiles SET isDefault = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
    suspend fun setDefaultProfile(profileId: String)

    @Query("UPDATE profiles SET lastUsedAt = :timestamp WHERE id = :profileId")
    suspend fun touchProfileLastUsed(profileId: String, timestamp: Long)

    @Query("DELETE FROM profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: String)

    // Tabs (regular persisted tabs only; private/incognito tabs stay in memory only)
    @Query("SELECT * FROM tabs WHERE profileId = :profileId ORDER BY orderIndex ASC, updatedAt ASC")
    fun observeTabs(profileId: String): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs WHERE profileId = :profileId ORDER BY orderIndex ASC, updatedAt ASC")
    suspend fun getTabsOnce(profileId: String): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTab(tab: TabEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTabs(tabs: List<TabEntity>)

    @Query("DELETE FROM tabs WHERE profileId = :profileId AND id = :tabId")
    suspend fun deleteTab(profileId: String, tabId: String)

    @Query("DELETE FROM tabs WHERE profileId = :profileId")
    suspend fun deleteAllTabs(profileId: String)

    // Bookmark Folders
    @Query("SELECT * FROM bookmark_folders WHERE profileId = :profileId ORDER BY name ASC")
    fun observeBookmarkFolders(profileId: String): Flow<List<BookmarkFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmarkFolder(folder: BookmarkFolderEntity)

    @Query("DELETE FROM bookmark_folders WHERE profileId = :profileId AND id = :folderId")
    suspend fun deleteBookmarkFolder(profileId: String, folderId: String)

    @Query("UPDATE bookmarks SET folderId = NULL WHERE profileId = :profileId AND folderId = :folderId")
    suspend fun clearFolderFromBookmarks(profileId: String, folderId: String)

    // Bookmarks
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeBookmarks(profileId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId AND id = :bookmarkId")
    suspend fun deleteBookmark(profileId: String, bookmarkId: String)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId AND url = :url")
    suspend fun deleteBookmarkByUrl(profileId: String, url: String)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId")
    suspend fun deleteAllBookmarks(profileId: String)

    // History
    @Query("SELECT * FROM history WHERE profileId = :profileId ORDER BY visitedAt DESC LIMIT 500")
    fun observeHistory(profileId: String): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE profileId = :profileId AND id = :entryId")
    suspend fun deleteHistoryItem(profileId: String, entryId: Long)

    @Query("DELETE FROM history WHERE profileId = :profileId")
    suspend fun clearHistory(profileId: String)

    // Reading List
    @Query("SELECT * FROM reading_list WHERE profileId = :profileId ORDER BY isRead ASC, savedAt DESC")
    fun observeReadingList(profileId: String): Flow<List<ReadingListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingItem(item: ReadingListEntity)

    @Query("UPDATE reading_list SET isRead = :isRead WHERE profileId = :profileId AND id = :itemId")
    suspend fun setReadingItemRead(profileId: String, itemId: String, isRead: Boolean)

    @Query("DELETE FROM reading_list WHERE profileId = :profileId AND id = :itemId")
    suspend fun deleteReadingItem(profileId: String, itemId: String)

    @Query("DELETE FROM reading_list WHERE profileId = :profileId")
    suspend fun deleteAllReadingList(profileId: String)

    // Downloads
    @Query("SELECT * FROM downloads WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeDownloads(profileId: String): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE profileId = :profileId AND id = :downloadId")
    suspend fun deleteDownload(profileId: String, downloadId: String)

    @Query("DELETE FROM downloads WHERE profileId = :profileId")
    suspend fun clearDownloads(profileId: String)

    // Shortcuts
    @Query("SELECT * FROM shortcuts WHERE profileId = :profileId ORDER BY orderIndex ASC")
    fun observeShortcuts(profileId: String): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts WHERE profileId = :profileId ORDER BY orderIndex ASC")
    suspend fun getShortcutsOnce(profileId: String): List<ShortcutEntity>

    @Query("SELECT COUNT(*) FROM shortcuts WHERE profileId = :profileId")
    suspend fun countShortcuts(profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcut(shortcut: ShortcutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcuts(shortcuts: List<ShortcutEntity>)

    @Query("DELETE FROM shortcuts WHERE profileId = :profileId AND id = :shortcutId")
    suspend fun deleteShortcut(profileId: String, shortcutId: String)

    // Complete profile content wipe (used for Guest profile on exit!)
    @Query("DELETE FROM bookmark_folders WHERE profileId = :profileId")
    suspend fun deleteAllFolders(profileId: String)
}
