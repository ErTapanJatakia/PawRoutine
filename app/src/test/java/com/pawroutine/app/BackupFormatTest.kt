package com.pawroutine.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupFormatTest {
    @Test fun backupFormatIdentifierIsStable() {
        assertEquals("PawRoutineBackup", BackupFormat.FORMAT)
        assertEquals(1, BackupFormat.VERSION)
    }
}
