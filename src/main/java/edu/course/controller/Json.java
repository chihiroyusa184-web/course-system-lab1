package edu.course.controller;

import edu.course.model.Course;
import edu.course.model.Student;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** 本实验固定响应结构的 JSON 编码，只使用 Java 标准库。 */
final class Json {
    private Json() {}

    static void send(HttpServletResponse response, int status, String code, String message, String data)
            throws IOException {
        String body = "{\"code\":" + quote(code)
                + ",\"message\":" + quote(message)
                + ",\"data\":" + data + "}";
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(body);
    }

    static String student(Student student) {
        return "{\"studentId\":" + quote(student.studentId())
                + ",\"studentName\":" + quote(student.studentName()) + "}";
    }

    static String courses(List<Course> courses) {
        StringBuilder json = new StringBuilder("[");
        for (Course course : courses) {
            if (json.length() > 1) {
                json.append(',');
            }
            json.append("{\"courseId\":").append(quote(course.courseId()))
                    .append(",\"courseName\":").append(quote(course.courseName()))
                    .append(",\"teacherName\":").append(quote(course.teacherName()))
                    .append(",\"credits\":").append(course.credits())
                    .append(",\"capacity\":").append(course.capacity())
                    .append(",\"remaining\":").append(course.remaining())
                    .append('}');
        }
        return json.append(']').toString();
    }

    private static String quote(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (character < 0x20) {
                        json.append(String.format("\\u%04x", (int) character));
                    } else {
                        json.append(character);
                    }
                }
            }
        }
        return json.append('"').toString();
    }
}
