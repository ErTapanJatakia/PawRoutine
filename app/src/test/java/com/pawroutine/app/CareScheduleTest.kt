package com.pawroutine.app

import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class CareScheduleTest {
    private fun millis(value:String)=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).parse(value)!!.time
    @Test fun onceTasksDoNotRepeat() {
        assertNull(CareSchedule.nextDueMillis("2026-12-10 08:00","Once",millis("2026-12-10 09:00")))
    }
    @Test fun dailyTasksAdvancePastMissedOccurrence() {
        val next=CareSchedule.nextDueMillis("2026-12-10 08:00","Daily",millis("2026-12-12 09:00"))!!
        assertEquals(millis("2026-12-13 08:00"),next)
    }
    @Test fun weeklyTasksAdvancePastMissedOccurrence() {
        val next=CareSchedule.nextDueMillis("2026-12-01 08:00","Weekly",millis("2026-12-16 09:00"))!!
        assertEquals(millis("2026-12-22 08:00"),next)
    }
    @Test fun invalidDateIsRejected() {
        assertNull(CareSchedule.nextDueMillis("not-a-date","Daily",0L))
    }
}
