package com.virtusa.dispute.workflow;

import com.virtusa.dispute.entity.DisputeStatus;

@FunctionalInterface
public interface DisputeTransitionPolicy {

    void validateTransition(
            DisputeStatus currentStatus,
            DisputeStatus requestedStatus,
            WorkflowActor actor);
}
