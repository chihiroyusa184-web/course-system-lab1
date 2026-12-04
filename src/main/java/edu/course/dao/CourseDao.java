package edu.course.dao;

import edu.course.model.Course;
import edu.course.model.StudentAccount;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** 数据访问层，只负责查询数据库并把结果装成公共 Model。 */
public class CourseDao {
    public CourseDao() {
        // Tomcat 创建 DAO 时不建库、不清数据，真正查询时才打开连接。
    }

    public StudentAccount findStudentById(String studentId) {
        if (studentId == null || studentId.isEmpty()) return null;

        String sql = "SELECT student_id, student_name, password FROM students WHERE student_id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String storedId = rows.getString("student_id");
                    // 再按 Java 字符串精确核对，避免数据库排序规则忽略大小写或尾部空格。
                    if (studentId.equals(storedId)) {
                        return new StudentAccount(storedId, rows.getString("student_name"),
                                rows.getString("password"));
                    }
                }
                return null;
            }
        } catch (SQLException failure) {
            throw databaseFailure();
        }
    }

    public List<Course> findAllCourses() {
        String sql = "SELECT course_id, course_name, teacher_name, credits, capacity, remaining "
                + "FROM courses ORDER BY course_id ASC";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Course> courses = new ArrayList<>();
            while (rows.next()) {
                courses.add(new Course(rows.getString("course_id"), rows.getString("course_name"),
                        rows.getString("teacher_name"), rows.getInt("credits"),
                        rows.getInt("capacity"), rows.getInt("remaining")));
            }
            // 包含满员课程。是否可选由 Service 判断。
            return List.copyOf(courses);
        } catch (SQLException failure) {
            throw databaseFailure();
        }
    }

    private Connection openConnection() throws SQLException {
        // 驱动放在本应用的 WEB-INF/lib，明确用应用类加载器加载它。
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException failure) {
            throw new IllegalStateException("实验数据库驱动未安装。");
        }
        String url = System.getenv("COURSE_DB_URL");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("未配置实验数据库连接。");
        }

        Properties properties = new Properties();
        String user = System.getenv("COURSE_DB_USER");
        String password = System.getenv("COURSE_DB_PASSWORD");
        if (user != null) properties.setProperty("user", user);
        if (password != null) properties.setProperty("password", password);
        properties.setProperty("connectTimeout", "5000");
        properties.setProperty("socketTimeout", "10000");
        return DriverManager.getConnection(url, properties);
    }

    private IllegalStateException databaseFailure() {
        // JDBC 异常可能包含连接地址或凭证，交给上层的错误只保留安全说明。
        return new IllegalStateException("实验数据库连接或查询失败。");
    }
}
