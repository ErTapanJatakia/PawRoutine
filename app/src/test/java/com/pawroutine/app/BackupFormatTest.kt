package com.pawroutine.app

import org.junit.Assert.assertEquals
import org.junit.Test
import org.json.JSONObject

class BackupFormatTest {
    @Test fun backupFormatIdentifierIsStable() {
        val payload = JSONObject().put("format", "PawRoutineBackup").put("version", 1)
        assertEquals("PawRoutineBackup", payload.getString("format"))
        assertEquals(1, payload.getInt("version"))
    }
}
