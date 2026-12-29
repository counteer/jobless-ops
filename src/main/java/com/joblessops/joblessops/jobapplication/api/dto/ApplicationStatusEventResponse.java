package com.joblessops.joblessops.jobapplication.api.dto;

import com.joblessops.joblessops.jobapplication.domain.ApplicationStatusEvent;
import java.time.LocalDateTime;
import java.util.UUID;

public record ApplicationStatusEventResponse(UUID id, String statusCode, LocalDateTime changedAt, String notes) {
    public static ApplicationStatusEventResponse from(ApplicationStatusEvent event) {
        return new ApplicationStatusEventResponse(event.getId(), event.getStatus().getCode(),
                event.getChangedAt(), event.getNotes());
    }
}
