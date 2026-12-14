package com.virtusa.dispute.exception;

public class DuplicateReferenceException extends RuntimeException {

    public DuplicateReferenceException() {
        super("A dispute with this reference number already exists.");
    }
}
