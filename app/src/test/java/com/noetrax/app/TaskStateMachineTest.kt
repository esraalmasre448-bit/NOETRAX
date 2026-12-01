package com.noetrax.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskStateMachineTest {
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
