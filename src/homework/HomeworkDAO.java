package homework;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public final class HomeworkDAO {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private final Path file;

    public HomeworkDAO() {
        this(Path.of("data", "homework.db"));
    }

    HomeworkDAO(Path file) {
        this.file = file.toAbsolutePath();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file);
    }

    public void initDatabase() throws SQLException {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            throw new SQLException("无法创建数据目录：" + file.getParent(), e);
        }
        try (Connection db = getConnection(); Statement statement = db.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS homework (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        course_name TEXT NOT NULL,
                        title TEXT NOT NULL,
                        deadline TEXT NOT NULL,
                        remark TEXT,
                        completed INTEGER NOT NULL DEFAULT 0
                    )
                    """);
        }
    }

    public List<Homework> getAllHomework() throws SQLException {
        List<Homework> rows = new ArrayList<>();
        try (Connection db = getConnection();
             Statement query = db.createStatement();
             ResultSet rs = query.executeQuery("SELECT * FROM homework ORDER BY id")) {
            while (rs.next()) {
                rows.add(new Homework(rs.getInt("id"), rs.getString("course_name"),
                        rs.getString("title"), LocalDateTime.parse(rs.getString("deadline"), FORMAT),
                        rs.getString("remark"), rs.getBoolean("completed")));
            }
        } catch (DateTimeParseException e) {
            throw new SQLException("数据库中的截止时间格式错误：" + e.getParsedString(), e);
        }
        return rows;
    }

    private void bindFields(PreparedStatement sql, Homework item) throws SQLException {
        sql.setString(1, item.getCourseName());
        sql.setString(2, item.getTitle());
        sql.setString(3, FORMAT.format(item.getDeadline()));
        sql.setString(4, item.getRemark());
        sql.setBoolean(5, item.isCompleted());
    }

    public void addHomework(Homework item) throws SQLException {
        String insert = "INSERT INTO homework(course_name,title,deadline,remark,completed) VALUES(?,?,?,?,?) RETURNING id";
        try (Connection db = getConnection(); PreparedStatement sql = db.prepareStatement(insert)) {
            bindFields(sql, item);
            try (ResultSet result = sql.executeQuery()) {
                if (!result.next()) throw new SQLException("未返回新增作业编号。");
                item.setId(result.getInt(1));
            }
        }
    }

    public void updateHomework(Homework item) throws SQLException {
        String update = "UPDATE homework SET course_name=?, title=?, deadline=?, remark=?, completed=? WHERE id=?";
        try (Connection db = getConnection(); PreparedStatement sql = db.prepareStatement(update)) {
            bindFields(sql, item);
            sql.setInt(6, item.getId());
            executeChange(sql);
        }
    }

    public void updateCompleted(int id, boolean completed) throws SQLException {
        try (Connection db = getConnection();
             PreparedStatement sql = db.prepareStatement("UPDATE homework SET completed=? WHERE id=?")) {
            sql.setBoolean(1, completed);
            sql.setInt(2, id);
            executeChange(sql);
        }
    }

    public void deleteHomework(int id) throws SQLException {
        try (Connection db = getConnection();
             PreparedStatement sql = db.prepareStatement("DELETE FROM homework WHERE id=?")) {
            sql.setInt(1, id);
            executeChange(sql);
        }
    }

    private void executeChange(PreparedStatement sql) throws SQLException {
        if (sql.executeUpdate() != 1) {
            throw new SQLException("未能更改作业，请检查记录是否仍然存在。");
        }
    }
}
