package com.virtusa.dispute.workflow;

import com.virtusa.dispute.dto.DisputeRequest;

@FunctionalInterface
public interface TransactionEligibility {

    void validate(DisputeRequest request, WorkflowActor actor);
}
