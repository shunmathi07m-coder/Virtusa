package com.virtusa.dispute.workflow.exception;

public final class DuplicateOpenDisputeException extends WorkflowException {

    public DuplicateOpenDisputeException() {
        super("An open dispute already exists for the applicable duplicate criteria.");
    }
}
