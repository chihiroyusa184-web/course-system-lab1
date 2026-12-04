package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Student;
import edu.course.service.CourseService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Control 接表单、管理 Session，并把业务结果转换成 HTTP 响应。 */
@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {
    private final CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        try {
            if (!isFormRequest(request)) {
                invalidParameters(request, response);
                return;
            }

            String[] studentIds = request.getParameterValues("studentId");
            String[] passwords = request.getParameterValues("password");
            if (!hasOneValue(studentIds) || !hasOneValue(passwords)) {
                invalidParameters(request, response);
                return;
            }

            Student student = service.login(studentIds[0], passwords[0]);
            if (student == null) {
                invalidateSession(request);
                Json.send(response, 401, "INVALID_CREDENTIALS", "学号或密码错误", "null");
                return;
            }

            // 成功登录使用一个全新会话，Tomcat 会自动管理 JSESSIONID Cookie。
            invalidateSession(request);
            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(1800);
            session.setAttribute("studentId", student.studentId());
            Json.send(response, 200, "SUCCESS", "登录成功", Json.student(student));
        } catch (RuntimeException failure) {
            invalidateSession(request);
            // 不记录异常消息或连接串，避免在日志中留下密码等连接信息。
            getServletContext().log("Login processing failed: " + failure.getClass().getName());
            Json.send(response, 500, "INTERNAL_ERROR", "服务器内部错误", "null");
        }
    }

    private boolean isFormRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        return request.getQueryString() == null && contentType != null
                && "application/x-www-form-urlencoded".equalsIgnoreCase(contentType.split(";", 2)[0].trim());
    }

    private boolean hasOneValue(String[] values) {
        return values != null && values.length == 1 && values[0] != null && !values[0].isBlank();
    }

    private void invalidParameters(HttpServletRequest request, HttpServletResponse response) throws IOException {
        invalidateSession(request);
        Json.send(response, 400, "INVALID_PARAMETER", "学号和密码参数无效", "null");
    }

    private void invalidateSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException alreadyInvalidated) {
                // 同一浏览器的另一个请求可能刚刚销毁了这个旧会话。
            }
        }
    }
}
