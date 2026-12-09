package com.pawroutine.app

import org.junit.Assert.*
import org.junit.Test

class PawRoutineModelTest {
    @Test fun supportedCareKindsRemainDistinct() {
        val kinds=listOf("Feeding","Walking","Grooming","Medication","Veterinary","Custom")
        assertEquals(6,kinds.distinct().size)
        assertTrue(kinds.contains("Medication"))
    }
    @Test fun petRecordsRetainIndependentIds() {
        val a=Pet(101L,"Milo","Dog","","","")
        val b=Pet(102L,"Misha","Cat","","","")
        assertNotEquals(a.id,b.id)
        assertNotEquals(a,b)
    }
    @Test fun completionStateIsExplicit() {
        val pending=Care(1L,101L,"Feeding","50g","2026-12-10 08:00","Daily",false)
        assertFalse(pending.done)
        assertTrue(pending.copy(done=true).done)
    }
}
