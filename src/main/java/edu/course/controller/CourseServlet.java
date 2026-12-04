package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.service.CourseService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/** 只检查已有会话，再请 Service 提供可选课程。 */
@WebServlet("/api/courses")
public class CourseServlet extends HttpServlet {
    private final CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            HttpSession session = request.getSession(false);
            Object studentId = session == null ? null : session.getAttribute("studentId");
            if (!(studentId instanceof String id) || id.isBlank()) {
                Json.send(response, 401, "UNAUTHORIZED", "请先登录", "null");
                return;
            }

            List<Course> courses = service.getAvailableCourses();
            Json.send(response, 200, "SUCCESS", "查询成功", Json.courses(courses));
        } catch (RuntimeException failure) {
            getServletContext().log("Course processing failed: " + failure.getClass().getName());
            Json.send(response, 500, "INTERNAL_ERROR", "服务器内部错误", "null");
        }
    }
}
