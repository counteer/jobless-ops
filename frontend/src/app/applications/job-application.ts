export interface JobApplication {
  id: string;
  jobPostingId: string;
  notes: string | null;
  appliedAt: string | null;
  statusCode: string;
}