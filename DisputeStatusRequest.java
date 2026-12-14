package com.virtusa.dispute.dto;

import com.virtusa.dispute.entity.DisputeStatus;
import jakarta.validation.constraints.NotNull;

public record DisputeStatusRequest(@NotNull DisputeStatus status) {
}
