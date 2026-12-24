package homework;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** 课程作业与截止日期管理系统的主窗口。 */
public class Main extends Application {
    private static final DateTimeFormatter DEADLINE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String ALL_COURSES = "全部课程";
    private static final String ALL_STATUSES = "全部状态";

    private final VBox overview = new VBox(18);
    private final ObservableList<Homework> homeworkList = FXCollections.observableArrayList();
    private final FilteredList<Homework> filteredList = new FilteredList<>(homeworkList);
    private final TableView<Homework> table = new TableView<>();
    private final ComboBox<String> courseFilter = new ComboBox<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final MenuButton taskMenu = new MenuButton("作业管理");
    private final TableColumn<Homework, String> deadlineColumn = createColumn(
            "截止时间", 235, homework -> homework.getDeadline().format(DEADLINE_FORMAT));

    private final HomeworkDAO dao;

    public Main() {
        this(new HomeworkDAO());
    }

    Main(HomeworkDAO dao) {
        this.dao = dao;
    }

    /** 启动 JavaFX，由框架调用 start 方法创建主窗口。 */
    public static void main(String[] args) {
        launch(args);
    }

    /** 上方显示概览，中间展示作业，下方集中放置操作按钮。 */
    @Override
    public void start(Stage stage) {
        LocalDateTime now = LocalDateTime.now();
        try {
            dao.initDatabase();
            homeworkList.setAll(dao.getAllHomework());
        } catch (SQLException e) {
            showDatabaseError("无法打开作业数据库", e);
            javafx.application.Platform.exit();
            return;
        }

        BorderPane root = new BorderPane();
        root.getStyleClass().add("main-window");
        overview.getChildren().setAll(createHeader(now), createStatistics());
        BorderPane.setMargin(overview, new Insets(0, 0, 16, 0));
        root.setTop(overview);
        root.setCenter(new VBox(createToolbar(), createTable()));
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setBottom(createActions());

        Scene scene = new Scene(root, 960, 626);
        var stylesheet = Main.class.getResource("main.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
        stage.setTitle("课程作业与截止日期管理系统");
        stage.setMinWidth(780);
        stage.setMinHeight(510);
        stage.setScene(scene);
        stage.show();
    }

    /** 菜单与界面上的同名操作共用处理方法。 */
    private HBox createHeader(LocalDateTime now) {
        Label title = new Label("我的作业");
        title.getStyleClass().add("title");
        MenuItem byCourse = new MenuItem("按课程筛选");
        byCourse.setOnAction(event -> courseFilter.show());
        MenuItem byStatus = new MenuItem("按状态筛选");
        byStatus.setOnAction(event -> statusFilter.show());
        MenuItem byDeadline = new MenuItem("按截止时间排序");
        byDeadline.setOnAction(event -> sortByDeadline());
        MenuItem reset = new MenuItem("清除筛选条件");
        reset.setOnAction(event -> clearFilters());
        MenuButton view = new MenuButton("查看与筛选", null, byCourse, byStatus, byDeadline, reset);

        Label date = new Label(now.format(DateTimeFormatter.ofPattern("yyyy年M月d日  EEEE", Locale.CHINA)));
        date.getStyleClass().add("date");
        HBox header = new HBox(12, title, taskMenu, view, spacer(), date);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** 概览始终统计全部作业。已逾期的作业也属于待完成。 */
    private HBox createStatistics() {
        int completed = 0;
        int overdue = 0;
        for (Homework homework : homeworkList) {
            if (homework.isCompleted()) {
                completed++;
            } else if ("已逾期".equals(homework.getStatus())) {
                overdue++;
            }
        }
        int total = homeworkList.size();
        return new HBox(14,
                statistic("全部作业", total, "blue", "M5 3 H19 V21 H5 Z M9 8 H15 M9 12 H15 M9 16 H13"),
                statistic("待完成", total - completed, "orange", "M12 3 A9 9 0 1 1 11.99 3 M12 7 V12 L15 14"),
                statistic("已完成", completed, "green", "M12 3 A9 9 0 1 1 11.99 3 M8 12 L11 15 L16 9"),
                statistic("已逾期", overdue, "red", "M12 3 A9 9 0 1 1 11.99 3 M12 7 V13 M12 16 V16.2"));
    }

    private HBox statistic(String name, int count, String color, String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        Label symbol = new Label("", icon);
        symbol.getStyleClass().addAll("symbol", color);
        Label number = new Label(String.valueOf(count));
        number.getStyleClass().add("number");
        Label caption = new Label(name);
        caption.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caption, Priority.ALWAYS);
        HBox card = new HBox(10, symbol, caption, number);
        card.getStyleClass().add("statistic");
        card.setPrefWidth(0);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    /** 课程下拉框从当前作业中提取课程名，同一课程只显示一次。 */
    private HBox createToolbar() {
        courseFilter.setAccessibleText("课程筛选");
        statusFilter.setAccessibleText("状态筛选");
        refreshCourses();
        statusFilter.getItems().addAll(ALL_STATUSES, "未完成", "已完成", "已逾期", "即将截止");
        clearFilters();
        courseFilter.setOnAction(event -> filterHomework());
        statusFilter.setOnAction(event -> filterHomework());

        Label heading = new Label("作业列表");
        heading.getStyleClass().add("heading");
        Label preview = new Label("关闭后不保存");
        preview.getStyleClass().add("preview");
        Button reset = new Button("重置");
        reset.setOnAction(event -> clearFilters());
        HBox toolbar = new HBox(12, heading, preview, spacer(), courseFilter, statusFilter, reset);
        toolbar.getStyleClass().add("toolbar");
        return toolbar;
    }

    /** 课程与状态同时匹配才显示，筛选不会移除原集合中的作业。 */
    private void filterHomework() {
        String course = courseFilter.getValue();
        String status = statusFilter.getValue();
        filteredList.setPredicate(homework -> {
            boolean matchesCourse = ALL_COURSES.equals(course) || homework.getCourseName().equals(course);
            boolean matchesStatus = ALL_STATUSES.equals(status) || homework.getStatus().equals(status)
                    || ("未完成".equals(status) && !homework.isCompleted());
            return matchesCourse && matchesStatus;
        });
    }

    private void clearFilters() {
        courseFilter.setValue(ALL_COURSES);
        statusFilter.setValue(ALL_STATUSES);
    }

    private void sortByDeadline() {
        deadlineColumn.setSortType(TableColumn.SortType.ASCENDING);
        table.getSortOrder().clear();
        table.getSortOrder().add(deadlineColumn);
    }

    /** 用排序视图承接表头点击事件，保留原始示例的顺序。 */
    private TableView<Homework> createTable() {
        SortedList<Homework> sortedList = new SortedList<>(filteredList);
        sortedList.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedList);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("没有符合筛选条件的作业"));
        table.getColumns().add(createColumn("课程名称", 200, Homework::getCourseName));
        table.getColumns().add(createColumn("作业名称", 295, Homework::getTitle));
        table.getColumns().add(deadlineColumn);
        TableColumn<Homework, String> status = createColumn("作业状态", 155, Homework::getStatus);
        status.setCellFactory(column -> createStatusCell());
        table.getColumns().add(status);

        table.setRowFactory(view -> {
            TableRow<Homework> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                    showDetails();
                }
            });
            return row;
        });
        table.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                showDetails();
            }
        });
        return table;
    }

    private TableColumn<Homework, String> createColumn(String title, int width, Function<Homework, String> value) {
        TableColumn<Homework, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    /** 表格滚动时会复用单元格，空行需要清除上一次的状态标签。 */
    private TableCell<Homework, String> createStatusCell() {
        return new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                String color = switch (status) {
                    case "已逾期" -> "red";
                    case "即将截止" -> "orange";
                    case "已完成" -> "green";
                    default -> "blue";
                };
                badge.setText(status);
                badge.getStyleClass().setAll("label", "badge", color);
                setGraphic(badge);
            }
        };
    }

    private List<String> courses() {
        return homeworkList.stream().map(Homework::getCourseName).distinct().toList();
    }

    private void refreshCourses() {
        String previous = courseFilter.getValue();
        var names = courses();
        courseFilter.getItems().setAll(ALL_COURSES);
        courseFilter.getItems().addAll(names);
        courseFilter.setValue(names.contains(previous) ? previous : ALL_COURSES);
    }

    private void showDatabaseError(String message, SQLException error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("数据库错误");
        alert.setHeaderText(message);
        alert.setContentText(error.getMessage());
        alert.showAndWait();
    }

    @FunctionalInterface
    private interface Change {
        void run() throws SQLException;
    }

    private void saveAndReload(Change change, Homework target, boolean added) {
        try {
            change.run();
        } catch (SQLException e) {
            showDatabaseError("作业保存失败", e);
            return;
        }
        try {
            homeworkList.setAll(dao.getAllHomework());
        } catch (SQLException e) {
            showDatabaseError("已保存，但列表刷新失败，请重新打开程序", e);
            return;
        }
        overview.getChildren().set(1, createStatistics());
        refreshCourses();
        filterHomework();
        table.getSelectionModel().clearSelection();
        if (target == null) return;
        // 重新查询后对象已更换，按数据库主键恢复选择。
        homeworkList.stream().filter(h -> h.getId() == target.getId()).findFirst().ifPresent(row -> {
            if (added && !filteredList.contains(row)) clearFilters();
            if (filteredList.contains(row)) {
                table.getSelectionModel().select(row);
                table.scrollTo(row);
            }
        });
    }

    private void editHomework(Homework original) {
        int id = original == null ? 0 : original.getId();
        new HomeworkDialog(table.getScene().getWindow(), courses(), original, id).showAndWait().ifPresent(saved -> {
            if (original == null) {
                saveAndReload(() -> dao.addHomework(saved), saved, true);
            } else {
                saveAndReload(() -> dao.updateHomework(saved), saved, false);
            }
        });
    }

    private void deleteHomework(Homework selected) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(table.getScene().getWindow());
        confirm.setTitle("删除作业");
        confirm.setHeaderText("确定删除《" + selected.getTitle() + "》吗？");
        confirm.setContentText(selected.getCourseName() + "　" + selected.getDeadline().format(DEADLINE_FORMAT));
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            saveAndReload(() -> dao.deleteHomework(selected.getId()), null, false);
        }
    }

    private void toggleCompleted(Homework selected) {
        saveAndReload(() -> dao.updateCompleted(selected.getId(), !selected.isCompleted()), selected, false);
    }

    private HBox createActions() {
        var selection = table.getSelectionModel().selectedItemProperty();
        HBox actions = new HBox(12);
        Button details = new Button("查看详情");
        details.setOnAction(event -> showDetails());
        details.disableProperty().bind(selection.isNull());
        addAction(actions, details);
        taskMenu.getItems().add(new SeparatorMenuItem());
        Button add = new Button("添加作业");
        add.getStyleClass().add("primary");
        add.setOnAction(event -> editHomework(null));
        addAction(actions, add);
        Button edit = new Button("修改作业");
        edit.setOnAction(event -> editHomework(selection.get()));
        Button delete = new Button("删除作业");
        delete.setOnAction(event -> deleteHomework(selection.get()));
        Button toggle = new Button("标记完成");
        selection.addListener((obs, old, item) ->
                toggle.setText(item != null && item.isCompleted() ? "恢复未完成" : "标记完成"));
        toggle.setOnAction(event -> toggleCompleted(selection.get()));
        for (Button button : List.of(edit, delete, toggle)) {
            button.disableProperty().bind(selection.isNull());
            addAction(actions, button);
        }
        Label hint = new Label("双击作业查看详情");
        hint.getStyleClass().add("hint");
        actions.getChildren().addAll(spacer(), hint);
        actions.getStyleClass().add("actions");
        return actions;
    }

    /** 让菜单项和对应的按钮保持相同的可用状态与行为。 */
    private void addAction(HBox actions, Button button) {
        actions.getChildren().add(button);
        MenuItem item = new MenuItem();
        item.textProperty().bind(button.textProperty());
        item.disableProperty().bind(button.disabledProperty());
        item.setOnAction(event -> button.fire());
        taskMenu.getItems().add(item);
    }

    /** 在只读窗口中显示所选作业的完整信息，包括表格未展示的备注。 */
    private void showDetails() {
        Homework selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Alert dialog = new Alert(Alert.AlertType.NONE, "", ButtonType.CLOSE);
        dialog.initOwner(table.getScene().getWindow());
        dialog.setTitle("作业详情");
        dialog.setHeaderText(selected.getTitle());
        dialog.setContentText("课程名称　" + selected.getCourseName()
                + "\n截止时间　" + selected.getDeadline().format(DEADLINE_FORMAT)
                + "\n作业状态　" + selected.getStatus()
                + "\n作业备注　" + selected.getRemark());
        dialog.showAndWait();
    }

    private Region spacer() {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        return space;
    }
}
