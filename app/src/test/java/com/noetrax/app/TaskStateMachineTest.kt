package com.noetrax.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class TaskStateMachineTest {
    @Test fun voiceActionsRequireExactAllowlistedCommands() {
        assertEquals("OPEN_WHATSAPP", VoiceDeviceAction.parse("افتح واتساب")?.id)
        assertEquals("OPEN_CAMERA", VoiceDeviceAction.parse("افتح الكاميرا")?.id)
        assertEquals("OPEN_SETTINGS", VoiceDeviceAction.parse("افتح الإعدادات")?.id)
        assertNull(VoiceDeviceAction.parse("احذف كل الملفات"))
        assertNull(VoiceDeviceAction.parse("أرسل رسالة إلى الجميع"))
    }

    @Test fun approvalOutcomesQueueOnlyApprovedUnexpiredTasks() {
        assertEquals(ApprovalOutcome("APPROVED", "QUEUED"), TaskStateMachine.resolveApproval(true, false))
        assertEquals(ApprovalOutcome("REJECTED", "CANCELLED"), TaskStateMachine.resolveApproval(false, false))
        assertEquals(ApprovalOutcome("EXPIRED", "CANCELLED"), TaskStateMachine.resolveApproval(true, true))
        assertEquals(ApprovalOutcome("EXPIRED", "CANCELLED"), TaskStateMachine.resolveApproval(false, true))
    }

    @Test fun approvalMustPrecedeExecution() {
        assertTrue(TaskStateMachine.canTransition("AWAITING_APPROVAL", "QUEUED"))
        assertFalse(TaskStateMachine.canTransition("AWAITING_APPROVAL", "RUNNING"))
    }

    @Test fun queuedJobsCanStartAndRunningJobsMustVerify() {
        assertTrue(TaskStateMachine.canTransition("QUEUED", "RUNNING"))
        assertTrue(TaskStateMachine.canTransition("RUNNING", "VERIFYING"))
        assertFalse(TaskStateMachine.canTransition("RUNNING", "SUCCEEDED"))
    }

    @Test fun terminalStatesCannotBeReopened() {
        listOf("SUCCEEDED", "FAILED", "CANCELLED").forEach { terminal ->
            assertFalse(TaskStateMachine.canTransition(terminal, "QUEUED"))
            assertFalse(TaskStateMachine.canTransition(terminal, "RUNNING"))
        }
    }

    @Test fun cancellationIsAllowedBeforeCompletion() {
        listOf("DRAFT", "VALIDATING", "AWAITING_APPROVAL", "QUEUED", "RUNNING", "VERIFYING").forEach {
            assertTrue(TaskStateMachine.canTransition(it, "CANCELLED"))
        }
    }

    @Test(expected = IllegalStateException::class)
    fun invalidTransitionThrows() {
        TaskStateMachine.requireTransition("QUEUED", "SUCCEEDED")
    }
}
