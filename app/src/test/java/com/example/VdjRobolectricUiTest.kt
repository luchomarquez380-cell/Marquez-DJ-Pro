package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.BuiltInMappings
import com.example.data.MappingJsonSerializer
import com.example.data.SettingsRepository
import com.example.data.VdjDatabaseHelper
import com.example.library.LibraryRepository
import com.example.model.LibrarySortMode
import com.example.model.LibraryTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VdjRobolectricUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `mapping serializer round trip and validation work`() {
        val json = MappingJsonSerializer.toJson(BuiltInMappings.pioneerDdj400)
        val decoded = MappingJsonSerializer.fromJson(json).getOrThrow()
        assertEquals(BuiltInMappings.pioneerDdj400.entries.size, decoded.entries.size)
        assertTrue(MappingJsonSerializer.fromJson("{}").isFailure)
    }

    @Test
    fun `sqlite database and library sorting work offline`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = VdjDatabaseHelper(context)
        val mappings = db.getAllMappings()
        assertTrue(mappings.size >= 4)

        val repo = LibraryRepository(db)
        val sample = listOf(
            LibraryTrack("1", "Alpha", "DJ One", 128.0, "8A", 9, 240, "House", "/music/a.mp3"),
            LibraryTrack("2", "Beta", "DJ Two", 124.0, "4A", 6, 210, "Deep", "/music/b.mp3")
        )
        repo.cacheTracks(sample)
        val sortedByBpm = repo.filterAndSort(repo.getCachedTracks(), "", "All Crates", LibrarySortMode.BPM)
        assertEquals("Beta", sortedByBpm.first().title)

        val settingsRepo = SettingsRepository(context)
        val updated = settingsRepo.load().copy(leftHandedLayout = true, nightMode = true)
        settingsRepo.save(updated)
        assertTrue(settingsRepo.load().leftHandedLayout)
        assertTrue(settingsRepo.load().nightMode)
        db.close()
    }

    @Test
    fun `ui displays top status bar and opens connection and settings overlays`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_connection_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("conn_host_input").assertIsDisplayed()
        composeRule.onNodeWithTag("conn_close_btn").performClick()

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_settings_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_left_handed_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_close_btn").performClick()
        composeRule.waitForIdle()
    }
}
