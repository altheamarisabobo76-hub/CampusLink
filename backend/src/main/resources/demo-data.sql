-- CampusLink demo data (DML only)
-- Loaded automatically on first start when CAMPUSLINK_DEMO_SEED=true and the users table is empty.
-- Roles and system settings are seeded by the application (DataInitializer).

-- users
INSERT INTO users (id, username, email, password_hash, full_name, phone, status, role_id, failed_login_attempts, created_at, updated_at) VALUES
(1,  'sysadmin01',   'sysadmin@campuslink.edu',   '$2a$10$M8UeHW..ztVKszefzLQDMeK2AGpyU2.lNC2bhb6HACTIUzEPHCltK', 'Maria Santos',      '0917-100-0001', 'ACTIVE', 4, 0, '2026-08-01 08:00:00', '2026-08-01 08:00:00'),
(2,  'admin01',      'admin@campuslink.edu',      '$2a$10$tSKTECPaCC8T19cuMle8.O6eqbk11JOVxGdf18alxQg3hMI81ZzSi', 'Elena Cruz',        '0917-100-0002', 'ACTIVE', 3, 0, '2026-08-01 08:05:00', '2026-08-01 08:05:00'),
(3,  'admin02',      'registrar@campuslink.edu',  '$2a$10$tSKTECPaCC8T19cuMle8.O6eqbk11JOVxGdf18alxQg3hMI81ZzSi', 'Mark Villanueva',   '0917-100-0003', 'ACTIVE', 3, 0, '2026-08-01 08:06:00', '2026-08-01 08:06:00'),
(4,  'instructor01', 'andrea.lim@campuslink.edu', '$2a$10$ZsW2eqpnSJ8A0sFsV95dUuP1QtIDAsWjzpsHj86O2qTN.3bOnvjGG', 'Andrea Lim',        '0917-200-0001', 'ACTIVE', 2, 0, '2026-08-01 08:10:00', '2026-08-01 08:10:00'),
(5,  'instructor02', 'daniel.reyes@campuslink.edu','$2a$10$ZsW2eqpnSJ8A0sFsV95dUuP1QtIDAsWjzpsHj86O2qTN.3bOnvjGG', 'Daniel Reyes',      '0917-200-0002', 'ACTIVE', 2, 0, '2026-08-01 08:11:00', '2026-08-01 08:11:00'),
(6,  'instructor03', 'grace.tan@campuslink.edu',  '$2a$10$ZsW2eqpnSJ8A0sFsV95dUuP1QtIDAsWjzpsHj86O2qTN.3bOnvjGG', 'Grace Tan',         '0917-200-0003', 'ACTIVE', 2, 0, '2026-08-01 08:12:00', '2026-08-01 08:12:00'),
(7,  'instructor04', 'miguel.flores@campuslink.edu','$2a$10$ZsW2eqpnSJ8A0sFsV95dUuP1QtIDAsWjzpsHj86O2qTN.3bOnvjGG','Miguel Flores',     '0917-200-0004', 'ACTIVE', 2, 0, '2026-08-01 08:13:00', '2026-08-01 08:13:00'),
(8,  'student01',    'juan.delacruz@campuslink.edu','$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa','Juan Dela Cruz',    '0917-300-0001', 'ACTIVE', 1, 0, '2026-08-02 09:00:00', '2026-08-02 09:00:00'),
(9,  'student02',    'ana.garcia@campuslink.edu', '$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa', 'Ana Garcia',        '0917-300-0002', 'ACTIVE', 1, 0, '2026-08-02 09:01:00', '2026-08-02 09:01:00'),
(10, 'student03',    'liam.mendoza@campuslink.edu','$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa','Liam Mendoza',      '0917-300-0003', 'ACTIVE', 1, 0, '2026-08-02 09:02:00', '2026-08-02 09:02:00'),
(11, 'student04',    'sofia.ramos@campuslink.edu', '$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa', 'Sofia Ramos',       '0917-300-0004', 'ACTIVE', 1, 0, '2026-08-02 09:03:00', '2026-08-02 09:03:00'),
(12, 'student05',    'noah.bautista@campuslink.edu','$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa','Noah Bautista',     '0917-300-0005', 'ACTIVE', 1, 0, '2026-08-02 09:04:00', '2026-08-02 09:04:00'),
(13, 'student06',    'isabella.aquino@campuslink.edu','$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa','Isabella Aquino', '0917-300-0006', 'ACTIVE', 1, 0, '2026-08-02 09:05:00', '2026-08-02 09:05:00'),
(14, 'student07',    'ethan.navarro@campuslink.edu','$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa','Ethan Navarro',     '0917-300-0007', 'ACTIVE', 1, 0, '2026-08-02 09:06:00', '2026-08-02 09:06:00'),
(15, 'student08',    'mia.villanueva@campuslink.edu','$2a$10$6Truq4PXwqCkbzPZPF7h7.BphTgXZzKBumSdSfh04H8sz6HmMRzpa','Mia Villanueva',  '0917-300-0008', 'ACTIVE', 1, 0, '2026-08-02 09:07:00', '2026-08-02 09:07:00');

-- students
INSERT INTO students (id, student_number, user_id, program, year_level, section, enrollment_status, date_of_birth, gender, address, guardian_name, guardian_phone, created_at, updated_at) VALUES
(1, '2023-0001', 8,  'BS Information Technology', 3, 'BSIT-3A', 'ENROLLED', '2004-02-14', 'Male',   '12 Mabini Street, Campus City',    'Rosa Dela Cruz',   '0918-400-0001', '2026-08-02 09:10:00', '2026-08-02 09:10:00'),
(2, '2023-0002', 9,  'BS Information Technology', 3, 'BSIT-3A', 'ENROLLED', '2004-05-22', 'Female', '45 Rizal Avenue, Campus City',     'Pedro Garcia',     '0918-400-0002', '2026-08-02 09:11:00', '2026-08-02 09:11:00'),
(3, '2023-0003', 10, 'BS Information Technology', 3, 'BSIT-3A', 'ENROLLED', '2003-11-03', 'Male',   '8 Luna Street, Campus City',       'Celia Mendoza',    '0918-400-0003', '2026-08-02 09:12:00', '2026-08-02 09:12:00'),
(4, '2024-0001', 11, 'BS Computer Science',       2, 'BSCS-2A', 'ENROLLED', '2005-01-30', 'Female', '77 Bonifacio Street, Campus City', 'Ramon Ramos',      '0918-400-0004', '2026-08-02 09:13:00', '2026-08-02 09:13:00'),
(5, '2024-0002', 12, 'BS Computer Science',       2, 'BSCS-2A', 'ENROLLED', '2005-07-18', 'Male',   '23 Aguinaldo Street, Campus City', 'Teresa Bautista',  '0918-400-0005', '2026-08-02 09:14:00', '2026-08-02 09:14:00'),
(6, '2022-0001', 13, 'BS Business Administration',4, 'BSA-4A',  'ENROLLED', '2002-09-09', 'Female', '5 Quezon Street, Campus City',     'Arturo Aquino',    '0918-400-0006', '2026-08-02 09:15:00', '2026-08-02 09:15:00'),
(7, '2022-0002', 14, 'BS Business Administration',4, 'BSA-4A',  'ENROLLED', '2002-12-25', 'Male',   '90 Osmena Street, Campus City',    'Lorna Navarro',    '0918-400-0007', '2026-08-02 09:16:00', '2026-08-02 09:16:00'),
(8, '2024-0003', 15, 'BS Information Technology', 2, 'BSIT-2B', 'ENROLLED', '2005-03-11', 'Female', '34 Del Pilar Street, Campus City', 'Ben Villanueva',   '0918-400-0008', '2026-08-02 09:17:00', '2026-08-02 09:17:00');

-- instructors
INSERT INTO instructors (id, employee_number, user_id, department, position, specialization, office, hire_date, created_at, updated_at) VALUES
(1, 'EMP-2019-001', 4, 'Computer Science',      'Associate Professor', 'Software Engineering',     'IT Building 201', '2019-06-01', '2026-08-01 08:20:00', '2026-08-01 08:20:00'),
(2, 'EMP-2020-002', 5, 'Information Technology','Assistant Professor', 'Web and Mobile Systems',   'IT Building 205', '2020-06-01', '2026-08-01 08:21:00', '2026-08-01 08:21:00'),
(3, 'EMP-2018-003', 6, 'Mathematics',           'Professor',           'Applied Mathematics',      'Science Hall 110','2018-06-01', '2026-08-01 08:22:00', '2026-08-01 08:22:00'),
(4, 'EMP-2021-004', 7, 'Business Administration','Assistant Professor', 'Management and Finance',   'Business Hall 301','2021-06-01', '2026-08-01 08:23:00', '2026-08-01 08:23:00');

-- subjects
INSERT INTO subjects (id, subject_code, subject_name, description, units, program, semester, created_at, updated_at) VALUES
(1, 'CS101',   'Introduction to Computing',            'Foundations of computing, hardware, software and ethics.', 3, 'BS Information Technology', 'First Semester',  '2026-08-03 08:00:00', '2026-08-03 08:00:00'),
(2, 'IT201',   'Data Structures and Algorithms',       'Lists, trees, graphs and algorithm analysis.',              3, 'BS Information Technology', 'First Semester',  '2026-08-03 08:01:00', '2026-08-03 08:01:00'),
(3, 'IT301',   'Web Systems and Technologies',         'Full stack web development with modern frameworks.',        3, 'BS Information Technology', 'First Semester',  '2026-08-03 08:02:00', '2026-08-03 08:02:00'),
(4, 'CS201',   'Object-Oriented Programming',          'Classes, inheritance, polymorphism and design patterns.',   3, 'BS Computer Science',       'First Semester',  '2026-08-03 08:03:00', '2026-08-03 08:03:00'),
(5, 'MATH101', 'College Algebra',                      'Functions, equations, inequalities and matrices.',          3, 'General Education',         'First Semester',  '2026-08-03 08:04:00', '2026-08-03 08:04:00'),
(6, 'BA101',   'Principles of Management',             'Planning, organizing, leading and controlling.',            3, 'BS Business Administration','First Semester',  '2026-08-03 08:05:00', '2026-08-03 08:05:00'),
(7, 'IT302',   'Database Management Systems',          'Relational design, SQL and transaction management.',        3, 'BS Information Technology', 'First Semester',  '2026-08-03 08:06:00', '2026-08-03 08:06:00'),
(8, 'CS301',   'Software Engineering',                  'Requirements, architecture, testing and delivery.',         3, 'BS Computer Science',       'First Semester',  '2026-08-03 08:07:00', '2026-08-03 08:07:00');

-- classrooms
INSERT INTO classrooms (id, room_code, room_name, building, capacity, room_type, created_at, updated_at) VALUES
(1, 'IT-101', 'Computer Laboratory 1', 'Information Technology Building', 40,  'Laboratory',  '2026-08-03 09:00:00', '2026-08-03 09:00:00'),
(2, 'IT-102', 'Computer Laboratory 2', 'Information Technology Building', 40,  'Laboratory',  '2026-08-03 09:01:00', '2026-08-03 09:01:00'),
(3, 'AC-201', 'Lecture Room 201',      'Academic Building',              50,  'Lecture',     '2026-08-03 09:02:00', '2026-08-03 09:02:00'),
(4, 'AC-202', 'Lecture Room 202',      'Academic Building',              45,  'Lecture',     '2026-08-03 09:03:00', '2026-08-03 09:03:00'),
(5, 'BA-301', 'Business Room 301',     'Business Hall',                  40,  'Lecture',     '2026-08-03 09:04:00', '2026-08-03 09:04:00'),
(6, 'GYM-01', 'Main Gymnasium',        'Sports Complex',                 200, 'Multipurpose','2026-08-03 09:05:00', '2026-08-03 09:05:00');

-- schedules
INSERT INTO schedules (id, subject_id, instructor_id, classroom_id, section, day_of_week, start_time, end_time, semester, academic_year, status, created_at, updated_at) VALUES
(1,  1, 1, 3, 'BSIT-3A', 'MONDAY',    '08:00:00', '09:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:00:00', '2026-08-05 08:00:00'),
(2,  2, 1, 1, 'BSIT-3A', 'TUESDAY',   '10:00:00', '11:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:01:00', '2026-08-05 08:01:00'),
(3,  3, 2, 2, 'BSIT-3A', 'WEDNESDAY', '13:00:00', '14:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:02:00', '2026-08-05 08:02:00'),
(4,  4, 2, 1, 'BSCS-2A', 'MONDAY',    '10:00:00', '11:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:03:00', '2026-08-05 08:03:00'),
(5,  5, 3, 3, 'BSIT-2B', 'TUESDAY',   '08:00:00', '09:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:04:00', '2026-08-05 08:04:00'),
(6,  6, 4, 5, 'BSA-4A',  'THURSDAY',  '09:00:00', '10:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:05:00', '2026-08-05 08:05:00'),
(7,  7, 1, 2, 'BSIT-3A', 'FRIDAY',    '08:00:00', '09:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:06:00', '2026-08-05 08:06:00'),
(8,  8, 2, 4, 'BSCS-2A', 'THURSDAY',  '13:00:00', '14:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:07:00', '2026-08-05 08:07:00'),
(9,  5, 3, 3, 'BSCS-2A', 'WEDNESDAY', '08:00:00', '09:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:08:00', '2026-08-05 08:08:00'),
(10, 3, 2, 2, 'BSIT-2B', 'FRIDAY',    '10:00:00', '11:30:00', 'First Semester', '2026-2027', 'ACTIVE', '2026-08-05 08:09:00', '2026-08-05 08:09:00');

-- enrollments
INSERT INTO enrollments (id, student_id, schedule_id, status, enrolled_at, created_at, updated_at) VALUES
(1,  1, 1,  'ENROLLED', '2026-08-10 09:00:00', '2026-08-10 09:00:00', '2026-08-10 09:00:00'),
(2,  1, 2,  'ENROLLED', '2026-08-10 09:01:00', '2026-08-10 09:01:00', '2026-08-10 09:01:00'),
(3,  1, 3,  'ENROLLED', '2026-08-10 09:02:00', '2026-08-10 09:02:00', '2026-08-10 09:02:00'),
(4,  1, 7,  'ENROLLED', '2026-08-10 09:03:00', '2026-08-10 09:03:00', '2026-08-10 09:03:00'),
(5,  2, 1,  'ENROLLED', '2026-08-10 09:04:00', '2026-08-10 09:04:00', '2026-08-10 09:04:00'),
(6,  2, 2,  'ENROLLED', '2026-08-10 09:05:00', '2026-08-10 09:05:00', '2026-08-10 09:05:00'),
(7,  2, 3,  'ENROLLED', '2026-08-10 09:06:00', '2026-08-10 09:06:00', '2026-08-10 09:06:00'),
(8,  2, 7,  'ENROLLED', '2026-08-10 09:07:00', '2026-08-10 09:07:00', '2026-08-10 09:07:00'),
(9,  3, 1,  'ENROLLED', '2026-08-10 09:08:00', '2026-08-10 09:08:00', '2026-08-10 09:08:00'),
(10, 3, 2,  'ENROLLED', '2026-08-10 09:09:00', '2026-08-10 09:09:00', '2026-08-10 09:09:00'),
(11, 3, 3,  'ENROLLED', '2026-08-10 09:10:00', '2026-08-10 09:10:00', '2026-08-10 09:10:00'),
(12, 3, 7,  'ENROLLED', '2026-08-10 09:11:00', '2026-08-10 09:11:00', '2026-08-10 09:11:00'),
(13, 4, 4,  'ENROLLED', '2026-08-10 10:00:00', '2026-08-10 10:00:00', '2026-08-10 10:00:00'),
(14, 4, 8,  'ENROLLED', '2026-08-10 10:01:00', '2026-08-10 10:01:00', '2026-08-10 10:01:00'),
(15, 4, 9,  'ENROLLED', '2026-08-10 10:02:00', '2026-08-10 10:02:00', '2026-08-10 10:02:00'),
(16, 5, 4,  'ENROLLED', '2026-08-10 10:03:00', '2026-08-10 10:03:00', '2026-08-10 10:03:00'),
(17, 5, 8,  'ENROLLED', '2026-08-10 10:04:00', '2026-08-10 10:04:00', '2026-08-10 10:04:00'),
(18, 5, 9,  'ENROLLED', '2026-08-10 10:05:00', '2026-08-10 10:05:00', '2026-08-10 10:05:00'),
(19, 6, 6,  'ENROLLED', '2026-08-10 10:10:00', '2026-08-10 10:10:00', '2026-08-10 10:10:00'),
(20, 7, 6,  'ENROLLED', '2026-08-10 10:11:00', '2026-08-10 10:11:00', '2026-08-10 10:11:00'),
(21, 8, 5,  'ENROLLED', '2026-08-10 10:15:00', '2026-08-10 10:15:00', '2026-08-10 10:15:00'),
(22, 8, 10, 'ENROLLED', '2026-08-10 10:16:00', '2026-08-10 10:16:00', '2026-08-10 10:16:00');

-- attendance
INSERT INTO attendance (id, schedule_id, student_id, attendance_date, status, remarks, recorded_by, created_at, updated_at) VALUES
-- CS101, Monday, BSIT-3A
(1,  1, 1, '2026-11-02', 'PRESENT', NULL, 4, '2026-11-02 09:30:00', '2026-11-02 09:30:00'),
(2,  1, 2, '2026-11-02', 'PRESENT', NULL, 4, '2026-11-02 09:30:00', '2026-11-02 09:30:00'),
(3,  1, 3, '2026-11-02', 'LATE',    'Arrived 10 minutes late', 4, '2026-11-02 09:30:00', '2026-11-02 09:30:00'),
(4,  1, 1, '2026-11-09', 'PRESENT', NULL, 4, '2026-11-09 09:30:00', '2026-11-09 09:30:00'),
(5,  1, 2, '2026-11-09', 'ABSENT',  'Sick leave filed', 4, '2026-11-09 09:30:00', '2026-11-09 09:30:00'),
(6,  1, 3, '2026-11-09', 'PRESENT', NULL, 4, '2026-11-09 09:30:00', '2026-11-09 09:30:00'),
(7,  1, 1, '2026-11-16', 'PRESENT', NULL, 4, '2026-11-16 09:30:00', '2026-11-16 09:30:00'),
(8,  1, 2, '2026-11-16', 'PRESENT', NULL, 4, '2026-11-16 09:30:00', '2026-11-16 09:30:00'),
(9,  1, 3, '2026-11-16', 'PRESENT', NULL, 4, '2026-11-16 09:30:00', '2026-11-16 09:30:00'),
(10, 1, 1, '2026-11-23', 'EXCUSED', 'Approved university activity', 4, '2026-11-23 09:30:00', '2026-11-23 09:30:00'),
(11, 1, 2, '2026-11-23', 'PRESENT', NULL, 4, '2026-11-23 09:30:00', '2026-11-23 09:30:00'),
(12, 1, 3, '2026-11-23', 'PRESENT', NULL, 4, '2026-11-23 09:30:00', '2026-11-23 09:30:00'),
(13, 1, 1, '2026-11-30', 'PRESENT', NULL, 4, '2026-11-30 09:30:00', '2026-11-30 09:30:00'),
(14, 1, 2, '2026-11-30', 'PRESENT', NULL, 4, '2026-11-30 09:30:00', '2026-11-30 09:30:00'),
(15, 1, 3, '2026-11-30', 'ABSENT',  'No excuse submitted', 4, '2026-11-30 09:30:00', '2026-11-30 09:30:00'),
-- IT201, Tuesday, BSIT-3A
(16, 2, 1, '2026-11-03', 'PRESENT', NULL, 4, '2026-11-03 11:30:00', '2026-11-03 11:30:00'),
(17, 2, 2, '2026-11-03', 'PRESENT', NULL, 4, '2026-11-03 11:30:00', '2026-11-03 11:30:00'),
(18, 2, 3, '2026-11-03', 'PRESENT', NULL, 4, '2026-11-03 11:30:00', '2026-11-03 11:30:00'),
(19, 2, 1, '2026-11-10', 'PRESENT', NULL, 4, '2026-11-10 11:30:00', '2026-11-10 11:30:00'),
(20, 2, 2, '2026-11-10', 'LATE',    'Traffic along campus road', 4, '2026-11-10 11:30:00', '2026-11-10 11:30:00'),
(21, 2, 3, '2026-11-10', 'PRESENT', NULL, 4, '2026-11-10 11:30:00', '2026-11-10 11:30:00'),
(22, 2, 1, '2026-11-17', 'ABSENT',  'Medical certificate submitted', 4, '2026-11-17 11:30:00', '2026-11-17 11:30:00'),
(23, 2, 2, '2026-11-17', 'PRESENT', NULL, 4, '2026-11-17 11:30:00', '2026-11-17 11:30:00'),
(24, 2, 3, '2026-11-17', 'PRESENT', NULL, 4, '2026-11-17 11:30:00', '2026-11-17 11:30:00'),
(25, 2, 1, '2026-11-24', 'PRESENT', NULL, 4, '2026-11-24 11:30:00', '2026-11-24 11:30:00'),
(26, 2, 2, '2026-11-24', 'PRESENT', NULL, 4, '2026-11-24 11:30:00', '2026-11-24 11:30:00'),
(27, 2, 3, '2026-11-24', 'PRESENT', NULL, 4, '2026-11-24 11:30:00', '2026-11-24 11:30:00'),
-- IT301, Wednesday, BSIT-3A
(28, 3, 1, '2026-11-04', 'PRESENT', NULL, 5, '2026-11-04 14:30:00', '2026-11-04 14:30:00'),
(29, 3, 2, '2026-11-04', 'PRESENT', NULL, 5, '2026-11-04 14:30:00', '2026-11-04 14:30:00'),
(30, 3, 3, '2026-11-04', 'PRESENT', NULL, 5, '2026-11-04 14:30:00', '2026-11-04 14:30:00'),
(31, 3, 1, '2026-11-11', 'LATE',    'Submitted project after class', 5, '2026-11-11 14:30:00', '2026-11-11 14:30:00'),
(32, 3, 2, '2026-11-11', 'PRESENT', NULL, 5, '2026-11-11 14:30:00', '2026-11-11 14:30:00'),
(33, 3, 3, '2026-11-11', 'ABSENT',  'Family emergency', 5, '2026-11-11 14:30:00', '2026-11-11 14:30:00'),
(34, 3, 1, '2026-11-18', 'PRESENT', NULL, 5, '2026-11-18 14:30:00', '2026-11-18 14:30:00'),
(35, 3, 2, '2026-11-18', 'PRESENT', NULL, 5, '2026-11-18 14:30:00', '2026-11-18 14:30:00'),
(36, 3, 3, '2026-11-18', 'PRESENT', NULL, 5, '2026-11-18 14:30:00', '2026-11-18 14:30:00'),
(37, 3, 1, '2026-11-25', 'PRESENT', NULL, 5, '2026-11-25 14:30:00', '2026-11-25 14:30:00'),
(38, 3, 2, '2026-11-25', 'PRESENT', NULL, 5, '2026-11-25 14:30:00', '2026-11-25 14:30:00'),
(39, 3, 3, '2026-11-25', 'PRESENT', NULL, 5, '2026-11-25 14:30:00', '2026-11-25 14:30:00'),
-- CS201, Monday, BSCS-2A
(40, 4, 4, '2026-11-02', 'PRESENT', NULL, 5, '2026-11-02 11:30:00', '2026-11-02 11:30:00'),
(41, 4, 5, '2026-11-02', 'PRESENT', NULL, 5, '2026-11-02 11:30:00', '2026-11-02 11:30:00'),
(42, 4, 4, '2026-11-09', 'ABSENT',  'Incomplete project', 5, '2026-11-09 11:30:00', '2026-11-09 11:30:00'),
(43, 4, 5, '2026-11-09', 'PRESENT', NULL, 5, '2026-11-09 11:30:00', '2026-11-09 11:30:00'),
(44, 4, 4, '2026-11-16', 'PRESENT', NULL, 5, '2026-11-16 11:30:00', '2026-11-16 11:30:00'),
(45, 4, 5, '2026-11-16', 'LATE',    'Laboratory equipment delay', 5, '2026-11-16 11:30:00', '2026-11-16 11:30:00'),
(46, 4, 4, '2026-11-23', 'PRESENT', NULL, 5, '2026-11-23 11:30:00', '2026-11-23 11:30:00'),
(47, 4, 5, '2026-11-23', 'PRESENT', NULL, 5, '2026-11-23 11:30:00', '2026-11-23 11:30:00'),
-- BA101, Thursday, BSA-4A
(48, 6, 6, '2026-11-05', 'PRESENT', NULL, 7, '2026-11-05 10:30:00', '2026-11-05 10:30:00'),
(49, 6, 7, '2026-11-05', 'PRESENT', NULL, 7, '2026-11-05 10:30:00', '2026-11-05 10:30:00'),
(50, 6, 6, '2026-11-12', 'PRESENT', NULL, 7, '2026-11-12 10:30:00', '2026-11-12 10:30:00'),
(51, 6, 7, '2026-11-12', 'ABSENT',  'Unavoidable family matter', 7, '2026-11-12 10:30:00', '2026-11-12 10:30:00'),
(52, 6, 6, '2026-11-19', 'PRESENT', NULL, 7, '2026-11-19 10:30:00', '2026-11-19 10:30:00'),
(53, 6, 7, '2026-11-19', 'PRESENT', NULL, 7, '2026-11-19 10:30:00', '2026-11-19 10:30:00'),
-- MATH101, Tuesday, BSIT-2B
(54, 5, 8, '2026-11-03', 'PRESENT', NULL, 6, '2026-11-03 09:30:00', '2026-11-03 09:30:00'),
(55, 5, 8, '2026-11-10', 'PRESENT', NULL, 6, '2026-11-10 09:30:00', '2026-11-10 09:30:00');

-- grades
INSERT INTO grades (id, schedule_id, student_id, term, academic_year, semester, midterm_grade, final_grade, final_rating, remarks, submitted_by, created_at, updated_at) VALUES
(1,  1, 1,  'Final', '2026-2027', 'First Semester', 1.50, 1.25, 1.35, 'PASSED', 4, '2026-11-28 10:00:00', '2026-11-28 10:00:00'),
(2,  2, 1,  'Final', '2026-2027', 'First Semester', 1.75, 1.50, 1.60, 'PASSED', 4, '2026-11-28 10:01:00', '2026-11-28 10:01:00'),
(3,  3, 1,  'Final', '2026-2027', 'First Semester', 1.25, 1.00, 1.10, 'PASSED', 5, '2026-11-28 10:02:00', '2026-11-28 10:02:00'),
(4,  7, 1,  'Final', '2026-2027', 'First Semester', 2.00, 1.75, 1.85, 'PASSED', 4, '2026-11-28 10:03:00', '2026-11-28 10:03:00'),
(5,  1, 2,  'Final', '2026-2027', 'First Semester', 2.25, 2.00, 2.10, 'PASSED', 4, '2026-11-28 10:04:00', '2026-11-28 10:04:00'),
(6,  2, 2,  'Final', '2026-2027', 'First Semester', 2.50, 2.25, 2.35, 'PASSED', 4, '2026-11-28 10:05:00', '2026-11-28 10:05:00'),
(7,  3, 2,  'Final', '2026-2027', 'First Semester', 2.00, 1.75, 1.85, 'PASSED', 5, '2026-11-28 10:06:00', '2026-11-28 10:06:00'),
(8,  7, 2,  'Final', '2026-2027', 'First Semester', 2.75, 2.50, 2.60, 'PASSED', 4, '2026-11-28 10:07:00', '2026-11-28 10:07:00'),
(9,  1, 3,  'Final', '2026-2027', 'First Semester', 3.00, 2.75, 2.85, 'PASSED', 4, '2026-11-28 10:08:00', '2026-11-28 10:08:00'),
(10, 2, 3,  'Final', '2026-2027', 'First Semester', 3.25, 3.00, 3.10, 'FAILED', 4, '2026-11-28 10:09:00', '2026-11-28 10:09:00'),
(11, 3, 3,  'Final', '2026-2027', 'First Semester', 2.50, 2.25, 2.35, 'PASSED', 5, '2026-11-28 10:10:00', '2026-11-28 10:10:00'),
(12, 7, 3,  'Final', '2026-2027', 'First Semester', 3.00, 2.50, 2.70, 'PASSED', 4, '2026-11-28 10:11:00', '2026-11-28 10:11:00'),
(13, 4, 4,  'Final', '2026-2027', 'First Semester', 1.50, 1.25, 1.35, 'PASSED', 5, '2026-11-28 11:00:00', '2026-11-28 11:00:00'),
(14, 8, 4,  'Final', '2026-2027', 'First Semester', 1.75, 1.50, 1.60, 'PASSED', 5, '2026-11-28 11:01:00', '2026-11-28 11:01:00'),
(15, 9, 4,  'Final', '2026-2027', 'First Semester', 2.00, 1.75, 1.85, 'PASSED', 6, '2026-11-28 11:02:00', '2026-11-28 11:02:00'),
(16, 4, 5,  'Final', '2026-2027', 'First Semester', 2.25, 2.00, 2.10, 'PASSED', 5, '2026-11-28 11:03:00', '2026-11-28 11:03:00'),
(17, 8, 5,  'Final', '2026-2027', 'First Semester', 2.50, 2.25, 2.35, 'PASSED', 5, '2026-11-28 11:04:00', '2026-11-28 11:04:00'),
(18, 9, 5,  'Final', '2026-2027', 'First Semester', 2.75, 2.50, 2.60, 'PASSED', 6, '2026-11-28 11:05:00', '2026-11-28 11:05:00'),
(19, 6, 6,  'Final', '2026-2027', 'First Semester', 1.25, 1.00, 1.10, 'PASSED', 7, '2026-11-28 11:10:00', '2026-11-28 11:10:00'),
(20, 6, 7,  'Final', '2026-2027', 'First Semester', 1.75, 1.50, 1.60, 'PASSED', 7, '2026-11-28 11:11:00', '2026-11-28 11:11:00'),
(21, 5, 8,  'Final', '2026-2027', 'First Semester', 2.00, 2.25, 2.15, 'PASSED', 6, '2026-11-28 11:15:00', '2026-11-28 11:15:00'),
(22, 10, 8, 'Final', '2026-2027', 'First Semester', 2.50, 2.75, 2.65, 'PASSED', 5, '2026-11-28 11:16:00', '2026-11-28 11:16:00');

-- announcements
INSERT INTO announcements (id, title, content, target_audience, priority, status, author_id, schedule_id, published_at, expires_at, created_at, updated_at) VALUES
(1, 'Enrollment for First Semester 2026-2027 is now open',
 'Online enrollment is open until August 15, 2026. Log in with your CampusLink account, review your subjects, and settle your fees at the registrar to confirm your slot.',
 'ALL', 'HIGH', 'PUBLISHED', 2, NULL, '2026-08-04 08:00:00', '2026-08-15 23:59:00', '2026-08-04 08:00:00', '2026-08-04 08:00:00'),
(2, 'Midterm examination schedule released',
 'The midterm examination week runs from November 9 to November 13, 2026. Please check your personal schedule and comply with the examination guidelines issued by your instructors.',
 'STUDENTS', 'HIGH', 'PUBLISHED', 2, NULL, '2026-11-01 07:30:00', '2026-11-14 23:59:00', '2026-11-01 07:30:00', '2026-11-01 07:30:00'),
(3, 'IT301: Final project submission guidelines',
 'Submit your final web systems project through the course repository on or before November 28, 2026. Include the README, database script, and a five-minute demonstration video. Late submissions will receive a grade deduction.',
 'STUDENTS', 'NORMAL', 'PUBLISHED', 5, 3, '2026-11-10 09:00:00', '2026-11-28 23:59:00', '2026-11-10 09:00:00', '2026-11-10 09:00:00'),
(4, 'Faculty meeting on curriculum review',
 'All faculty members are invited to the curriculum review meeting on November 20, 2026 at 2:00 PM in the Academic Building auditorium. Please bring your department proposals.',
 'INSTRUCTORS', 'NORMAL', 'PUBLISHED', 3, NULL, '2026-11-12 10:00:00', NULL, '2026-11-12 10:00:00', '2026-11-12 10:00:00'),
(5, 'Scheduled system maintenance on December 15',
 'CampusLink will be unavailable on December 15, 2026 from 11:00 PM to 2:00 AM for a scheduled security update. Save your work and plan accordingly.',
 'ALL', 'URGENT', 'PUBLISHED', 1, NULL, '2026-12-01 08:00:00', '2026-12-16 02:00:00', '2026-12-01 08:00:00', '2026-12-01 08:00:00'),
(6, 'Palaro 2026 tryouts for the IT varsity team',
 'Tryouts for basketball and volleyball will be held at the Main Gymnasium on December 12, 2026. Register with the student council before December 10.',
 'STUDENTS', 'LOW', 'DRAFT', 2, NULL, NULL, NULL, '2026-12-03 09:00:00', '2026-12-03 09:00:00');

-- notifications
INSERT INTO notifications (id, user_id, title, message, type, reference_type, reference_id, is_read, read_at, created_at, updated_at) VALUES
(1,  8,  'Grade posted in CS101',            'Your final grade for Introduction to Computing has been posted. Final rating: 1.35 (PASSED).', 'GRADE',        'Grade',        1,  0, NULL, '2026-11-28 10:00:00', '2026-11-28 10:00:00'),
(2,  8,  'New announcement for students',    'Midterm examination schedule released. Please review the examination week details.',             'ANNOUNCEMENT', 'Announcement', 2,  1, '2026-11-02 08:00:00', '2026-11-01 07:30:00', '2026-11-01 07:30:00'),
(3,  9,  'Grade posted in IT201',            'Your final grade for Data Structures and Algorithms has been posted. Final rating: 2.35 (PASSED).', 'GRADE', 'Grade',    6,  0, NULL, '2026-11-28 10:05:00', '2026-11-28 10:05:00'),
(4,  10, 'You have a failing grade',         'Your final grade for IT201 is 3.10 (FAILED). Please coordinate with your instructor for remediation.', 'GRADE', 'Grade',  10, 0, NULL, '2026-11-28 10:09:00', '2026-11-28 10:09:00'),
(5,  4,  'Enrollment activity in CS101',     'Three students are enrolled in your CS101 section BSIT-3A.', 'ENROLLMENT', 'Schedule', 1, 1, '2026-11-05 09:00:00', '2026-11-04 09:00:00', '2026-11-04 09:00:00'),
(6,  5,  'New announcement created',         'You published IT301: Final project submission guidelines.', 'ANNOUNCEMENT', 'Announcement', 3, 1, '2026-11-10 10:00:00', '2026-11-10 09:00:00', '2026-11-10 09:00:00'),
(7,  2,  'Attendance submitted',             'Prof. Andrea Lim submitted attendance for CS101 on November 30, 2026.', 'ATTENDANCE', 'Schedule', 1, 0, NULL, '2026-11-30 09:31:00', '2026-11-30 09:31:00'),
(8,  1,  'Event processed successfully',     'The student.registered event was consumed by the notification service.', 'SYSTEM', 'EventLog', 3, 0, NULL, '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
(9,  6,  'Class schedule updated',           'The MATH101 schedule for BSCS-2A moved to Wednesday 08:00-09:30.', 'SCHEDULE', 'Schedule', 9, 1, '2026-11-20 08:00:00', '2026-11-19 16:00:00', '2026-11-19 16:00:00'),
(10, 11, 'Welcome to CampusLink',            'Your student account is ready. Review your schedule and announcements regularly.', 'SYSTEM', NULL, NULL, 1, '2026-08-02 10:00:00', '2026-08-02 09:30:00', '2026-08-02 09:30:00');

-- activity_logs
INSERT INTO activity_logs (id, user_id, action, entity_type, entity_id, description, ip_address, user_agent, created_at, updated_at) VALUES
(1,  1, 'USER_LOGIN',           'User',        1, 'System administrator signed in.',                          '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-12-01 08:00:00', '2026-12-01 08:00:00'),
(2,  2, 'STUDENT_CREATED',      'Student',     8, 'Registered student 2024-0003 (Mia Villanueva).',           '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-08-02 09:17:00', '2026-08-02 09:17:00'),
(3,  2, 'SCHEDULE_CREATED',     'Schedule',    9, 'Created MATH101 schedule for BSCS-2A.',                    '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-08-05 08:08:00', '2026-08-05 08:08:00'),
(4,  4, 'ATTENDANCE_SUBMITTED', 'Attendance', 15, 'Recorded attendance for CS101 on 2026-11-30.',             '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-11-30 09:30:00', '2026-11-30 09:30:00'),
(5,  4, 'GRADE_POSTED',         'Grade',       1, 'Posted final grade 1.35 for student 2023-0001 in CS101.',  '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-11-28 10:00:00', '2026-11-28 10:00:00'),
(6,  5, 'GRADE_POSTED',         'Grade',      10, 'Posted final grade 3.10 for student 2023-0003 in IT201.',  '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-11-28 10:09:00', '2026-11-28 10:09:00'),
(7,  2, 'ANNOUNCEMENT_CREATED', 'Announcement', 1, 'Published enrollment announcement for all users.',        '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-08-04 08:00:00', '2026-08-04 08:00:00'),
(8,  3, 'ANNOUNCEMENT_CREATED', 'Announcement', 4, 'Published faculty meeting announcement.',                 '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-11-12 10:00:00', '2026-11-12 10:00:00'),
(9,  1, 'SETTINGS_UPDATED',     'SystemSetting', 1, 'Updated institution name.',                              '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-12-02 11:00:00', '2026-12-02 11:00:00'),
(10, 8, 'USER_LOGIN',           'User',        8, 'Student signed in.',                                     '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-12-03 07:45:00', '2026-12-03 07:45:00'),
(11, 4, 'USER_LOGIN',           'User',        4, 'Instructor signed in.',                                  '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-12-03 08:10:00', '2026-12-03 08:10:00'),
(12, 2, 'ENROLLMENT_CREATED',   'Enrollment',  1, 'Enrolled student 2023-0001 in CS101 (BSIT-3A).',        '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', '2026-08-10 09:00:00', '2026-08-10 09:00:00');

-- event_logs
INSERT INTO event_logs (id, event_id, event_type, routing_key, payload, status, retry_count, error_message, consumed_at, created_at, updated_at) VALUES
(1, 'a1f5c2e0-1b2c-4d3e-8f90-2026aa000001', 'student.registered',    'student.registered',    '{"eventType":"student.registered","eventId":"a1f5c2e0-1b2c-4d3e-8f90-2026aa000001","source":"campuslink-api","data":{"studentNumber":"2024-0003","fullName":"Mia Villanueva"}}', 'CONSUMED', 0, NULL, '2026-08-02 09:18:00', '2026-08-02 09:17:30', '2026-08-02 09:18:00'),
(2, 'a1f5c2e0-1b2c-4d3e-8f90-2026aa000002', 'announcement.created',  'announcement.created',  '{"eventType":"announcement.created","eventId":"a1f5c2e0-1b2c-4d3e-8f90-2026aa000002","source":"campuslink-api","data":{"announcementId":1,"title":"Enrollment for First Semester 2026-2027 is now open"}}', 'CONSUMED', 0, NULL, '2026-08-04 08:01:00', '2026-08-04 08:00:30', '2026-08-04 08:01:00'),
(3, 'a1f5c2e0-1b2c-4d3e-8f90-2026aa000003', 'attendance.submitted',  'attendance.submitted',  '{"eventType":"attendance.submitted","eventId":"a1f5c2e0-1b2c-4d3e-8f90-2026aa000003","source":"campuslink-api","data":{"scheduleId":1,"attendanceDate":"2026-11-30"}}', 'CONSUMED', 0, NULL, '2026-11-30 09:31:00', '2026-11-30 09:30:30', '2026-11-30 09:31:00'),
(4, 'a1f5c2e0-1b2c-4d3e-8f90-2026aa000004', 'grade.posted',          'grade.posted',          '{"eventType":"grade.posted","eventId":"a1f5c2e0-1b2c-4d3e-8f90-2026aa000004","source":"campuslink-api","data":{"gradeId":1,"studentNumber":"2023-0001","finalRating":1.35}}', 'CONSUMED', 0, NULL, '2026-11-28 10:01:00', '2026-11-28 10:00:30', '2026-11-28 10:01:00'),
(5, 'a1f5c2e0-1b2c-4d3e-8f90-2026aa000005', 'schedule.updated',      'schedule.updated',      '{"eventType":"schedule.updated","eventId":"a1f5c2e0-1b2c-4d3e-8f90-2026aa000005","source":"campuslink-api","data":{"scheduleId":9,"dayOfWeek":"WEDNESDAY","startTime":"08:00"}}', 'FALLBACK_PROCESSED', 1, 'RabbitMQ broker unreachable - processed locally', '2026-11-19 16:01:00', '2026-11-19 16:00:30', '2026-11-19 16:01:00'),
(6, 'a1f5c2e0-1b2c-4d3e-8f90-2026aa000006', 'grade.updated',         'grade.updated',         '{"eventType":"grade.updated","eventId":"a1f5c2e0-1b2c-4d3e-8f90-2026aa000006","source":"campuslink-api","data":{"gradeId":10,"studentNumber":"2023-0003","finalRating":3.10}}', 'PUBLISHED', 0, NULL, NULL, '2026-11-28 10:10:00', '2026-11-28 10:10:00');
