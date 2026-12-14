package com.virtusa.dispute.exception;

public class DisputeNotFoundException extends RuntimeException {

    public DisputeNotFoundException(String identifier) {
        super("Dispute not found: " + identifier);
    }
}
