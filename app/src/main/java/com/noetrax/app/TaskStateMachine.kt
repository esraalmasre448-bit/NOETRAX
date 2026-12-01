package com.noetrax.app

/**
 * Explicit state machine for durable agent/workspace jobs.
 *
 * Terminal states are immutable. Side effects must only start after a job has
 * passed approval (when required) and entered QUEUED.
 */
internal data class ApprovalOutcome(val approvalStatus: String, val taskStatus: String)

internal object TaskStateMachine {
    fun resolveApproval(approved: Boolean, expired: Boolean): ApprovalOutcome = when {
        expired -> ApprovalOutcome("EXPIRED", "CANCELLED")
        approved -> ApprovalOutcome("APPROVED", "QUEUED")
        else -> ApprovalOutcome("REJECTED", "CANCELLED")
    }

    private val transitions = mapOf(
        "DRAFT" to setOf("VALIDATING", "CANCELLED"),
        "VALIDATING" to setOf("AWAITING_APPROVAL", "QUEUED", "FAILED", "CANCELLED"),
        "AWAITING_APPROVAL" to setOf("QUEUED", "CANCELLED"),
        "QUEUED" to setOf("RUNNING", "CANCELLED"),
        "RUNNING" to setOf("VERIFYING", "FAILED", "CANCELLED"),
        "VERIFYING" to setOf("SUCCEEDED", "FAILED", "CANCELLED"),
        "SUCCEEDED" to emptySet(),
        "FAILED" to emptySet(),
        "CANCELLED" to emptySet()
    )

    fun isKnown(status: String): Boolean = status in transitions

    fun canTransition(from: String, to: String): Boolean =
        to in transitions[from].orEmpty()

    fun requireTransition(from: String, to: String) {
        require(isKnown(from)) { "حالة المهمة الحالية غير معروفة: $from" }
        require(isKnown(to)) { "حالة المهمة المطلوبة غير معروفة: $to" }
        check(canTransition(from, to)) {
            "انتقال حالة المهمة غير مسموح: $from → $to"
        }
    }
}
