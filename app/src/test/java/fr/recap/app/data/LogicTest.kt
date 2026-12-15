package fr.recap.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private fun task(kind: DueKind, date: LocalDate, done: Boolean = false, tags: List<Long> = emptyList()) =
        Task(1, 1, "t", done, Due(kind, date.toEpochDay(), if (kind == DueKind.TIME) 600 else null), tags, 0)

    @Test fun dayColors() {
        val due = LocalDate.of(2027, 4, 5)
        assertEquals(TaskColor.BLACK, colorOf(task(DueKind.DAY, due), LocalDate.of(2027, 4, 3)))
        assertEquals(TaskColor.RED, colorOf(task(DueKind.DAY, due), LocalDate.of(2027, 4, 4)))
        assertEquals(TaskColor.RED, colorOf(task(DueKind.TIME, due), LocalDate.of(2027, 4, 5)))
        assertEquals(TaskColor.RED, colorOf(task(DueKind.DAY, due), LocalDate.of(2027, 5, 1)))
        assertEquals(TaskColor.GREEN, colorOf(task(DueKind.DAY, due, done = true), LocalDate.of(2027, 4, 4)))
    }

    @Test fun monthColors() {
        val march = LocalDate.of(2027, 3, 1)
        assertEquals(TaskColor.BLACK, colorOf(task(DueKind.MONTH, march), LocalDate.of(2027, 2, 27)))
        assertEquals(TaskColor.YELLOW, colorOf(task(DueKind.MONTH, march), LocalDate.of(2027, 2, 28)))
        assertEquals(TaskColor.YELLOW, colorOf(task(DueKind.MONTH, march), LocalDate.of(2027, 3, 15)))
        assertEquals(TaskColor.RED, colorOf(task(DueKind.MONTH, march), LocalDate.of(2027, 3, 16)))
        assertEquals(TaskColor.RED, colorOf(task(DueKind.MONTH, march), LocalDate.of(2027, 4, 2)))
        assertEquals(TaskColor.GREEN, colorOf(task(DueKind.MONTH, march, done = true), LocalDate.of(2027, 3, 20)))
    }

    @Test fun filterKeepsUntagged() {
        assertTrue(matchesFilter(task(DueKind.DAY, LocalDate.now()), setOf(5)))
        assertTrue(matchesFilter(task(DueKind.DAY, LocalDate.now(), tags = listOf(5, 6)), setOf(5)))
        assertFalse(matchesFilter(task(DueKind.DAY, LocalDate.now(), tags = listOf(6)), setOf(5)))
        assertTrue(matchesFilter(task(DueKind.DAY, LocalDate.now(), tags = listOf(6)), emptySet()))
    }

    @Test fun sortOrder() {
        val d = LocalDate.of(2027, 4, 1).toEpochDay()
        val month = Due(DueKind.MONTH, d)
        val day = Due(DueKind.DAY, d)
        val time = Due(DueKind.TIME, d, 8 * 60)
        val next = Due(DueKind.DAY, d + 1)
        assertEquals(listOf(month, day, time, next), listOf(next, time, day, month).sortedBy { sortKey(it) })
    }

    @Test fun labels() {
        assertEquals("05/04/2027 à 14h30", dueLabel(Due(DueKind.TIME, LocalDate.of(2027, 4, 5).toEpochDay(), 14 * 60 + 30)))
        assertEquals("mars 2027", dueLabel(Due(DueKind.MONTH, LocalDate.of(2027, 3, 1).toEpochDay())))
    }

    @Test fun tomorrowNotification() {
        val tomorrow = LocalDate.of(2027, 4, 1)
        val list = listOf(
            task(DueKind.DAY, tomorrow),
            task(DueKind.MONTH, tomorrow),
            task(DueKind.DAY, tomorrow, done = true),
            task(DueKind.DAY, tomorrow.plusDays(1)),
        )
        assertEquals(2, tasksStartingOn(list, tomorrow).size)
    }
}
