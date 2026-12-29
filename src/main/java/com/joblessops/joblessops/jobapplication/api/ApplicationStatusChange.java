package com.joblessops.joblessops.jobapplication.api;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public record ApplicationStatusChange(@NotBlank String statusCode, LocalDateTime changedAt, String notes) {
    public ApplicationStatusChange(String statusCode, LocalDateTime changedAt) {
        this(statusCode, changedAt, null);
    }
}
