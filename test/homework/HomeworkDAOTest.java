package homework;

import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class HomeworkDAOTest {
    private static void require(boolean condition) {
        if (!condition) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("homework-db");
        var file = dir.resolve("data/homework.db");
        try {
            var dao = new HomeworkDAO(file);
            dao.initDatabase();
            require(dao.getAllHomework().isEmpty());
            var deadline = LocalDateTime.of(2027, 1, 10, 23, 59);
            var first = new Homework(0, "英语", "What's new?", deadline, "中文备注", false);
            var other = new Homework(0, "数学", "练习", deadline, "", true);
            dao.addHomework(first);
            dao.addHomework(other);
            require(first.getId() > 0 && other.getId() > first.getId());

            var reopened = new HomeworkDAO(file);
            reopened.initDatabase();
            var rows = reopened.getAllHomework();
            require(rows.size() == 2 && rows.get(1).isCompleted());
            var saved = rows.getFirst();
            require(saved.getTitle().equals(first.getTitle()) && saved.getDeadline().equals(deadline));
            require(saved.getRemark().equals("中文备注") && !saved.isCompleted());
            saved.setTitle("改题");
            saved.setCourseName("物理");
            saved.setDeadline(deadline.plusDays(1));
            saved.setRemark("");
            reopened.updateHomework(saved);
            reopened.updateCompleted(saved.getId(), true);
            var changed = dao.getAllHomework().getFirst();
            require(changed.isCompleted() && changed.getTitle().equals("改题"));
            require(changed.getCourseName().equals("物理") && changed.getRemark().isEmpty());
            require(changed.getDeadline().equals(deadline.plusDays(1)));
            dao.updateCompleted(saved.getId(), false);
            require(!reopened.getAllHomework().getFirst().isCompleted());
            dao.deleteHomework(saved.getId());
            try {
                dao.updateHomework(saved);
                throw new AssertionError("已删除的作业不应更新成功");
            } catch (SQLException expected) {
                require(reopened.getAllHomework().getFirst().getId() == other.getId());
            }
            dao.deleteHomework(other.getId());
            reopened.initDatabase();
            require(reopened.getAllHomework().isEmpty());
            System.out.println("SQLite CRUD and reopen PASS");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(file.getParent());
            Files.deleteIfExists(dir);
        }
    }
}
