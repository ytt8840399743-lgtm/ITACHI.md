package com.itachi.assistant

import com.itachi.assistant.core.guardian.Guardian
import com.itachi.assistant.core.model.ActionKind
import com.itachi.assistant.core.model.ActionProposal
import com.itachi.assistant.core.model.AutonomyMode
import com.itachi.assistant.core.model.PermissionDecision
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardianTest {
    private fun proposal(
        action: ActionKind = ActionKind.MEMORY_SAVE,
        external: Boolean = false,
        destructive: Boolean = false,
        paid: Boolean = false
    ) = ActionProposal(
        id = "p1",
        action = action,
        target = "test",
        scope = "local",
        external = external,
        destructive = destructive,
        paid = paid,
        correlationId = "c1"
    )

    @Test
    fun emergencyStopBlocksNonStatusActions() {
        val guardian = Guardian()
        guardian.triggerEmergencyStop()
        assertTrue(guardian.evaluate(proposal(ActionKind.MEMORY_SAVE), AutonomyMode.AUTONOMOUS) is PermissionDecision.Denied)
        assertTrue(guardian.evaluate(proposal(ActionKind.SYSTEM_STATUS), AutonomyMode.OBSERVER) is PermissionDecision.Allowed)
    }

    @Test
    fun paidActionsAreAlwaysDenied() {
        val guardian = Guardian()
        val result = guardian.evaluate(proposal(paid = true), AutonomyMode.AUTONOMOUS)
        assertTrue(result is PermissionDecision.Denied)
    }

    @Test
    fun destructiveAndExternalRequireApproval() {
        val guardian = Guardian()
        assertTrue(guardian.evaluate(proposal(destructive = true), AutonomyMode.AUTONOMOUS) is PermissionDecision.ApprovalRequired)
        assertTrue(guardian.evaluate(proposal(external = true), AutonomyMode.AUTONOMOUS) is PermissionDecision.ApprovalRequired)
        assertTrue(guardian.evaluate(proposal(action = ActionKind.SCREEN_ACTION), AutonomyMode.AUTONOMOUS) is PermissionDecision.ApprovalRequired)
    }

    @Test
    fun observerBlocksWritesBalancedAllowsLocalWrites() {
        val guardian = Guardian()
        assertTrue(guardian.evaluate(proposal(ActionKind.MEMORY_SAVE), AutonomyMode.OBSERVER) is PermissionDecision.ApprovalRequired)
        assertTrue(guardian.evaluate(proposal(ActionKind.MEMORY_SAVE), AutonomyMode.BALANCED) is PermissionDecision.Allowed)
        assertTrue(guardian.evaluate(proposal(ActionKind.TASK_CREATE), AutonomyMode.BALANCED) is PermissionDecision.Allowed)
    }
}
