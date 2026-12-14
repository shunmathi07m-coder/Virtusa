package com.virtusa.dispute.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DisputeRequest(
        @NotBlank @Size(max = 64) String referenceNo,
        @Size(max = 255) String customerName,
        @NotBlank @Size(max = 128) String transactionId,
        @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 2000) String reason) {
}
