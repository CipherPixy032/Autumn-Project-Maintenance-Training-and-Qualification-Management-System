USE maintenance_training;
START TRANSACTION;
UPDATE `user` SET password_hash = 'pbkdf2-sha256:600000:M4ekpHXbYyl3kGPY5eTuEg==:BCHKIyJXDxRNg0AsU1YbnbFFtXtSMhCDHkLQMhwbsH8='
WHERE username = 'demo_instructor' AND role = 'instructor' AND password_hash = '!disabled';
INSERT INTO `user` (username, password_hash, full_name, role)
SELECT 'demo_admin', 'pbkdf2-sha256:600000:ndjiFX+lDCQBMl5EyPT7gg==:vEFuxjxpckeZgbS3VgQjZH8YteGdxSNHlpZDLj/y8fU=', 'Demo Administrator', 'admin'
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE username = 'demo_admin');
COMMIT;
