import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { JobApplication } from './job-application';

@Injectable({
  providedIn: 'root'
})
export class JobApplicationApi {
  private http = inject(HttpClient);

  getApplicationsForPosting(jobPostingId: string): Observable<JobApplication[]> {
    return this.http.get<JobApplication[]>(
      `/api/job-postings/${jobPostingId}/job-applications`
    );
  }
}