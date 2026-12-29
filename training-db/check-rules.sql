USE maintenance_training;
-- Run after training.sql. These examples assume the original sample data.
SELECT t.staff_no, e.score, q.issue_date, q.expiry_date,
       CASE WHEN q.qual_id IS NULL THEN 'not issued' ELSE q.status END AS qualification_status
FROM enrolment e JOIN trainee t ON t.trainee_id = e.trainee_id
LEFT JOIN qualification_status q ON q.enrol_id = e.enrol_id
ORDER BY t.staff_no;

-- Each test below should return 1 (true). ROLLBACK restores the demo rows.
START TRANSACTION;
UPDATE enrolment SET score = 70 WHERE enrol_id = 2;
SELECT COUNT(*) = 1 AS exact_pass_mark_issues FROM qualification
WHERE enrol_id = 2 AND issue_date = '2026-05-10' AND expiry_date = '2028-05-10';
UPDATE enrolment SET attendance = 'absent' WHERE enrol_id = 2;
SELECT COUNT(*) = 0 AS absence_revokes FROM qualification WHERE enrol_id = 2;

UPDATE course SET validity_months = 0 WHERE course_id = 1;
UPDATE enrolment SET attendance = 'present' WHERE enrol_id = 2;
SELECT COUNT(*) = 1 AS valid_indefinitely FROM qualification_status
WHERE enrol_id = 2 AND expiry_date IS NULL AND status = 'valid';

-- Exercise the reporting boundaries using temporary expiry dates.
UPDATE qualification SET expiry_date = CURRENT_DATE + INTERVAL 60 DAY WHERE enrol_id = 1;
SELECT status = 'expiring soon' AS day_60_included FROM qualification_status WHERE enrol_id = 1;
UPDATE qualification SET expiry_date = CURRENT_DATE + INTERVAL 61 DAY WHERE enrol_id = 1;
SELECT status = 'valid' AS day_61_excluded FROM qualification_status WHERE enrol_id = 1;
UPDATE qualification SET expiry_date = CURRENT_DATE WHERE enrol_id = 1;
SELECT status = 'expiring soon' AS today_included FROM qualification_status WHERE enrol_id = 1;
UPDATE qualification SET expiry_date = CURRENT_DATE - INTERVAL 1 DAY WHERE enrol_id = 1;
SELECT status = 'expired' AS yesterday_expired FROM qualification_status WHERE enrol_id = 1;
ROLLBACK;
