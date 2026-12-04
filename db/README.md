# 数据库准备

本项目使用独立运行的 MySQL 9.6.0 服务，数据库使用 UTF-8，应用通过 JDBC 连接。本机验收使用单独的 MySQL 实例和 3307 端口。换电脑时，从 MySQL 官方网站安装 MySQL Community Server 9.6 并启动服务，再执行下面的操作。以下通用示例使用默认 3306 端口，其他端口可在命令中用 `-P` 指定。

Maven 中声明的驱动为 `com.mysql:mysql-connector-j:9.6.0`，打包时自动进入 WAR 的 `WEB-INF/lib`。

## 建立实验数据

在项目根目录打开命令行，输入下面的命令。`-p` 会提示你在本机输入 MySQL 管理员密码。

```text
mysql --default-character-set=utf8mb4 -u root -p
```

从项目根目录启动 MySQL 客户端，进入 `mysql>` 后执行下面的命令。

```sql
source db/init.sql
```

脚本创建专门的 `course_system_lab1` 数据库和 `students`、`courses` 两张表。两位学生与四门课程均为指南给出的虚构数据。重复执行会恢复这些统一记录，包括将 `CS003` 的剩余名额恢复为 `0`，并保留其他记录。不要在其他实验项目使用的数据库里执行替代版本。

执行以下查询检查数据。

```sql
SELECT student_id, student_name FROM course_system_lab1.students ORDER BY student_id;
SELECT * FROM course_system_lab1.courses ORDER BY course_id;
```

应看到张三、李四两位学生，以及 CS001 至 CS004 四门课程。

## 创建应用专用账号

在 MySQL 中创建只读实验账号。把下面的占位密码换成你自己设置的密码，保存在本机，不提交到 GitHub。

```sql
CREATE USER 'course_lab1'@'localhost' IDENTIFIED BY 'REPLACE_WITH_LOCAL_PASSWORD';
GRANT SELECT ON course_system_lab1.* TO 'course_lab1'@'localhost';
```

若账号已存在，可直接使用已设置的密码。Web 应用只查询数据库，使用 `SELECT` 权限即可。验收时修改课程名额、恢复数据等操作，在自己的 MySQL 管理员窗口执行。

## 让 Tomcat 得到连接配置

在 IDEA 的 Tomcat 运行配置中找到 **Environment variables**，新增下面三个环境变量。这里的密码是占位值，实际填写刚才设置的应用专用账号密码。

```text
COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system_lab1?characterEncoding=UTF-8
COURSE_DB_USER=course_lab1
COURSE_DB_PASSWORD=REPLACE_WITH_LOCAL_PASSWORD
```

保存配置后，停止并重新启动 Tomcat。普通命令行启动时，先在同一个 PowerShell 窗口设置变量，再启动 Tomcat。

```powershell
$env:COURSE_DB_URL = 'jdbc:mysql://localhost:3306/course_system_lab1?characterEncoding=UTF-8'
$env:COURSE_DB_USER = 'course_lab1'
$env:COURSE_DB_PASSWORD = 'REPLACE_WITH_LOCAL_PASSWORD'
# 在这个窗口运行你安装的 Tomcat 的 bin/catalina.bat run。
```

连接地址和账号密码只由 DAO 从环境变量读取，源码里没有真实连接凭证。修改变量后需要重新启动 Tomcat 对应进程。

## 检查真实数据库连接

先用应用专用账号连接 MySQL，输入该账号的本机密码。

```text
mysql --default-character-set=utf8mb4 -h localhost -u course_lab1 -p course_system_lab1
```

执行 `SELECT COUNT(*) FROM courses;` 应得到 `4`。然后启动网页，用 `20260001 / demo123` 登录，课程列表应有三门。DAO 查询全部四门，Service 过滤掉剩余名额为 `0` 的 CS003。

用管理员账号将 CS003 的 `remaining` 改为 `1` 后刷新网页，应出现该课程。复检后改回 `0`。

```sql
UPDATE course_system_lab1.courses SET remaining = 1 WHERE course_id = 'CS003';
-- 观察网页后恢复统一数据。
UPDATE course_system_lab1.courses SET remaining = 0 WHERE course_id = 'CS003';
```

停止自己本机的 MySQL 服务后，登录或已登录的课程查询应返回 HTTP 500。恢复服务后可重新登录并查询。程序每次查询都打开数据库连接，数据库失败时会返回错误。
