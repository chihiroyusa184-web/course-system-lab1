# 实验一 · 高校选课系统

这是《WEB 应用开发》实验一的个人项目。学生登录后可以查看有剩余名额的课程。前端和 Java 后端部署在同一个 Tomcat 应用里，账号和课程从独立运行的 MySQL 服务读取。

## 先准备环境

| 软件 | 版本 |
| --- | --- |
| Java | JDK 17 |
| Tomcat | Apache Tomcat 10.1.62 |
| Maven | 3.9.x |
| MySQL Community Server | 9.6.0 |
| JDBC 驱动 | `com.mysql:mysql-connector-j:9.6.0` |
| Servlet API | `jakarta.servlet:jakarta.servlet-api:6.0.0`，由 Tomcat 提供 |

先运行 `java -version` 和 `mvn -v`，确认 Maven 使用 JDK 17。数据库安装、初始化、应用账号和连接测试按 [数据库说明](db/README.md) 操作。`db/init.sql` 包含实验统一数据，重复执行会恢复这些数据。

## 在 IDEA 里打开和运行

1. 点 **File → Open**，选当前包含 `pom.xml` 的 `course-system` 文件夹，等待 Maven 导入。
2. 在 **File → Project Structure → Project** 选择 **JDK 17**。
3. 打开右侧 Maven 面板，运行 **Lifecycle → clean**，再运行 **package**。构建结果是 `target/course-system.war`。
4. 在 **Run → Edit Configurations** 新增 **Tomcat Server → Local**，选择 **Tomcat 10.1.62**，运行 JRE 也选 JDK 17。
5. 在 **Environment variables** 填数据库连接配置，三个变量见下方。把占位值换成本机设置。
6. 在 **Deployment** 添加生成的 WAR，将 **Application context** 设为 `/course-system`。启动 Tomcat。
7. 浏览器访问 `http://localhost:8080/course-system/index.html`。若 Tomcat 使用其他端口，在地址里替换 `8080`。

```text
COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system_lab1?characterEncoding=UTF-8
COURSE_DB_USER=course_lab1
COURSE_DB_PASSWORD=REPLACE_WITH_LOCAL_PASSWORD
```

修改环境变量后要重新启动 Tomcat，让新进程取得配置。真实数据库连接密码仅保存在本机，不提交到 GitHub。

## 用命令行部署

在已配置 JDK 17 和 Maven 的命令行中执行 `mvn clean package`。停止 Tomcat，把 `target/course-system.war` 复制到 Tomcat 的 `webapps` 文件夹，再用配置了上述环境变量的命令行启动 Tomcat。重新部署时，清理本项目的旧 WAR 和旧解压目录后再放入新 WAR。

## 登录后应该看到什么

| 学号 | 密码 | 姓名 |
| --- | --- | --- |
| `20260001` | `demo123` | 张三 |
| `20260002` | `demo456` | 李四 |

这是老师规定的虚构测试账号。成功登录会打开 `courses.html`，显示 `CS001`、`CS002`、`CS004` 三门课。`CS003` 在数据库中存在，剩余名额为 `0`，由业务层过滤。刷新课程页面时，浏览器会自动携带登录 Cookie。

## 四层分别做什么

一次登录经过 `index.html` → `LoginServlet` → `CourseService` → `CourseDao` → MySQL。结果返回后，Servlet 建立 Session，网页跳到课程页。

| 层 | 主要文件 | 负责什么 |
| --- | --- | --- |
| View | `src/main/webapp/index.html`、`courses.html`、`css/`、`js/` | 收集输入，发送 HTTP 请求，显示结果。 |
| Controller | `src/main/java/edu/course/controller/LoginServlet.java`、`CourseServlet.java` | 解析参数、读写 Session、返回 HTTP 状态码和 JSON。 |
| Service | `src/main/java/edu/course/service/CourseService.java` | 核对账号密码，筛选剩余名额大于零的课程。 |
| DAO | `src/main/java/edu/course/dao/CourseDao.java` | 读取连接配置，执行 SQL，把数据库结果装成对象。 |

`model/Student.java`、`StudentAccount.java`、`Course.java` 是老师规定的公共数据类型。业务判断写在 Service 中。`StudentAccount` 只在 DAO 和 Service 之间传递，密码不进入 HTTP 响应。

老师要求找代码时，在 IDEA 连按两次 **Shift** 搜 `LoginServlet.java`，找到 `service.login`，按住 **Ctrl** 点 `login` 进入 Service，再点 `dao.findStudentById` 进入 DAO。

## 两个接口怎么查看

按 F12 打开浏览器开发者工具，切到 **Network**，操作登录和刷新课程。点击请求后，**Payload** 看提交参数，**Response** 看返回 JSON。每个响应的顶层字段都是 `code`、`message`、`data`。

| 接口 | 成功 | 常见失败 |
| --- | --- | --- |
| `POST ./api/login`，表单字段为 `studentId`、`password` | `200 / SUCCESS`，`data` 为学号和姓名 | 参数无效 `400 / INVALID_PARAMETER`，账号密码错误 `401 / INVALID_CREDENTIALS` |
| `GET ./api/courses` | `200 / SUCCESS`，`data` 为课程数组 | 未登录 `401 / UNAUTHORIZED` |
| `POST ./api/logout` | `200 / SUCCESS`，销毁当前 Session | 内部故障 `500 / INTERNAL_ERROR` |

内部或数据库故障返回 `500 / INTERNAL_ERROR`。登录成功时建立新 Session，属性名为 `studentId`，不活动超时为 1800 秒。登录失败时销毁已有 Session。

课程页的「退出登录」是额外补充的功能，发送 `POST ./api/logout`，服务端销毁 Session 后返回登录页。指南没有要求注销接口，原有两个 API 的路径和响应格式不受影响。

## 验收结果

2026-12-04 已在 JDK 17、Tomcat 10.1.62 和独立 MySQL 9.6.0 上完成以下检查。

- 50 次真实 HTTP 请求通过，覆盖两个账号登录、错误密码、缺少或重复参数、错误内容类型、未登录访问、会话保持及再次错误登录后失效。
- 直接调用 DAO 返回 4 门课程，Service 返回 3 门课程。原始学号和密码精确匹配，返回的 Student 只有学号和姓名。
- 将数据库中 CS003 的剩余名额临时改为 1，API 立即返回该课程。将全部名额改为 0，API 返回空数组。测试后已恢复统一数据。
- 实际停止实验专用数据库，登录及已认证课程请求返回 `500 / INTERNAL_ERROR`。恢复数据库后重新登录和查询成功。
- Chrome 实际操作通过，覆盖登录跳转、刷新保持、清 Cookie 回登录页、错误密码提示和手机宽度显示。运行截图在 `docs/`。
- 使用 JDK 17 执行 Maven 构建并部署 WAR。四个 ZIP 由最终源码提取，打包时逐文件校验内容一致。

当前已知运行问题为空。GitHub 上传及教师访问权限在提交时单独确认。

## 整理四个提交包

完成构建和验收后，在项目根目录运行下面的脚本。脚本提取当前源码并核对 ZIP 内文件与源码一致。

```powershell
powershell -ExecutionPolicy Bypass -File scripts/package-layers.ps1
```

| 文件 | 解压后的唯一顶层目录 |
| --- | --- |
| `view.zip` | `webapp/` |
| `controller.zip` | `controller/` |
| `service.zip` | `service/` |
| `dao.zip` | `dao/` |

把完整项目源码、`pom.xml`、`README.md`、`db/` 和这四个 ZIP 一起上传到个人 GitHub 仓库，四个 ZIP 放仓库根目录。公共 `model/` 留在完整源码中。提交截止时间以教师通知为准，提交仓库 URL 后确认教师能访问。

上传前检查 `.gitignore`，避免提交 `target/`、IDE 缓存、第三方 JAR、JDK、Tomcat 和真实连接密码。建议附上登录页与课程页截图，截图中不包含 Cookie、会话标识或真实个人信息。
