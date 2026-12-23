package com.vitta.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.data.local.VittaDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** SQLite de verdade: os fakes de DAO não reproduzem FK, REPLACE nem migração. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class VittaDatabaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `finalizar a sessao mantem as series`() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, VittaDatabase::class.java)
            .allowMainThreadQueries().build()
        val dao = db.sessionDao()
        val session = LocalSessionEntity(
            id = "s", workoutId = null, title = "Treino A", startedAt = "2026-12-22T10:00:00Z",
            completedAt = null, notes = null, painFlag = false, painNote = null,
            syncStatus = SyncStatus.IN_PROGRESS
        )
        dao.upsertSession(session)
        dao.upsertSet(LocalSetEntity("x", "s", "e", 1, 40.0, 10, 8, null, "2026-12-22T10:05:00Z"))

        dao.upsertSession(session.copy(completedAt = "2026-12-22T11:00:00Z", syncStatus = SyncStatus.PENDING))

        assertEquals(1, dao.getSetsForSession("s").size)
        assertEquals(SyncStatus.PENDING, dao.getSessionById("s")?.syncStatus)
        db.close()
    }
}
