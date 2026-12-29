package com.joblessops.joblessops.jobapplication.application;

import com.joblessops.joblessops.jobapplication.api.ApplicationStatusChange;
import com.joblessops.joblessops.jobapplication.api.JobApplicationPersist;
import com.joblessops.joblessops.jobapplication.api.dto.ApplicationStatusEventResponse;
import com.joblessops.joblessops.jobapplication.api.dto.CreateJobApplicationRequest;
import com.joblessops.joblessops.jobapplication.api.dto.CreateApplicationStatusEventRequest;
import com.joblessops.joblessops.jobapplication.api.dto.JobApplicationResponse;
import com.joblessops.joblessops.jobapplication.domain.ApplicationStatusEvent;
import com.joblessops.joblessops.jobapplication.domain.JobApplication;
import com.joblessops.joblessops.jobapplication.domain.JobPosting;
import com.joblessops.joblessops.jobapplication.exception.JobApplicationNotFoundException;
import com.joblessops.joblessops.jobapplication.exception.JobPostingNotFoundException;
import com.joblessops.joblessops.jobapplication.exception.UnknownApplicationStatusException;
import com.joblessops.joblessops.jobapplication.persistence.ApplicationStatusEventRepository;
import com.joblessops.joblessops.jobapplication.persistence.ApplicationStatusRepository;
import com.joblessops.joblessops.jobapplication.persistence.JobApplicationRepository;
import com.joblessops.joblessops.jobapplication.persistence.JobPostingRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobApplicationService implements JobApplicationPersist {
    private final JobApplicationRepository repository;

    private final ApplicationStatusRepository statusRepository;
    private final ApplicationStatusEventRepository eventRepository;

    private final JobPostingRepository postingRepository;

    public JobApplicationService(JobApplicationRepository repository,
                                 ApplicationStatusRepository statusRepository,
                                 ApplicationStatusEventRepository eventRepository,
                                 JobPostingRepository postingRepository) {
        this.repository = repository;
        this.postingRepository = postingRepository;
        this.statusRepository = statusRepository;
        this.eventRepository = eventRepository;
    }

    @Override
    @Transactional
    public JobApplication save(JobPosting jobPosting, String notes, LocalDate appliedAt,
                               List<ApplicationStatusChange> statusEvents) {
        JobApplication application = new JobApplication();
        application.setJobPosting(jobPosting);
        application.setNotes(notes);
        application.setAppliedAt(appliedAt);
        // Resolve all codes before writing any application or event records.
        var events = statusEvents.stream().map(change -> {
            var status = statusRepository.findByCode(change.statusCode()).orElseThrow(() ->
                    new UnknownApplicationStatusException(
                            "Unknown application status: " + change.statusCode()));
            var entry = new ApplicationStatusEvent();
            entry.setStatus(status);
            entry.setChangedAt(change.changedAt());
            entry.setNotes(change.notes());
            return entry;
        }).toList();
        var saved = repository.save(application);
        for (var entry : events) {
            entry.setJobApplication(saved);
            eventRepository.save(entry);
        }
        return saved;
    }

    @Transactional
    public JobApplicationResponse create(CreateJobApplicationRequest request) {
        var application = save(findPosting(request.jobPostingId()), request.notes(), request.appliedAt(),
                List.of(new ApplicationStatusChange("APPLIED",
                        request.appliedAt() == null ? null : request.appliedAt().atStartOfDay())));
        return response(application);
    }

    @Transactional(readOnly = true)
    public List<JobApplicationResponse> findAll() {
        return repository.findAll().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public JobApplicationResponse get(UUID id) { return response(findApplication(id)); }

    @Transactional(readOnly = true)
    public List<JobApplicationResponse> findByPosting(UUID id) {
        findPosting(id);
        return repository.findByJobPostingId(id).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationStatusEventResponse> events(UUID id) {
        findApplication(id);
        return eventRepository.findByJobApplicationIdOrderByChangedAtAscIdAsc(id).stream()
                .map(ApplicationStatusEventResponse::from).toList();
    }

    @Transactional
    public ApplicationStatusEventResponse appendEvent(UUID id, CreateApplicationStatusEventRequest request) {
        var application = findApplication(id);
        var status = statusRepository.findByCode(request.statusCode()).orElseThrow(() ->
                new UnknownApplicationStatusException("Unknown application status: " + request.statusCode()));
        var entry = new ApplicationStatusEvent();
        entry.setJobApplication(application);
        entry.setStatus(status);
        entry.setChangedAt(request.changedAt());
        entry.setNotes(request.notes());
        return ApplicationStatusEventResponse.from(eventRepository.save(entry));
    }

    private JobApplication findApplication(UUID id) {
        return repository.findById(id).orElseThrow(() ->
                new JobApplicationNotFoundException("Job application not found: " + id));
    }

    private JobPosting findPosting(UUID id) {
        return postingRepository.findById(id).orElseThrow(() ->
                new JobPostingNotFoundException("Job posting not found: " + id));
    }

    private JobApplicationResponse response(JobApplication application) {
        var events = eventRepository.findByJobApplicationIdOrderByChangedAtAscIdAsc(application.getId());
        String statusCode = currentStatus(events);
        return new JobApplicationResponse(application.getId(), application.getJobPosting().getId(),
                application.getNotes(), application.getAppliedAt(), statusCode);
    }

    private String currentStatus(List<ApplicationStatusEvent> events) {
        if (events.isEmpty() || events.stream().anyMatch(event -> event.getChangedAt() == null)) {
            return null;
        }
        var latest = events.getLast().getChangedAt();
        var codes = events.stream().filter(event -> latest.equals(event.getChangedAt()))
                .map(event -> event.getStatus().getCode()).distinct().toList();
        return codes.size() == 1 ? codes.getFirst() : null;
    }
}
