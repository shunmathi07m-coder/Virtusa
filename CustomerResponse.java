package com.virtusa.dispute.auth.dto;

public record CustomerResponse(
        Long id,
        String customerNumber,
        String fullName,
        String email) {}
