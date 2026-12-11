package com.shamil.goalgrid

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.shamil.goalgrid.data.AppDatabase
import com.shamil.goalgrid.data.Backup
import com.shamil.goalgrid.data.Ids
import com.shamil.goalgrid.data.Repository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DaoTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: Repository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
        repo = Repository(db.dao())
    }
    @After fun tearDown() = db.close()

    @Test fun layoutCreatedOnceWith64Habits() = runBlocking {
        repo.init(); repo.init()
        assertEquals(8, db.dao().spheresNow().size)
        assertEquals(64, db.dao().habitsNow().size)
        assertNotNull(db.dao().goalNow())
    }

    @Test fun toggleMarkTwiceRemovesIt() = runBlocking {
        repo.init()
        val h = Ids.habit(0, 0)
        assertTrue(repo.toggle(h, 100))
        assertEquals(1, db.dao().marksOn(100).size)
        assertFalse(repo.toggle(h, 100))
        assertEquals(0, db.dao().marksOn(100).size)
    }

    @Test fun fillExampleKeepsUserText() = runBlocking {
        repo.init()
        repo.renameSphere(Ids.sphere(0), "Мой сон")
        repo.renameHabit(Ids.habit(1, 0), "Бег 5 км")
        repo.fillExample()
        assertEquals("2027 — мой лучший год", db.dao().goalNow()!!.title)
        val spheres = db.dao().spheresNow()
        assertEquals("Мой сон", spheres[0].title)
        assertEquals("Движение", spheres[1].title)
        val habits = db.dao().habitsNow()
        assertEquals("Бег 5 км", habits.first { it.id == Ids.habit(1, 0) }.title)
        assertEquals(64, habits.count { it.title.isNotBlank() })
        assertEquals("Читать перед сном", habits.first { it.id == Ids.habit(0, 7) }.title) // «Мой сон» → подсказки «Сон» по префиксу? нет — берутся из примера позиции
    }

    @Test fun flowsEmitChanges() = runBlocking {
        repo.init()
        repo.setGoal("  Цель  ")
        assertEquals("Цель", db.dao().goal().first()!!.title)
        repo.toggle(Ids.habit(2, 3), 5)
        assertEquals(listOf(Ids.habit(2, 3)), db.dao().marks().first().map { it.habitId })
    }

    @Test fun backupRoundTrip() = runBlocking {
        repo.init(); repo.fillExample()
        repo.setFocus(Ids.habit(0, 1), true)
        repo.toggle(Ids.habit(0, 1), 20000); repo.toggle(Ids.habit(3, 4), 20001)
        val json = Backup.toJson(repo.snapshot())
        // испортим данные и восстановим
        repo.setGoal("другое"); repo.toggle(Ids.habit(0, 1), 20000)
        repo.restore(Backup.fromJson(json))
        assertEquals("2027 — мой лучший год", db.dao().goalNow()!!.title)
        assertEquals(setOf(Ids.habit(0, 1) to 20000L, Ids.habit(3, 4) to 20001L), db.dao().allMarks().map { it.habitId to it.day }.toSet())
        assertTrue(db.dao().habitsNow().first { it.id == Ids.habit(0, 1) }.focus)
    }

    @Test(expected = IllegalArgumentException::class) fun backupRejectsForeignJson() { Backup.fromJson("{\"a\":1}") }
}
