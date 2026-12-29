package com.joblessops.joblessops.jobapplication.persistence;

import com.joblessops.joblessops.jobapplication.domain.ApplicationStatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.List;

public interface ApplicationStatusEventRepository extends JpaRepository<ApplicationStatusEvent, UUID> {
    List<ApplicationStatusEvent> findByJobApplicationIdOrderByChangedAtAscIdAsc(UUID jobApplicationId);
}
