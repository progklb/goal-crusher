package app.myjournal2

import app.myjournal2.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class RepeatTest {
    private fun d(s: String) = LocalDate.parse(s)
    private fun rep(every: String, days: Set<Int> = emptySet(), day: Int = 1, month: Int = 1, nth: Int = 0, start: String = "2026-01-01") =
        Repeat("a", "Task", every, days, day, month, nth, false, start, 1)

    @Test fun weekly() {
        val r = rep(Every.WEEK, setOf(1, 4), start = "2026-12-21")
        assertTrue(r.dueOn(d("2026-12-21"))); assertTrue(r.dueOn(d("2026-12-24")))
        assertFalse(r.dueOn(d("2026-12-22"))); assertFalse("before it starts", r.dueOn(d("2026-12-17")))
        assertFalse(r.copy(paused = true).dueOn(d("2026-12-21")))
    }
    @Test fun monthEnds() {
        val r = rep(Every.MONTH, day = 31)
        assertTrue(r.dueOn(d("2027-01-31"))); assertTrue(r.dueOn(d("2027-02-28"))); assertTrue(r.dueOn(d("2028-02-29")))
        assertFalse(r.dueOn(d("2028-02-28"))); assertTrue(r.dueOn(d("2027-04-30")))
    }
    @Test fun nthWeekday() {
        val last = rep(Every.MONTH, setOf(5), nth = Repeat.LAST)
        assertTrue(last.dueOn(d("2027-01-29"))); assertFalse(last.dueOn(d("2027-01-22")))
        assertEquals(d("2027-02-08"), rep(Every.MONTH, setOf(1), nth = 2).nextFrom(d("2027-02-01")))
    }
    @Test fun leapDay() {
        val r = rep(Every.YEAR, day = 29, month = 2)
        assertTrue(r.dueOn(d("2027-02-28"))); assertTrue(r.dueOn(d("2028-02-29"))); assertFalse(r.dueOn(d("2028-02-28")))
    }
    @Test fun tickingOneDayLeavesTheOthers() {
        val r = rep(Every.WEEK, setOf(1))
        val row = r.rowOn(d("2026-12-21")).copy(status = LogStatus.DONE)
        val data = JournalData(repeats = listOf(r), logs = listOf(row), repeatRows = setOf(row.id))
        assertEquals(listOf(LogStatus.DONE), data.logsOn("2026-12-21").map { it.status })
        assertEquals(listOf(LogStatus.OPEN), data.logsOn("2026-12-28").map { it.status })
        assertEquals("ticked: nothing left over", 0, data.openTasksBefore("2026-12-22").size)
        assertEquals("only the latest missed one", listOf("2027-01-11"), data.openTasksBefore("2027-01-13").map { it.date })
        assertEquals("due again today", 0, data.openTasksBefore("2027-01-11").size)
    }
    @Test fun skippedDayStaysHidden() {
        val r = rep(Every.WEEK, setOf(1))
        val data = JournalData(repeats = listOf(r), repeatRows = setOf(r.rowId(d("2026-12-21"))))
        assertTrue(data.logsOn("2026-12-21").isEmpty()); assertTrue(data.openTasksBefore("2026-12-22").isEmpty())
    }
}
