package homework;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;

/** 通过临时数据库验证排序和时间变化，不读写用户的作业。 */
public class HomeworkDeadlineTest extends Application {
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 10, 12, 0);
    private Parent root;
    private TableView<Homework> table;

    @Override
    @SuppressWarnings("unchecked")
    public void start(Stage stage) throws Exception {
        var dir = Files.createTempDirectory("homework-deadline");
        var file = dir.resolve("test.db");
        dir.toFile().deleteOnExit();
        file.toFile().deleteOnExit();
        var dao = new HomeworkDAO(file);
        dao.initDatabase();
        // 故意打乱截止时间。第 3、4 条同时到期，第 2 条最早到期但已完成。
        dao.addHomework(new Homework(0, "数学", "明日习题", NOW.plusHours(25), "", false));
        dao.addHomework(new Homework(0, "英语", "听力", NOW.minusHours(3), "", true));
        dao.addHomework(new Homework(0, "数学", "练习", NOW.plusHours(1), "", false));
        dao.addHomework(new Homework(0, "英语", "作文", NOW.plusHours(1), "", false));
        dao.addHomework(new Homework(0, "数学", "测验", NOW.minusHours(2), "", false));

        Main app = new Main(dao);
        app.start(stage);
        root = stage.getScene().getRoot();
        table = (TableView<Homework>) root.lookup(".table-view");
        try {
            checkSorting();
            checkTimeFilters(app);
            System.out.println("Homework deadline, filters and statistics PASS");
        } finally {
            stage.close();
        }
    }

    private void checkSorting() {
        expectIds(5, 3, 4, 1, 2);
        // 手动切换表头排序时，已完成的作业仍应排在最后。
        var deadline = table.getSortOrder().getFirst();
        deadline.setSortType(TableColumn.SortType.DESCENDING);
        expectIds(1, 3, 4, 5, 2);
        deadline.setSortType(TableColumn.SortType.ASCENDING);
        table.getSelectionModel().selectFirst();
        click("标记完成");
        expectIds(3, 4, 1, 2, 5);
        click("恢复未完成");
        expectIds(5, 3, 4, 1, 2);
    }

    private void checkTimeFilters(Main app) {
        app.refreshTime(NOW);
        expectBadge("已逾期", "red");
        expectBadge("即将截止", "orange");
        expectBadge("待完成", "blue");
        expectBadge("已完成", "green");
        filter("课程筛选", "数学");
        filter("状态筛选", "未完成");
        expectIds(5, 3, 1);
        filter("状态筛选", "待完成");
        expectIds(1);
        filter("状态筛选", "即将截止");
        expectIds(3);
        expectCounts("5", "4", "1", "1");

        table.getSelectionModel().selectFirst();
        app.refreshTime(NOW.plusMinutes(59));
        if (table.getSelectionModel().getSelectedIndex() != 0) {
            throw new AssertionError("仍符合筛选的作业应保留选中状态");
        }
        // 第 3、4 条同时逾期，第 1 条恰好剩余 24 小时，替换了筛选结果中的第 3 条。
        app.refreshTime(NOW.plusHours(1));
        expectIds(1);
        expectBadge("即将截止", "orange");
        if (table.getSelectionModel().getSelectedItem() != null) {
            throw new AssertionError("原作业移出筛选结果后不应自动选中其他作业");
        }
        expectCounts("5", "4", "1", "3");
        filter("状态筛选", "已逾期");
        expectIds(5, 3);
        click("重置");
        expectIds(5, 3, 4, 1, 2);
        app.refreshTime(NOW.plusDays(2));
        expectCounts("5", "4", "1", "4");
        if (!((Label) root.lookup(".date")).getText().startsWith("2027年1月12日")) {
            throw new AssertionError("跨日后应更新顶部日期");
        }
    }

    private void expectBadge(String status, String color) {
        root.applyCss();
        root.layout();
        boolean found = table.lookupAll(".badge").stream()
                .anyMatch(node -> node instanceof Label label && status.equals(label.getText())
                        && label.getStyleClass().contains(color));
        if (!found) throw new AssertionError("未显示正确的状态颜色 " + status + " " + color);
    }

    private void expectIds(Integer... expected) {
        var ids = table.getItems().stream().map(Homework::getId).toList();
        if (!ids.equals(List.of(expected))) {
            throw new AssertionError("预期作业顺序 " + List.of(expected) + "，实际 " + ids);
        }
    }

    private void expectCounts(String... expected) {
        var counts = root.lookupAll(".statistic .number").stream()
                .map(node -> ((Label) node).getText()).toList();
        if (!counts.equals(List.of(expected))) {
            throw new AssertionError("预期概览 " + List.of(expected) + "，实际 " + counts);
        }
    }

    private void filter(String name, String value) {
        var control = (ComboBox<?>) root.lookupAll(".combo-box").stream()
                .filter(node -> name.equals(node.getAccessibleText())).findFirst().orElseThrow();
        int index = control.getItems().indexOf(value);
        if (index < 0) throw new AssertionError("缺少筛选项 " + value);
        control.getSelectionModel().select(index);
    }

    private void click(String text) {
        root.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> text.equals(button.getText())).findFirst().orElseThrow().fire();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
