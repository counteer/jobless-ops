INSERT INTO application_status (id, code, display_name, active)
VALUES
    (gen_random_uuid(), 'INTERVIEW_INVITED', 'Interview Invited', TRUE),
    (gen_random_uuid(), 'INTERVIEW_SCHEDULED', 'Interview Scheduled', TRUE),
    (gen_random_uuid(), 'INTERVIEW_COMPLETED', 'Interview Completed', TRUE),
    (gen_random_uuid(), 'RECRUITER_SCREEN_COMPLETED', 'Recruiter Screen Completed', TRUE),
    (gen_random_uuid(), 'ASSESSMENT_COMPLETED', 'Assessment Completed', TRUE),
    (gen_random_uuid(), 'TAKE_HOME_COMPLETED', 'Take-home Completed', TRUE),
    (gen_random_uuid(), 'AWAITING_CLIENT_REVIEW', 'Awaiting Client Review', TRUE),
    (gen_random_uuid(), 'POSITION_FILLED', 'Position Filled', TRUE),
    (gen_random_uuid(), 'POSITION_CLOSED', 'Position Closed', TRUE);