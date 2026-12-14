package com.virtusa.dispute.workflow.exception;

public final class WorkflowActionForbiddenException extends WorkflowException {

    public WorkflowActionForbiddenException() {
        super("The actor is not permitted to perform this workflow action.");
    }
}
