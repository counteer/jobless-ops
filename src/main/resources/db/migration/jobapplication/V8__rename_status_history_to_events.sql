-- ALTER TABLE RENAME preserves rows, foreign keys, and existing indexes.
ALTER TABLE application_status_history RENAME TO application_status_event;

ALTER TABLE application_status_event ADD COLUMN notes TEXT;

-- Earlier installations have NOT NULL date constraints; newer local schemas
-- may already allow NULL. DROP NOT NULL is safe for both schema variants.
ALTER TABLE application_status_event ALTER COLUMN changed_at DROP NOT NULL;
ALTER TABLE job_application ALTER COLUMN applied_at DROP NOT NULL;
