package com.virtusa.dispute.workflow.exception;

public final class InvalidDisputeTransitionException extends WorkflowException {

    public InvalidDisputeTransitionException() {
        super("The requested dispute status transition is not allowed.");
    }
}
