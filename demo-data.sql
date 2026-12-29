-- Run after training.sql in maintenance_training. Adds fictional demonstration data.
USE maintenance_training;
START TRANSACTION;
SET @instructor=(SELECT user_id FROM `user` WHERE username='demo_instructor' AND role='instructor');
INSERT INTO course (course_code,course_title,course_type,duration_hours,validity_months,pass_mark)
SELECT 'DR-01','Document Revision Control','Recurrent',8,12,70 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM course WHERE course_code='DR-01');
INSERT INTO course (course_code,course_title,course_type,duration_hours,validity_months,pass_mark)
SELECT 'SH-01','Shift Handover','Recurrent',8,12,70 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM course WHERE course_code='SH-01');
INSERT INTO course (course_code,course_title,course_type,duration_hours,validity_months,pass_mark)
SELECT 'TR-01','Training Records','Recurrent',8,0,70 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM course WHERE course_code='TR-01');
INSERT INTO course (course_code,course_title,course_type,duration_hours,validity_months,pass_mark)
SELECT 'QA-01','Quality Reporting','Recurrent',8,12,70 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM course WHERE course_code='QA-01');
INSERT INTO course (course_code,course_title,course_type,duration_hours,validity_months,pass_mark)
SELECT 'TC-01','Tool Control Awareness','Recurrent',8,12,70 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM course WHERE course_code='TC-01');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-101','Amira Yusuf','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-101');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-102','Chen Rui','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-102');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-103','Dara Lim','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-103');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-104','Felix Wong','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-104');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-105','Hana Park','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-105');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-106','Iris Tan','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-106');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-107','Jaya Putra','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-108','Kai Wu','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-108');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-109','Lea Santos','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-109');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-110','Maya Noor','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-110');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-111','Nico Reyes','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-111');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-112','Omar Ali','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-112');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-113','Pia Choi','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-113');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-114','Ravi Das','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-114');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-115','Sara Liu','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-115');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-116','Theo Lee','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-116');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-117','Uma Shah','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-117');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-118','Vera Lin','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-118');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-119','Wei Sun','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-119');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-120','Yuna Kim','Quality Assurance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-120');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-121','Zara Malik','Base Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-121');
INSERT INTO trainee (staff_no,full_name,department,position)
SELECT 'DEMO-122','Arif Sari','Line Maintenance','Technician' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM trainee WHERE staff_no='DEMO-122');
SET @course=(SELECT course_id FROM course WHERE course_code='DR-01');
SET @finished=DATE_ADD(DATE_SUB(CURRENT_DATE,INTERVAL 12 MONTH), INTERVAL -9 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-DR-01-A',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',8 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-DR-01-A');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-DR-01-A');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-101');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-102');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-103');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-104');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-105');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-106');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-108');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='SH-01');
SET @finished=DATE_ADD(DATE_SUB(CURRENT_DATE,INTERVAL 12 MONTH), INTERVAL 17 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-SH-01-A',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-SH-01-A');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-SH-01-A');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-104');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-105');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-106');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-108');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-109');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-110');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-111');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='TR-01');
SET @finished=DATE_ADD(DATE_SUB(CURRENT_DATE,INTERVAL 12 MONTH), INTERVAL 0 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-TR-01-A',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-TR-01-A');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-TR-01-A');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-108');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-109');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-110');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-111');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-112');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-113');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-114');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='QA-01');
SET @finished=DATE_ADD(DATE_SUB(CURRENT_DATE,INTERVAL 12 MONTH), INTERVAL 45 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-QA-01-A',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-QA-01-A');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-QA-01-A');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-110');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-111');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-112');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-113');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-114');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-115');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-116');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-117');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='TC-01');
SET @finished=DATE_ADD(DATE_SUB(CURRENT_DATE,INTERVAL 12 MONTH), INTERVAL 80 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-TC-01-A',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-TC-01-A');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-TC-01-A');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-113');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-114');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-115');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-116');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-117');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-118');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-119');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-120');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='DR-01');
SET @finished=DATE_SUB(CURRENT_DATE,INTERVAL 0 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-DR-01-B',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-DR-01-B');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-DR-01-B');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-116');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-117');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-118');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-119');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-120');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-121');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-122');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-101');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='SH-01');
SET @finished=DATE_SUB(CURRENT_DATE,INTERVAL 1 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-SH-01-B',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-SH-01-B');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-SH-01-B');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-119');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-120');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-121');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-122');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-101');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-102');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-103');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-104');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='TR-01');
SET @finished=DATE_SUB(CURRENT_DATE,INTERVAL 2 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-TR-01-B',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-TR-01-B');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-TR-01-B');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-122');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-101');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-102');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-103');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-104');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-105');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-106');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='QA-01');
SET @finished=DATE_SUB(CURRENT_DATE,INTERVAL 3 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-QA-01-B',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-QA-01-B');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-QA-01-B');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-103');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-104');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-105');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-106');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-108');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-109');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-110');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='TC-01');
SET @finished=DATE_SUB(CURRENT_DATE,INTERVAL 4 DAY);
INSERT INTO `class` (course_id,class_no,start_date,end_date,instructor_id,location,capacity)
SELECT @course,'DEMO-TC-01-B',DATE_SUB(@finished,INTERVAL 1 DAY),@finished,@instructor,'Training Centre',10 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `class` WHERE class_no='DEMO-TC-01-B');
SET @class=(SELECT class_id FROM `class` WHERE class_no='DEMO-TC-01-B');
SET @date=(SELECT end_date FROM `class` WHERE class_id=@class);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-106');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',70,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-107');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',74,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-108');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',78,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-109');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',82,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-110');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',86,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-111');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'present',65,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-112');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'absent',NULL,@date FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @person=(SELECT trainee_id FROM trainee WHERE staff_no='DEMO-113');
INSERT INTO enrolment (class_id,trainee_id,attendance,score,completion_date)
SELECT @class,@person,'pending',NULL,NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM enrolment WHERE class_id=@class AND trainee_id=@person);
SET @course=(SELECT course_id FROM course WHERE course_code='DR-01');
INSERT INTO material (course_id,chapter_title,content)
SELECT @course,'Revision checks','Revision identifiers distinguish successive issues of a document. The document register records the owner, publication date and approval status. Superseded copies are archived separately. The instructor logs the revision used in each class.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM material WHERE course_id=@course AND chapter_title='Revision checks');
INSERT INTO question (course_id,type,question,options,answer,explanation)
SELECT @course,'short_answer','According to the chapter on revision checks, what does the first statement establish?',JSON_ARRAY(),'Revision identifiers distinguish successive issues of a document.','Revision identifiers distinguish successive issues of a document.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id=@course AND question='According to the chapter on revision checks, what does the first statement establish?');
SET @course=(SELECT course_id FROM course WHERE course_code='SH-01');
INSERT INTO material (course_id,chapter_title,content)
SELECT @course,'Written handovers','A handover entry identifies open work, its owner and the next review time. The incoming team reads the entry and confirms its understanding. A signed acknowledgement records the transfer.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM material WHERE course_id=@course AND chapter_title='Written handovers');
INSERT INTO question (course_id,type,question,options,answer,explanation)
SELECT @course,'short_answer','According to the chapter on written handovers, what does the first statement establish?',JSON_ARRAY(),'A handover entry identifies open work, its owner and the next review time.','A handover entry identifies open work, its owner and the next review time.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id=@course AND question='According to the chapter on written handovers, what does the first statement establish?');
SET @course=(SELECT course_id FROM course WHERE course_code='TR-01');
INSERT INTO material (course_id,chapter_title,content)
SELECT @course,'Completion evidence','A training record ties a staff number to a scheduled class. Attendance, score and completion date form the evidence for a qualification. The instructor reviews discrepancies before the administrator finalises the result.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM material WHERE course_id=@course AND chapter_title='Completion evidence');
INSERT INTO question (course_id,type,question,options,answer,explanation)
SELECT @course,'short_answer','According to the chapter on completion evidence, what does the first statement establish?',JSON_ARRAY(),'A training record ties a staff number to a scheduled class.','A training record ties a staff number to a scheduled class.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id=@course AND question='According to the chapter on completion evidence, what does the first statement establish?');
SET @course=(SELECT course_id FROM course WHERE course_code='QA-01');
INSERT INTO material (course_id,chapter_title,content)
SELECT @course,'Reviewing findings','A finding records the observation, evidence and responsible reviewer. The reviewer assigns an action owner and a due date. Closure requires evidence that the agreed action was completed.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM material WHERE course_id=@course AND chapter_title='Reviewing findings');
INSERT INTO question (course_id,type,question,options,answer,explanation)
SELECT @course,'short_answer','According to the chapter on reviewing findings, what does the first statement establish?',JSON_ARRAY(),'A finding records the observation, evidence and responsible reviewer.','A finding records the observation, evidence and responsible reviewer.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id=@course AND question='According to the chapter on reviewing findings, what does the first statement establish?');
SET @course=(SELECT course_id FROM course WHERE course_code='TC-01');
INSERT INTO material (course_id,chapter_title,content)
SELECT @course,'Inventory records','The inventory identifies each item by a unique number. A checkout entry records the borrower and return time. Discrepancies are recorded for review by the designated supervisor.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM material WHERE course_id=@course AND chapter_title='Inventory records');
INSERT INTO question (course_id,type,question,options,answer,explanation)
SELECT @course,'short_answer','According to the chapter on inventory records, what does the first statement establish?',JSON_ARRAY(),'The inventory identifies each item by a unique number.','The inventory identifies each item by a unique number.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id=@course AND question='According to the chapter on inventory records, what does the first statement establish?');
SET @course=(SELECT course_id FROM course WHERE course_code='HF-01');
INSERT INTO material (course_id,chapter_title,content)
SELECT @course,'Communication and feedback','Closed-loop communication uses a message, a readback and confirmation. The receiver restates the message in their own words. The sender checks the readback and corrects misunderstandings. A handover note records unresolved items and the person responsible for follow-up.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM material WHERE course_id=@course AND chapter_title='Communication and feedback');
INSERT INTO question (course_id,type,question,options,answer,explanation)
SELECT @course,'short_answer','According to the chapter on communication and feedback, what does the first statement establish?',JSON_ARRAY(),'Closed-loop communication uses a message, a readback and confirmation.','Closed-loop communication uses a message, a readback and confirmation.' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM question WHERE course_id=@course AND question='According to the chapter on communication and feedback, what does the first statement establish?');
COMMIT;
