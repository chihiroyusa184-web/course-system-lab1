-- 只为本实验创建独立数据库，不删除现有数据库或其他记录。
-- 首次导入建立两张表；重复导入会把下面的统一实验记录恢复到规定值。
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS course_system_lab1
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
USE course_system_lab1;

CREATE TABLE IF NOT EXISTS students (
    student_id VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    student_name VARCHAR(80) NOT NULL,
    password VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    PRIMARY KEY (student_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS courses (
    course_id VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    course_name VARCHAR(120) NOT NULL,
    teacher_name VARCHAR(80) NOT NULL,
    credits INT NOT NULL,
    capacity INT NOT NULL,
    remaining INT NOT NULL,
    PRIMARY KEY (course_id),
    CONSTRAINT courses_credits_valid CHECK (credits > 0),
    CONSTRAINT courses_capacity_valid CHECK (capacity >= 0),
    CONSTRAINT courses_remaining_valid CHECK (remaining >= 0 AND remaining <= capacity)
) ENGINE = InnoDB;

START TRANSACTION;

INSERT INTO students (student_id, student_name, password) VALUES
    ('20260001', '张三', 'demo123'),
    ('20260002', '李四', 'demo456')
AS incoming
ON DUPLICATE KEY UPDATE
    student_name = incoming.student_name,
    password = incoming.password;

INSERT INTO courses (course_id, course_name, teacher_name, credits, capacity, remaining) VALUES
    ('CS001', 'Web应用开发', '王老师', 3, 40, 15),
    ('CS002', '计算机网络', '李老师', 4, 50, 8),
    ('CS003', '数据库原理', '张老师', 3, 40, 0),
    ('CS004', '操作系统', '刘老师', 4, 60, 20)
AS incoming
ON DUPLICATE KEY UPDATE
    course_name = incoming.course_name,
    teacher_name = incoming.teacher_name,
    credits = incoming.credits,
    capacity = incoming.capacity,
    remaining = incoming.remaining;

COMMIT;
