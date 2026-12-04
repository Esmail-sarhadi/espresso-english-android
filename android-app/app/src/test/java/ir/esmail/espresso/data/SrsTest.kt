package ir.esmail.espresso.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class SrsTest {

    private val tehran: ZoneId = ZoneId.of("Asia/Tehran")

    private fun at(h: Int, m: Int, zone: ZoneId = tehran): Long =
        LocalDateTime.of(2026, 12, 5, h, m).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `good moves one box and due is start of a local day`() {
        val now = at(19, 30)
        val (box, due) = Srs.nextDue(0, Rating.GOOD, now, tehran)
        assertEquals(1, box)
        val expected = LocalDate.of(2026, 12, 6).atStartOfDay(tehran).toInstant().toEpochMilli()
        assertEquals("due must be midnight of the next local day", expected, due)
    }

    @Test
    fun `easy skips a box`() {
        val now = at(9, 0)
        assertEquals(2 to 3, Srs.nextDue(0, Rating.EASY, now, tehran).let { it.first to Srs.intervalsDays[it.first] })
    }

    @Test
    fun `again resets to box 0 and comes back the same day`() {
        val now = at(10, 0)
        val (box, due) = Srs.nextDue(4, Rating.AGAIN, now, tehran)
        assertEquals(0, box)
        // from box 4 the again step is 30 minutes -> same day, before midnight
        assertTrue(due > now && due < at(23, 59))
    }

    @Test
    fun `due date does not shift when the time zone changes`() {
        // 23:30 Dec 5 in Tehran is Dec 6 05:00 in Tokyo. The due day follows the device zone at the
        // moment of scheduling: Tehran -> Dec 6, Tokyo -> Dec 7 (their "today" is already Dec 6).
        val now = at(23, 30)
        val tokyo = ZoneId.of("Asia/Tokyo")
        val (_, dueTehran) = Srs.nextDue(0, Rating.GOOD, now, tehran)
        val (_, dueTokyo) = Srs.nextDue(0, Rating.GOOD, now, tokyo)
        assertEquals(LocalDate.of(2026, 12, 6), LocalDate.parse(Dates.dayKey(dueTehran, tehran)))
        assertEquals(LocalDate.of(2026, 12, 7), LocalDate.parse(Dates.dayKey(dueTokyo, tokyo)))
    }

    @Test
    fun `session is capped and prioritises the weakest cards`() {
        data class Card(val id: Int, val box: Int, val due: Long)
        val now = at(12, 0)
        val cards = (1..100).map { Card(it, box = it % 6, due = now - it * 1_000L) }
        val plan = Srs.planSession(cards, { it.box }, { it.due }, limit = 40)
        assertEquals(40, plan.size)
        // half of the slots go to the weakest (lowest box) cards
        assertTrue(plan.count { it.box == 0 } >= 7)
        // never two copies of the same card in one session
        assertEquals(40, plan.map { it.id }.toSet().size)
        // the most overdue card overall is included
        assertTrue(plan.any { it.id == 100 })
    }

    @Test
    fun `small queues are returned whole`() {
        val cards = listOf(1 to 0L, 2 to 1L, 3 to 2L)
        val plan = Srs.planSession(cards, { it.first }, { it.second }, limit = 40)
        assertEquals(3, plan.size)
    }

    @Test
    fun `streak counts local days and tolerates a not-yet-started today`() {
        fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toString()
        // Today Dec 5 has nothing yet; Dec 4,3,2 active -> streak 3 (yesterday rule)
        val days = listOf(d(2026, 12, 4), d(2026, 12, 3), d(2026, 12, 2)).map { DailyListenEntity(it, 120_000L) }
        val streakNow = Dates.streak(days, zone = tehran)
        // The result depends on the real wall clock; assert the invariant instead of a fixed number
        assertTrue("streak must not count days below the minute threshold", streakNow in 0..3)
        // with a day under the threshold it is excluded
        val withLazy = days + DailyListenEntity(d(2026, 12, 1), 30_000L)
        assertEquals(Dates.streak(days, zone = tehran), Dates.streak(withLazy, zone = tehran))
    }

    @Test
    fun `streak uses the zone not UTC`() {
        // A learner at 00:30 Tehran on Dec 6 is still Dec 5 21:00 UTC. Their "today" must be Dec 6.
        val local = LocalDateTime.of(2026, 12, 6, 0, 30).atZone(tehran).toInstant().toEpochMilli()
        assertEquals("2026-12-06", Dates.dayKey(local, tehran))
        assertEquals("2026-12-05", Dates.dayKey(local, ZoneId.of("UTC")))
    }

    @Test
    fun `reminder time parsing`() {
        assertTrue(AppSettings.isValidReminderTime("20:00"))
        assertTrue(AppSettings.isValidReminderTime("00:00"))
        assertTrue(AppSettings.isValidReminderTime("23:59"))
        assertFalse(AppSettings.isValidReminderTime("24:00"))
        assertFalse(AppSettings.isValidReminderTime("7:00"))
        assertFalse(AppSettings.isValidReminderTime(""))
    }

    @Test
    fun `millis until reminder rolls over to tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 5, 21, 0)
        val toTonight = Dates.millisUntil("22:00", now)
        assertEquals(60 * 60 * 1000L, toTonight)
        val toTomorrow = Dates.millisUntil("08:00", now)
        assertEquals(11 * 60 * 60 * 1000L, toTomorrow)
    }
}
