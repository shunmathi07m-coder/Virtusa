package com.virtusa.dispute.workflow.exception;

public final class TransactionNotEligibleException extends WorkflowException {

    public TransactionNotEligibleException() {
        super("The transaction is not eligible for this dispute action.");
    }
}
