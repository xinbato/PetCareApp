package com.example.petcare.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class NotificationHelperTest {

    private fun millisAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun computeVaccinationTriggerMillis_pastOrZero_returnsNull() {
        val now = millisAt(2026, Calendar.MAY, 10, 10, 0)
        assertNull(NotificationHelper.computeVaccinationTriggerMillis(0L, 1L, now))
        assertNull(NotificationHelper.computeVaccinationTriggerMillis(now - 1_000L, 1L, now))
    }

    @Test
    fun computeVaccinationTriggerMillis_futureOutsideWindow_schedulesAt9AmDaysBefore() {
        val now = millisAt(2026, Calendar.MAY, 10, 10, 0)
        val scheduled = millisAt(2026, Calendar.MAY, 15, 14, 0)
        val expected = millisAt(2026, Calendar.MAY, 12, 9, 0)

        val actual = NotificationHelper.computeVaccinationTriggerMillis(
            scheduledDateMillis = scheduled,
            reminderDaysBefore = 3L,
            nowMillis = now,
        )

        assertEquals(expected, actual)
    }

    @Test
    fun computeVaccinationTriggerMillis_insideWindowAfter9Am_schedulesImmediateDelay() {
        val now = millisAt(2026, Calendar.MAY, 10, 10, 0)
        val scheduled = millisAt(2026, Calendar.MAY, 11, 14, 0)

        val actual = NotificationHelper.computeVaccinationTriggerMillis(
            scheduledDateMillis = scheduled,
            reminderDaysBefore = 2L,
            nowMillis = now,
        )

        assertEquals(now + 60_000L, actual)
    }

    @Test
    fun computeNextDailyTriggerMillis_beforeAndAfterTime_schedulesTodayOrTomorrow() {
        val morningNow = millisAt(2026, Calendar.MAY, 10, 7, 30)
        val todayAt8 = millisAt(2026, Calendar.MAY, 10, 8, 0)
        val tomorrowAt8 = millisAt(2026, Calendar.MAY, 11, 8, 0)

        assertEquals(
            todayAt8,
            NotificationHelper.computeNextDailyTriggerMillis(8, 0, 0L, morningNow),
        )
        assertEquals(
            tomorrowAt8,
            NotificationHelper.computeNextDailyTriggerMillis(8, 0, 0L, todayAt8),
        )
    }

    @Test
    fun computeNextDailyTriggerMillis_pastEndDate_returnsNull() {
        val now = millisAt(2026, Calendar.MAY, 10, 10, 0)
        val endBeforeTomorrow = millisAt(2026, Calendar.MAY, 10, 23, 59)

        assertNull(
            NotificationHelper.computeNextDailyTriggerMillis(8, 0, endBeforeTomorrow, now),
        )
        assertNull(
            NotificationHelper.computeNextDailyTriggerMillis(8, 0, now - 1_000L, now),
        )
    }
}
