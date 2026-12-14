package com.virtusa.dispute.workflow;

import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.entity.DisputeStatus;

public interface DisputeStatusHistory {

    void recordCreated(Dispute dispute, WorkflowActor actor);

    void recordStatusChange(
            Dispute dispute,
            DisputeStatus previousStatus,
            DisputeStatus newStatus,
            WorkflowActor actor);
}
