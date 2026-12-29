package com.joblessops.joblessops.jobapplication.api.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record CreateApplicationStatusEventRequest(@NotBlank String statusCode,
                                                 LocalDateTime changedAt, String notes) {}
