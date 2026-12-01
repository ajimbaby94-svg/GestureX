package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GestureDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.GestureRepository
import com.example.domain.model.ActionDispatchResult
import com.example.domain.model.DeviceAction
import com.example.domain.model.GestureSource
import com.example.domain.model.GestureType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GestureRepositoryRobolectricTest {

    private lateinit var db: GestureDatabase
    private lateinit var repository: GestureRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GestureDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GestureRepository(db.gestureDao(), SettingsDataStore(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `default seeding binds fist to screenshot and swipes to navigation`() = runTest {
        repository.ensureDefaultMappingsSeeded()

        val fist = repository.getMappingFor(GestureType.CLOSED_FIST)
        val left = repository.getMappingFor(GestureType.HAND_SWIPE_LEFT)
        val right = repository.getMappingFor(GestureType.HAND_SWIPE_RIGHT)
        val up = repository.getMappingFor(GestureType.HAND_SWIPE_UP)

        assertEquals(DeviceAction.TAKE_SCREENSHOT, fist.action)
        assertEquals(DeviceAction.NAVIGATE_BACK, left.action)
        assertEquals(DeviceAction.OPEN_RECENTS, right.action)
        assertEquals(DeviceAction.NAVIGATE_HOME, up.action)
    }

    @Test
    fun `custom app mapping logs and practice stats persist in Room`() = runTest {
        repository.ensureDefaultMappingsSeeded()
        repository.saveMapping(
            gesture = GestureType.VICTORY,
            action = DeviceAction.LAUNCH_CUSTOM_APP,
            targetPackageName = "com.example.music",
            targetAppLabel = "Music Player",
            isEnabled = true
        )

        val updated = repository.getMappingFor(GestureType.VICTORY)
        assertEquals(DeviceAction.LAUNCH_CUSTOM_APP, updated.action)
        assertEquals("com.example.music", updated.targetPackageName)
        assertEquals("Launch Music Player", updated.actionSummary())

        repository.recordExecution(
            gesture = GestureType.CLOSED_FIST,
            source = GestureSource.CAMERA,
            result = ActionDispatchResult.Unavailable(
                DeviceAction.TAKE_SCREENSHOT,
                "Accessibility disabled"
            )
        )
        val logs = repository.recentLogs.first()
        assertEquals(1, logs.size)
        assertEquals("UNAVAILABLE", logs.first().outcome)

        repository.recordPracticeSuccess(GestureType.CLOSED_FIST, 0.91f)
        val stats = repository.practiceStats.first()
        assertEquals(1, stats[GestureType.CLOSED_FIST]?.successCount)
        assertEquals(0.91f, stats[GestureType.CLOSED_FIST]?.bestConfidence ?: 0f, 0.01f)
    }
}
