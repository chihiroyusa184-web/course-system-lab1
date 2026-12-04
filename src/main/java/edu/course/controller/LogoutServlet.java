package edu.course.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** 用户主动退出时，销毁这次登录的服务器 Session。 */
@WebServlet("/api/logout")
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            HttpSession session = request.getSession(false);
            if (session != null) {
                try {
                    session.invalidate();
                } catch (IllegalStateException alreadyInvalidated) {
                    // 另一个请求可能刚刚结束了这个 Session，退出仍然成功。
                }
            }
            Json.send(response, 200, "SUCCESS", "退出成功", "null");
        } catch (RuntimeException failure) {
            getServletContext().log("Logout processing failed: " + failure.getClass().getName());
            Json.send(response, 500, "INTERNAL_ERROR", "服务器内部错误", "null");
        }
    }
}
