package com.scttech.android.kotlin.openfitness.ui.backup

import com.scttech.android.kotlin.openfitness.data.backup.BackupProblem
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupMessagesTest {
    @Test
    fun everyProblemHasAMessage() {
        assertEquals(BackupProblem.entries.toSet(), BACKUP_PROBLEM_MESSAGES.keys)
    }
}
