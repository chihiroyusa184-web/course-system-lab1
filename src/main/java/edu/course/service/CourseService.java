package edu.course.service;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.model.Student;
import edu.course.model.StudentAccount;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 业务层只判断登录和可选课程，HTTP 与数据库连接分别交给其他层。 */
public class CourseService {
    private final CourseDao dao;

    public CourseService(CourseDao dao) {
        this.dao = Objects.requireNonNull(dao, "CourseDao must not be null");
    }

    public Student login(String studentId, String password) {
        if (studentId == null || studentId.isBlank() || password == null || password.isBlank()) {
            return null;
        }

        StudentAccount account = dao.findStudentById(studentId);
        if (account == null || !studentId.equals(account.studentId()) || !password.equals(account.password())) {
            return null;
        }

        // 只把学号和姓名交给 Controller，密码停留在 DAO 与 Service 之间。
        return new Student(account.studentId(), account.studentName());
    }

    public List<Course> getAvailableCourses() {
        List<Course> available = new ArrayList<>();
        for (Course course : dao.findAllCourses()) {
            if (course.remaining() > 0) {
                available.add(course);
            }
        }
        return List.copyOf(available);
    }
}
