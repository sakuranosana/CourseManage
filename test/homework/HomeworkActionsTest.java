package homework;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.util.function.Consumer;

/** 运行时会短暂打开主窗口和弹窗。 */
public class HomeworkActionsTest extends Application {
    private Parent root;
    private Throwable failure;

    private Button button(String text) {
        return root.lookupAll(".button").stream().filter(Button.class::isInstance)
                .map(Button.class::cast).filter(b -> text.equals(b.getText())).findFirst().orElseThrow();
    }

    private void dialog(String action, Consumer<DialogPane> check) {
        Platform.runLater(() -> {
            Window window = Window.getWindows().stream()
                    .filter(w -> w.getScene().getRoot() instanceof DialogPane).findFirst().orElseThrow();
            try {
                check.accept((DialogPane) window.getScene().getRoot());
                require(!window.isShowing());
            } catch (Throwable ex) {
                failure = ex;
                window.hide();
            }
        });
        button(action).fire();
        if (failure != null) throw new AssertionError(failure);
    }

    private static void require(boolean condition) {
        if (!condition) throw new AssertionError();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void start(Stage stage) {
        new Main().start(stage);
        root = stage.getScene().getRoot();
        Platform.runLater(() -> {
            try {
                TableView<Homework> table = (TableView<Homework>) root.lookup(".table-view");
                int before = table.getItems().size();
                require(button("修改作业").isDisabled());
                dialog("添加作业", pane -> {
                    Button save = (Button) pane.lookupButton(pane.getButtonTypes().getFirst());
                    save.fire();
                    require(pane.getScene().getWindow().isShowing());
                    ComboBox<String> course = (ComboBox<String>) pane.lookup(".combo-box");
                    require(course.getItems().size() == 4);
                    course.getEditor().setText("  物理  ");
                    TextField title = (TextField) pane.getContent().lookup("GridPane > .text-field");
                    title.setText("实验");
                    save.fire();
                });
                Homework added = table.getSelectionModel().getSelectedItem();
                require(table.getItems().size() == before + 1 && added.getCourseName().equals("物理"));
                require(added.getDeadline().toLocalTime().toString().equals("23:59"));
                button("标记完成").fire();
                require(added.isCompleted());
                dialog("修改作业", pane -> {
                    TextField title = (TextField) pane.getContent().lookup("GridPane > .text-field");
                    require(title.getText().equals("实验"));
                    title.setText("实验报告");
                    ((Button) pane.lookupButton(pane.getButtonTypes().getFirst())).fire();
                });
                Homework edited = table.getSelectionModel().getSelectedItem();
                require(edited.getId() == added.getId() && edited.getTitle().equals("实验报告") && edited.isCompleted());
                dialog("修改作业", pane -> {
                    ((TextField) pane.getContent().lookup("GridPane > .text-field")).clear();
                    ((Button) pane.lookupButton(pane.getButtonTypes().getLast())).fire();
                });
                require(edited.getTitle().equals("实验报告"));
                ComboBox<String> status = (ComboBox<String>) root.lookupAll(".combo-box").stream()
                        .filter(n -> "状态筛选".equals(n.getAccessibleText())).findFirst().orElseThrow();
                status.setValue("已完成");
                table.getSelectionModel().select(edited);
                button("恢复未完成").fire();
                require(!edited.isCompleted() && !table.getItems().contains(edited));
                button("重置").fire();
                table.getSelectionModel().select(edited);
                dialog("删除作业", pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
                require(table.getItems().contains(edited));
                dialog("删除作业", pane -> ((Button) pane.lookupButton(ButtonType.OK)).fire());
                require(table.getItems().size() == before && !table.getItems().contains(edited));
                System.out.println("PASS");
                Platform.exit();
            } catch (Throwable ex) {
                ex.printStackTrace();
                System.exit(1);
            }
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
