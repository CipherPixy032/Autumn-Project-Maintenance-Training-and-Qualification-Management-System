-- Run on a new database with a SQL client that understands DELIMITER.
-- The first statement intentionally fails if this database already exists.
CREATE DATABASE maintenance_training CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE maintenance_training;

CREATE TABLE `user` (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role ENUM('admin','instructor') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE trainee (
    trainee_id INT PRIMARY KEY AUTO_INCREMENT,
    staff_no VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    department VARCHAR(60) NOT NULL,
    position VARCHAR(60),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (TRIM(staff_no) <> '' AND TRIM(full_name) <> '' AND TRIM(department) <> '')
) ENGINE=InnoDB;

CREATE TABLE course (
    course_id INT PRIMARY KEY AUTO_INCREMENT,
    course_code VARCHAR(20) NOT NULL UNIQUE,
    course_title VARCHAR(150) NOT NULL,
    course_type VARCHAR(40),
    duration_hours INT NOT NULL CHECK (duration_hours > 0),
    validity_months INT NOT NULL CHECK (validity_months >= 0),
    licence_category VARCHAR(20),
    pass_mark DECIMAL(5,2) NOT NULL DEFAULT 70 CHECK (pass_mark BETWEEN 0 AND 100),
    CHECK (TRIM(course_code) <> '' AND TRIM(course_title) <> '')
) ENGINE=InnoDB;

CREATE TABLE `class` (
    class_id INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    class_no VARCHAR(20) NOT NULL UNIQUE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    instructor_id INT NOT NULL,
    location VARCHAR(100),
    capacity INT NOT NULL,
    -- Maintained by enrolment triggers. The application only sets capacity.
    enrolled_count INT NOT NULL DEFAULT 0,
    CHECK (end_date >= start_date AND TRIM(class_no) <> ''),
    CHECK (enrolled_count BETWEEN 0 AND capacity),
    FOREIGN KEY (course_id) REFERENCES course(course_id),
    FOREIGN KEY (instructor_id) REFERENCES `user`(user_id)
) ENGINE=InnoDB;

CREATE TABLE enrolment (
    enrol_id INT PRIMARY KEY AUTO_INCREMENT,
    class_id INT NOT NULL,
    trainee_id INT NOT NULL,
    attendance ENUM('pending','present','absent') NOT NULL DEFAULT 'pending',
    score DECIMAL(5,2) CHECK (score BETWEEN 0 AND 100),
    completion_date DATE,
    UNIQUE (class_id, trainee_id),
    FOREIGN KEY (class_id) REFERENCES `class`(class_id),
    FOREIGN KEY (trainee_id) REFERENCES trainee(trainee_id)
) ENGINE=InnoDB;

CREATE TABLE qualification (
    qual_id INT PRIMARY KEY AUTO_INCREMENT,
    enrol_id INT NOT NULL UNIQUE,
    trainee_id INT NOT NULL,
    course_id INT NOT NULL,
    issue_date DATE NOT NULL,
    expiry_date DATE,
    INDEX (expiry_date),
    FOREIGN KEY (enrol_id) REFERENCES enrolment(enrol_id) ON DELETE CASCADE,
    FOREIGN KEY (trainee_id) REFERENCES trainee(trainee_id),
    FOREIGN KEY (course_id) REFERENCES course(course_id)
) ENGINE=InnoDB;

CREATE TABLE material (
    material_id INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    chapter_title VARCHAR(200) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    FOREIGN KEY (course_id) REFERENCES course(course_id)
) ENGINE=InnoDB;

CREATE TABLE question (
    question_id INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    type ENUM('single_choice','short_answer') NOT NULL,
    question TEXT NOT NULL,
    options JSON NOT NULL,
    answer TEXT NOT NULL,
    explanation TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES course(course_id)
) ENGINE=InnoDB;

CREATE TABLE assistant_log (
    log_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    course_id INT NOT NULL,
    prompt_tokens INT,
    answer MEDIUMTEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    error_text TEXT,
    FOREIGN KEY (user_id) REFERENCES `user`(user_id),
    FOREIGN KEY (course_id) REFERENCES course(course_id)
) ENGINE=InnoDB;

DELIMITER $$
CREATE TRIGGER reserve_seat BEFORE INSERT ON enrolment FOR EACH ROW
BEGIN
    UPDATE `class` SET enrolled_count = enrolled_count + 1
    WHERE class_id = NEW.class_id AND enrolled_count < capacity;
    IF ROW_COUNT() = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Class is full or does not exist';
    END IF;
END$$

CREATE TRIGGER keep_enrolment_identity BEFORE UPDATE ON enrolment FOR EACH ROW
BEGIN
    IF OLD.class_id <> NEW.class_id OR OLD.trainee_id <> NEW.trainee_id THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Create a separate enrolment for a different class or trainee';
    END IF;
END$$

CREATE TRIGGER release_seat AFTER DELETE ON enrolment FOR EACH ROW
BEGIN
    UPDATE `class` SET enrolled_count = enrolled_count - 1 WHERE class_id = OLD.class_id;
END$$

CREATE PROCEDURE sync_qualification(
    IN record_id INT, IN learner_id INT, IN session_id INT,
    IN attendance_value VARCHAR(10), IN result_score DECIMAL(5,2), IN completed DATE
)
BEGIN
    DECLARE course_key INT;
    DECLARE threshold_score DECIMAL(5,2);
    DECLARE months_valid INT;
    DECLARE expires DATE;
    SELECT c.course_id, c.pass_mark, c.validity_months INTO course_key, threshold_score, months_valid
    FROM course c JOIN `class` cl ON cl.course_id = c.course_id WHERE cl.class_id = session_id;

    IF attendance_value = 'present' AND result_score >= threshold_score AND completed IS NOT NULL THEN
        SET expires = IF(months_valid = 0, NULL, DATE_ADD(completed, INTERVAL months_valid MONTH));
        INSERT INTO qualification (enrol_id, trainee_id, course_id, issue_date, expiry_date)
        VALUES (record_id, learner_id, course_key, completed, expires)
        ON DUPLICATE KEY UPDATE issue_date = completed, expiry_date = expires, course_id = course_key;
    ELSE
        DELETE FROM qualification WHERE enrol_id = record_id;
    END IF;
END$$

CREATE TRIGGER issue_after_insert AFTER INSERT ON enrolment FOR EACH ROW
BEGIN
    CALL sync_qualification(NEW.enrol_id, NEW.trainee_id, NEW.class_id, NEW.attendance, NEW.score, NEW.completion_date);
END$$

CREATE TRIGGER issue_after_edit AFTER UPDATE ON enrolment FOR EACH ROW
BEGIN
    IF NOT (OLD.score <=> NEW.score AND OLD.attendance <=> NEW.attendance
            AND OLD.completion_date <=> NEW.completion_date) THEN
        CALL sync_qualification(NEW.enrol_id, NEW.trainee_id, NEW.class_id, NEW.attendance, NEW.score, NEW.completion_date);
    END IF;
END$$
DELIMITER ;

CREATE VIEW qualification_status AS
SELECT q.*, CASE
    WHEN expiry_date < CURRENT_DATE THEN 'expired'
    WHEN expiry_date <= DATE_ADD(CURRENT_DATE, INTERVAL 60 DAY) THEN 'expiring soon'
    ELSE 'valid'
END AS status
FROM qualification q;

START TRANSACTION;
-- Local demonstration accounts, with salted PBKDF2-SHA256 hashes.
INSERT INTO `user` (username, password_hash, full_name, role)
VALUES ('demo_instructor', 'pbkdf2-sha256:600000:M4ekpHXbYyl3kGPY5eTuEg==:BCHKIyJXDxRNg0AsU1YbnbFFtXtSMhCDHkLQMhwbsH8=', 'Demo Instructor', 'instructor'),
       ('demo_admin', 'pbkdf2-sha256:600000:ndjiFX+lDCQBMl5EyPT7gg==:vEFuxjxpckeZgbS3VgQjZH8YteGdxSNHlpZDLj/y8fU=', 'Demo Administrator', 'admin');
INSERT INTO course (course_code, course_title, course_type, duration_hours, validity_months)
VALUES ('HF-01', 'Human Factors Recurrent', 'Recurrent', 8, 24);
INSERT INTO `class` (course_id, class_no, start_date, end_date, instructor_id, location, capacity)
VALUES (1, 'HF-01-2026-1', '2026-05-08', '2026-05-09', 1, 'Room A', 2);
INSERT INTO trainee (staff_no, full_name, department) VALUES
    ('2023015', 'Lin Chen', 'Line Maintenance'),
    ('2023021', 'Mei Zhang', 'Base Maintenance');
INSERT INTO enrolment (class_id, trainee_id, attendance, score, completion_date) VALUES
    (1, 1, 'present', 82, '2026-05-10'),
    (1, 2, 'present', 64, '2026-05-10');
COMMIT;
