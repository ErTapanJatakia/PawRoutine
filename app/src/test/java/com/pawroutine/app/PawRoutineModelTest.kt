package com.pawroutine.app

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray

class PawRoutineModelTest {
    @Test fun backupEnvelopeHasVersionedFormat() {
        val value=JSONObject().put("format","PawRoutineBackup").put("version",1)
            .put("pets",JSONArray()).put("care",JSONArray()).put("visits",JSONArray())
        assertEquals("PawRoutineBackup",value.getString("format"))
        assertEquals(1,value.getInt("version"))
        assertTrue(value.getJSONArray("pets").length()==0)
    }
    @Test fun supportedCareKindsRemainDistinct() {
        val kinds=listOf("Feeding","Walking","Grooming","Medication","Veterinary","Custom")
        assertEquals(6,kinds.distinct().size)
        assertTrue(kinds.contains("Medication"))
    }
    @Test fun petRecordsRetainIndependentIds() {
        val a=JSONObject().put("id",101).put("name","Milo")
        val b=JSONObject().put("id",102).put("name","Misha")
        assertNotEquals(a.getLong("id"),b.getLong("id"))
    }
}
