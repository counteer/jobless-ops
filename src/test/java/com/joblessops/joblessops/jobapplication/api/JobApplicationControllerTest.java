package com.joblessops.joblessops.jobapplication.api;

import com.joblessops.joblessops.jobapplication.api.dto.JobApplicationResponse;
import com.joblessops.joblessops.jobapplication.api.dto.ApplicationStatusEventResponse;
import com.joblessops.joblessops.jobapplication.api.dto.CreateApplicationStatusEventRequest;
import com.joblessops.joblessops.jobapplication.application.JobApplicationService;
import com.joblessops.joblessops.jobapplication.exception.JobApplicationNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(JobApplicationController.class)
class JobApplicationControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean JobApplicationService service;

    @Test
    void createsApplication() throws Exception {
        var id = UUID.randomUUID();
        var postingId = UUID.randomUUID();
        var date = LocalDate.of(2026, 11, 17);
        when(service.create(any())).thenReturn(new JobApplicationResponse(id, postingId, "Notes", date, "APPLIED"));
        mvc.perform(post("/api/job-applications").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"jobPostingId":"%s","notes":"Notes","appliedAt":"2026-11-17"}
                        """.formatted(postingId)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.statusCode").value("APPLIED"))
                .andExpect(jsonPath("$.jobPostingId").value(postingId.toString()));
    }

    @Test
    void rejectsMissingApplicationFields() throws Exception {
        mvc.perform(post("/api/job-applications").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void missingApplicationReturnsProblemDetail() throws Exception {
        var id = UUID.randomUUID();
        when(service.get(id)).thenThrow(new JobApplicationNotFoundException("Application missing"));
        mvc.perform(get("/api/job-applications/{id}", id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Application missing"));
    }

    @Test
    void appendsStatusEvent() throws Exception {
        var id = UUID.randomUUID();
        var time = LocalDate.of(2026, 11, 17).atTime(14, 30);
        var request = new CreateApplicationStatusEventRequest("OFFER", time, "Offer received");
        var eventId = UUID.randomUUID();
        when(service.appendEvent(id, request)).thenReturn(
                new ApplicationStatusEventResponse(eventId, "OFFER", time, "Offer received"));
        mvc.perform(post("/api/job-applications/{id}/status-events", id).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"statusCode":"OFFER","changedAt":"2026-11-17T14:30:00","notes":"Offer received"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(eventId.toString()))
                .andExpect(jsonPath("$.statusCode").value("OFFER"))
                .andExpect(jsonPath("$.notes").value("Offer received"));
        verify(service).appendEvent(id, request);
    }
}
