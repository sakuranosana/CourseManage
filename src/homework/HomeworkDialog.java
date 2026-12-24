package homework;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.List;

/** 添加和修改共用表单。保存时创建新对象，取消时原作业保持不变。 */
final class HomeworkDialog extends Dialog<Homework> {
    private final ComboBox<String> course = new ComboBox<>();
    private final TextField title = new TextField();
    private final DatePicker date = new DatePicker(LocalDate.now());
    private final Spinner<Integer> hour = new Spinner<>(0, 23, 23);
    private final Spinner<Integer> minute = new Spinner<>(0, 59, 59);
    private final TextArea remark = new TextArea();
    private final Label error = new Label();

    HomeworkDialog(Window owner, List<String> courses, Homework original, int id) {
        initOwner(owner);
        setTitle(original == null ? "添加作业" : "修改作业");
        course.getItems().setAll(courses);
        course.setEditable(true);
        course.setPromptText("选择已有课程或输入新课程");
        course.setMaxWidth(Double.MAX_VALUE);
        date.setEditable(false);
        date.setMaxWidth(Double.MAX_VALUE);
        if (original != null) {
            course.setValue(original.getCourseName());
            title.setText(original.getTitle());
            date.setValue(original.getDeadline().toLocalDate());
            hour.getValueFactory().setValue(original.getDeadline().getHour());
            minute.getValueFactory().setValue(original.getDeadline().getMinute());
            remark.setText(original.getRemark());
        }

        ButtonType save = new ButtonType("保存", ButtonBar.ButtonData.OK_DONE);
        DialogPane pane = getDialogPane();
        pane.setContent(createForm());
        pane.getButtonTypes().addAll(save, new ButtonType("取消", ButtonBar.ButtonData.CANCEL_CLOSE));
        pane.lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            if (!validateInput()) {
                event.consume();
            }
        });
        setResultConverter(button -> button == save
                ? new Homework(id, courseName(), title.getText().strip(),
                        date.getValue().atTime(hour.getValue(), minute.getValue()),
                        remark.getText().strip(), original != null && original.isCompleted())
                : null);
    }

    private GridPane createForm() {
        hour.setPrefWidth(85);
        minute.setPrefWidth(85);
        HBox time = new HBox(8, hour, new Label("时"), minute, new Label("分"));
        time.setAlignment(Pos.CENTER_LEFT);
        remark.setPrefColumnCount(25);
        remark.setPrefRowCount(4);
        remark.setWrapText(true);
        error.setStyle("-fx-text-fill: #b42318;");
        GridPane form = new GridPane();
        form.setPadding(new Insets(12));
        form.setHgap(16);
        form.setVgap(12);
        form.addRow(0, new Label("课程名称"), course);
        form.addRow(1, new Label("作业名称"), title);
        form.addRow(2, new Label("截止日期"), date);
        form.addRow(3, new Label("截止时间"), time);
        form.addRow(4, new Label("作业备注"), remark);
        form.add(error, 1, 5);
        return form;
    }

    private String courseName() {
        return course.getEditor().getText().strip();
    }

    private boolean validateInput() {
        if (courseName().isEmpty()) {
            error.setText("请选择或输入课程名称");
            course.requestFocus();
        } else if ("全部课程".equals(courseName())) {
            error.setText("“全部课程”用于筛选，请换一个课程名");
            course.requestFocus();
        } else if (title.getText().isBlank()) {
            error.setText("请输入作业名称");
            title.requestFocus();
        } else if (date.getValue() == null) {
            error.setText("请选择截止日期");
            date.requestFocus();
        } else {
            return true;
        }
        return false;
    }
}
