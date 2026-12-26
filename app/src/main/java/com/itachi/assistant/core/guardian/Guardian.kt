package com.itachi.assistant.core.guardian

import com.itachi.assistant.core.model.ActionKind
import com.itachi.assistant.core.model.ActionProposal
import com.itachi.assistant.core.model.AutonomyMode
import com.itachi.assistant.core.model.PermissionDecision
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Central safety gatekeeper for ITACHI.
 * Enforces:
 * - Emergency stop kill switch
 * - INR 0 hard cap (paid actions always denied)
 * - Approval gating for destructive/external/screen actions
 * - Autonomy mode policies
 */
class Guardian {
    private val emergencyStopped = AtomicBoolean(false)

    fun isEmergencyStopped(): Boolean = emergencyStopped.get()

    fun triggerEmergencyStop() {
        emergencyStopped.set(true)
    }

    fun resetEmergencyStop() {
        emergencyStopped.set(false)
    }

    fun evaluate(
        proposal: ActionProposal,
        mode: AutonomyMode
    ): PermissionDecision {
        if (emergencyStopped.get() && proposal.action != ActionKind.SYSTEM_STATUS) {
            return PermissionDecision.Denied(
                "Emergency stop is active. Resume ITACHI in Safety settings to continue."
            )
        }

        if (proposal.paid) {
            return PermissionDecision.Denied(
                "Blocked by INR 0 spending limit. Paid actions are not permitted."
            )
        }

        if (proposal.destructive) {
            return PermissionDecision.ApprovalRequired(
                "Destructive action '${proposal.action.name}' on '${proposal.target}' requires explicit owner approval."
            )
        }

        if (proposal.external || proposal.action == ActionKind.CONNECTOR_WRITE) {
            return PermissionDecision.ApprovalRequired(
                "External action '${proposal.action.name}' on '${proposal.target}' requires explicit owner approval."
            )
        }

        if (proposal.action == ActionKind.SCREEN_ACTION) {
            return PermissionDecision.ApprovalRequired(
                "Screen control action requires explicit owner approval."
            )
        }

        return when (mode) {
            AutonomyMode.OBSERVER -> when (proposal.action) {
                ActionKind.SYSTEM_STATUS, ActionKind.PROVIDER_CALL ->
                    PermissionDecision.Allowed("Allowed in Observer mode (read-only).")
                else ->
                    PermissionDecision.ApprovalRequired("Observer mode requires approval for '${proposal.action.name}'.")
            }

            AutonomyMode.BALANCED -> when (proposal.action) {
                ActionKind.TASK_CREATE,
                ActionKind.TASK_COMPLETE,
                ActionKind.MEMORY_SAVE,
                ActionKind.PROVIDER_CALL,
                ActionKind.SYSTEM_STATUS ->
                    PermissionDecision.Allowed("Safe local action allowed in Balanced mode.")
                else ->
                    PermissionDecision.ApprovalRequired("Balanced mode requires approval for '${proposal.action.name}'.")
            }

            AutonomyMode.AUTONOMOUS ->
                PermissionDecision.Allowed("Non-destructive local action allowed in Autonomous mode.")
        }
    }
}
