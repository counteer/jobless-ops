import { Component, inject, input, signal } from '@angular/core';
import { JobApplicationApi } from '../job-application-api';
import { JobApplication } from '../job-application';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { catchError, finalize, of, switchMap } from 'rxjs';

@Component({
  imports: [],
  selector: 'app-job-application-list',
  styleUrl: './job-application-list.css',
  templateUrl: './job-application-list.html',
})
export class JobApplicationList {

constructor() {
  toObservable(this.jobPostingId)
    .pipe(
      switchMap(jobPostingId => {
        this.loading.set(true);
        this.errorMessage.set(null);
        this.applications.set([]);

        return this.jobApplicationApi
          .getApplicationsForPosting(jobPostingId)
          .pipe(
            catchError(error => {
              console.error('Failed to load applications:', error);
              this.errorMessage.set('Failed to load applications.');
              return of([] as JobApplication[]);
            }),
            finalize(() => {
              this.loading.set(false);
            })
          );
      }),
      takeUntilDestroyed()
    )
    .subscribe(applications => {
      this.applications.set(applications);
    });
}
  private jobApplicationApi = inject(JobApplicationApi);

  jobPostingId = input.required<string>();
  applications = signal<JobApplication[]>([]);
  loading = signal(false);
  errorMessage = signal<string | null>(null);
}
