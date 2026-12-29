Job application API
===================

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/job-applications` | Create an application with initial `APPLIED` status |
| GET | `/api/job-applications` | List applications |
| GET | `/api/job-applications/{id}` | Get an application, including current `statusCode` |
| GET | `/api/job-postings/{id}/job-applications` | List applications for a posting |
| GET | `/api/job-applications/{id}/status-events` | List events by date, undated last, then by UUID within each date/time |
| POST | `/api/job-applications/{id}/status-events` | Append an event |
| GET | `/api/application-statuses` | List the status catalogue, including inactive statuses |
| GET | `/api/application-statuses/{code}` | Get a status by its exact code |

Create an application:

```json
{
  "jobPostingId": "5bc0962c-0a19-4f22-8340-6d1b823a7aca",
  "notes": "Applied through company website",
  "appliedAt": "2026-11-17"
}
```

The posting must exist. Only `jobPostingId` is required. Creation
returns HTTP 201 with the application ID, posting ID, notes, application date,
and current status code. The initial APPLIED timestamp is midnight on `appliedAt` when supplied, otherwise null.

Append a status change:

```json
{
  "statusCode": "HR_SCREENING",
  "changedAt": "2026-11-18T14:30:00"
}
```

The status code must exist. Both `changedAt` and event-specific `notes` may be null.
HTTP 201 returns `id`, `statusCode`, `changedAt`, and `notes`. The current status
comes from the latest timestamp. It is null for an empty timeline, an undated event,
or conflicting codes at the latest timestamp. UUID ordering only stabilizes display.

Missing applications or postings return HTTP 404. Unknown status codes and invalid
request fields return HTTP 400. Errors from the application exception handler use
`ProblemDetail` responses.

The catalogue endpoints are read-only; this API does not add or delete status
definitions. Existing generated Spring Data REST endpoints remain available.
