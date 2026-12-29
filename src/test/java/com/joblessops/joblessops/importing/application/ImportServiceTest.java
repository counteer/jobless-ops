package com.joblessops.joblessops.importing.application;

import com.joblessops.joblessops.company.api.CompanyPersist;
import com.joblessops.joblessops.company.api.CompanyLookup;
import java.util.Optional;
import tools.jackson.databind.json.JsonMapper;
import com.joblessops.joblessops.company.api.dto.CompanyResponse;
import com.joblessops.joblessops.company.api.dto.CreateCompanyRequest;
import com.joblessops.joblessops.importing.api.ImportCompanyRequest;
import com.joblessops.joblessops.importing.api.ImportJobApplicationRequest;
import com.joblessops.joblessops.importing.api.ImportJobPostingRequest;
import com.joblessops.joblessops.importing.api.ImportRequest;
import com.joblessops.joblessops.jobapplication.api.ApplicationStatusChange;
import com.joblessops.joblessops.jobapplication.api.JobApplicationPersist;
import com.joblessops.joblessops.jobapplication.api.JobPostingPersist;
import com.joblessops.joblessops.jobapplication.domain.JobPosting;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.joblessops.joblessops.importing.api.exceptions.InvalidImportException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ImportServiceTest {

    @Mock
    CompanyPersist companyPersist;

    @Mock
    CompanyLookup companyLookup;

    @Mock
    JobPostingPersist jobPostingPersist;

    @Mock
    JobApplicationPersist jobApplicationPersist;

    @InjectMocks
    ImportService underTest;

    @Test
    void saveWithoutJobRequests() throws Exception {
        ImportCompanyRequest companyRequest = new ImportCompanyRequest("NAME", "WEBSITE", List.of());
        List<ImportCompanyRequest> companies = List.of(companyRequest);
        ImportRequest requestList = new ImportRequest(companies);
        underTest.importCompanies(requestList);
        verify(companyPersist).save(argThat(companyRequest1 ->
                companyRequest1.name().equals("NAME") &&
                        companyRequest1.website().equals("WEBSITE")));
        verifyNoInteractions(jobPostingPersist);
    }

    @Test
    void saveWithJobRequests() throws Exception {
        ImportJobPostingRequest jobPostingRequest = new ImportJobPostingRequest("TITLE", "URL", "DESCRIPTION");
        ImportCompanyRequest companyRequest = new ImportCompanyRequest("NAME", "WEBSITE", List.of(jobPostingRequest));
        List<ImportCompanyRequest> companies = List.of(companyRequest);
        ImportRequest requestList = new ImportRequest(companies);
        UUID companyId = UUID.randomUUID();
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(companyId, "NAME", "WEBSITE"));
        underTest.importCompanies(requestList);
        verify(companyPersist).save(argThat(companyRequest1 ->
                companyRequest1.name().equals("NAME") &&
                        companyRequest1.website().equals("WEBSITE")));
        verify(jobPostingPersist).save(argThat(jobPostingRequestArg ->
                jobPostingRequestArg.companyId().equals(companyId) &&
                        jobPostingRequestArg.description().equals("DESCRIPTION") &&
                        jobPostingRequestArg.title().equals("TITLE") &&
                        jobPostingRequestArg.url().equals("URL")));
    }

    @Test
    void saveWithMultiplJobRequests() throws Exception {
        ImportRequest requestList = getRequestList();
        UUID companyId = UUID.randomUUID();
        UUID companyId2 = UUID.randomUUID();
        when(companyPersist.save(any())).thenAnswer(invocation -> {
            CreateCompanyRequest request = invocation.getArgument(0);

            return switch (request.name()) {
                case "NAME" -> new CompanyResponse(
                        companyId,
                        request.name(),
                        request.website()
                );
                case "NAME2" -> new CompanyResponse(
                        companyId2,
                        request.name(),
                        request.website()
                );
                default -> throw new IllegalArgumentException(
                        "Unexpected company: " + request.name()
                );
            };
        });
        underTest.importCompanies(requestList);
        verify(companyPersist).save(argThat(company ->
                company.name().equals("NAME") &&
                        company.website().equals("WEBSITE")));

        verify(companyPersist).save(argThat(company ->
                company.name().equals("NAME2") &&
                        company.website().equals("WEBSITE2")));

        verify(jobPostingPersist).save(argThat(posting ->
                posting.companyId().equals(companyId) &&
                        posting.title().equals("TITLE") &&
                        posting.url().equals("URL") &&
                        posting.description().equals("DESCRIPTION")));

        verify(jobPostingPersist).save(argThat(posting ->
                posting.companyId().equals(companyId) &&
                        posting.title().equals("TITLE2") &&
                        posting.url().equals("URL2") &&
                        posting.description().equals("DESCRIPTION2")));


        verify(jobPostingPersist).save(argThat(posting ->
                posting.companyId().equals(companyId2) &&
                        posting.title().equals("TITLE4") &&
                        posting.url().equals("URL4") &&
                        posting.description().equals("DESCRIPTION4")));

        verify(jobPostingPersist).save(argThat(posting ->
                posting.companyId().equals(companyId2) &&
                        posting.title().equals("TITLE3") &&
                        posting.url().equals("URL3") &&
                        posting.description().equals("DESCRIPTION3")));


        verifyNoMoreInteractions(companyPersist, jobPostingPersist);

    }

    @Test
    void importsApplicationsForTheirSavedPostings() {
        var first = new JobPosting();
        var second = new JobPosting();
        var date = LocalDate.of(2026, 11, 17);
        var application = new ImportJobApplicationRequest("Follow up", date);
        var request = new ImportRequest(List.of(new ImportCompanyRequest("NAME", "WEBSITE", List.of(
                new ImportJobPostingRequest("First", null, null, List.of(application, application)),
                new ImportJobPostingRequest("Second", null, null, List.of(application))))));
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(UUID.randomUUID(), "NAME", "WEBSITE"));
        when(jobPostingPersist.save(any())).thenReturn(first, second);

        underTest.importCompanies(request);

        verify(jobApplicationPersist, times(2)).save(first, "Follow up", date, List.of());
        verify(jobApplicationPersist).save(second, "Follow up", date, List.of());
        verifyNoMoreInteractions(jobApplicationPersist);
    }

    @Test
    void acceptsPostingsWithoutApplications() {
        var posting = new ImportJobPostingRequest("Title", null, null, null);
        assertTrue(posting.jobApplications().isEmpty());
    }

    @Test
    void readsLegacyStatusHistoryWithUndatedEventsAndNotes() {
        var application = JsonMapper.builder().build().readValue("""
                {"appliedAt":null,"notes":"Application","statusHistory":[
                    {"statusCode":"APPLIED","changedAt":null},
                    {"statusCode":"REJECTED","changedAt":null,"notes":"Reply received"}]}
                """, ImportJobApplicationRequest.class);
        var posting = new JobPosting();
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(UUID.randomUUID(), "Name", null));
        when(jobPostingPersist.save(any())).thenReturn(posting);
        underTest.importCompanies(applicationRequest(application));
        verify(jobApplicationPersist).save(posting, "Application", null, List.of(
                new ApplicationStatusChange("APPLIED", null),
                new ApplicationStatusChange("REJECTED", null, "Reply received")));
    }

    @Test
    void importsStatusCodeWithoutInventingAnEventDate() {
        var date = LocalDate.of(2026, 11, 17);
        var application = new ImportJobApplicationRequest(null, date, "APPLIED", null);
        var posting = new JobPosting();
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(UUID.randomUUID(), "Name", null));
        when(jobPostingPersist.save(any())).thenReturn(posting);
        underTest.importCompanies(applicationRequest(application));
        verify(jobApplicationPersist).save(posting, null, date, List.of(
                new ApplicationStatusChange("APPLIED", null)));
    }

    @Test
    void passesThroughExplicitStatusHistory() {
        var date = LocalDate.of(2026, 11, 17);
        var history = List.of(new ApplicationStatusChange(
                "OFFER", date.atTime(14, 30)));
        var application = new ImportJobApplicationRequest("Notes", date, null, history);
        var posting = new JobPosting();
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(UUID.randomUUID(), "Name", null));
        when(jobPostingPersist.save(any())).thenReturn(posting);
        underTest.importCompanies(applicationRequest(application));
        verify(jobApplicationPersist).save(posting, "Notes", date, history);
    }

    @Test
    void rejectsAmbiguousStatusAndHistory() {
        var date = LocalDate.of(2026, 11, 17);
        var application = new ImportJobApplicationRequest(null, date, "APPLIED", List.of(
                new ApplicationStatusChange("OFFER", date.atStartOfDay())));
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(UUID.randomUUID(), "Name", null));
        assertThrows(InvalidImportException.class,
                () -> underTest.importCompanies(applicationRequest(application)));
        verifyNoInteractions(jobApplicationPersist);
    }

    @Test
    void reusesExistingCompanyIdForImportedPostings() {
        var existingId = UUID.randomUUID();
        when(companyLookup.findByName("Name")).thenReturn(Optional.of(
                new CompanyResponse(existingId, "Name", "https://existing.example")));
        var posting = new ImportJobPostingRequest("Title", null, null);
        var company = new ImportCompanyRequest("Name", "https://imported.example", List.of(posting));

        underTest.importCompanies(new ImportRequest(List.of(company, company)));

        verifyNoInteractions(companyPersist);
        verify(jobPostingPersist, times(2)).save(argThat(request -> request.companyId().equals(existingId)));
    }

    @Test
    void createsCompanyWhenNameDoesNotExist() {
        var newId = UUID.randomUUID();
        when(companyLookup.findByName("New Company")).thenReturn(Optional.empty());
        when(companyPersist.save(any())).thenReturn(new CompanyResponse(newId, "New Company", null));
        var company = new ImportCompanyRequest("New Company", null,
                List.of(new ImportJobPostingRequest("Title", null, null)));

        underTest.importCompanies(new ImportRequest(List.of(company)));

        verify(companyPersist).save(new CreateCompanyRequest("New Company", null));
        verify(jobPostingPersist).save(argThat(request -> request.companyId().equals(newId)));
    }

    private ImportRequest applicationRequest(ImportJobApplicationRequest application) {
        return new ImportRequest(List.of(new ImportCompanyRequest("Name", null,
                List.of(new ImportJobPostingRequest("Title", null, null, List.of(application))))));
    }

    private static @NonNull ImportRequest getRequestList() {
        ImportJobPostingRequest jobPostingRequest = new ImportJobPostingRequest("TITLE", "URL", "DESCRIPTION");
        ImportJobPostingRequest jobPostingRequest2 = new ImportJobPostingRequest("TITLE2", "URL2", "DESCRIPTION2");
        ImportJobPostingRequest jobPostingRequest3 = new ImportJobPostingRequest("TITLE3", "URL3", "DESCRIPTION3");
        ImportJobPostingRequest jobPostingRequest4 = new ImportJobPostingRequest("TITLE4", "URL4", "DESCRIPTION4");
        ImportCompanyRequest companyRequest = new ImportCompanyRequest("NAME", "WEBSITE", List.of(jobPostingRequest, jobPostingRequest2));
        ImportCompanyRequest companyRequest2 = new ImportCompanyRequest("NAME2", "WEBSITE2", List.of(jobPostingRequest3, jobPostingRequest4));
        List<ImportCompanyRequest> companies = List.of(companyRequest, companyRequest2);
        return new ImportRequest(companies);
    }
}
