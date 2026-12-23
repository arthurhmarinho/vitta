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

    @Test
    fun `migrar da versao 1 preserva treinos e copia os nomes`() = runTest {
        val name = "migracao.db"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { v1 ->
            V1_SCHEMA.forEach(v1::execSQL)
            v1.execSQL("INSERT INTO local_sessions VALUES ('s',NULL,'Treino A','2026-12-22T10:00:00Z',NULL,NULL,0,NULL,'PENDING')")
            v1.execSQL("INSERT INTO local_sets VALUES ('x','s','e',1,40,10,8,NULL,'2026-12-22T10:05:00Z')")
            v1.execSQL("INSERT INTO cached_workouts VALUES ('w','A','Coach',NULL,NULL,0,'t')")
            v1.execSQL("INSERT INTO cached_workout_exercises VALUES ('we','w','e','Supino reto','Peito',0,3,10,NULL,NULL,NULL,NULL)")
            v1.version = 1
        }
        val db = Room.databaseBuilder(context, VittaDatabase::class.java, name)
            .addMigrations(VittaDatabase.MIGRATION_1_2).allowMainThreadQueries().build()

        assertEquals(1, db.sessionDao().getSetsForSession("s").size)
        db.query("SELECT name FROM cached_exercises WHERE id = 'e'", null).use {
            it.moveToFirst()
            assertEquals("Supino reto", it.getString(0))
        }
        db.close()
    }

    private companion object {
        /** Tabelas exatamente como a versão 1 (0.1.0 a 0.3.0) as criou. */
        val V1_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `cached_workouts` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `coachName` TEXT NOT NULL, `coachNote` TEXT, `estimatedMinutes` INTEGER, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `cached_workout_exercises` (`id` TEXT NOT NULL, `workoutId` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `muscleGroup` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `targetSets` INTEGER NOT NULL, `targetReps` INTEGER NOT NULL, `targetLoadKg` REAL, `targetRpe` INTEGER, `restSeconds` INTEGER, `notes` TEXT, PRIMARY KEY(`id`), FOREIGN KEY(`workoutId`) REFERENCES `cached_workouts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_cached_workout_exercises_workoutId` ON `cached_workout_exercises` (`workoutId`)",
            "CREATE TABLE IF NOT EXISTS `local_sessions` (`id` TEXT NOT NULL, `workoutId` TEXT, `title` TEXT NOT NULL, `startedAt` TEXT NOT NULL, `completedAt` TEXT, `notes` TEXT, `painFlag` INTEGER NOT NULL, `painNote` TEXT, `syncStatus` TEXT NOT NULL, PRIMARY KEY(`id`))",
            "CREATE INDEX IF NOT EXISTS `index_local_sessions_syncStatus` ON `local_sessions` (`syncStatus`)",
            "CREATE INDEX IF NOT EXISTS `index_local_sessions_startedAt` ON `local_sessions` (`startedAt`)",
            "CREATE TABLE IF NOT EXISTS `local_sets` (`id` TEXT NOT NULL, `sessionId` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `setNumber` INTEGER NOT NULL, `loadKg` REAL NOT NULL, `reps` INTEGER NOT NULL, `rpe` INTEGER, `notes` TEXT, `performedAt` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`sessionId`) REFERENCES `local_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_local_sets_sessionId` ON `local_sets` (`sessionId`)",
            "CREATE INDEX IF NOT EXISTS `index_local_sets_exerciseId` ON `local_sets` (`exerciseId`)"
        )
    }
}
