package homework;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/** 一条课程作业。只保存完成标记，提醒状态根据截止时间动态计算。 */
public final class Homework {

    private static final Duration REMINDER_WINDOW = Duration.ofHours(24);

    private int id;
    private String courseName;
    private String title;
    private LocalDateTime deadline;
    private String remark;
    private boolean completed;

    /** 使用完整的作业信息创建对象，备注可以为空。 */
    public Homework(int id, String courseName, String title, LocalDateTime deadline,
                    String remark, boolean completed) {
        this.id = id;
        setCourseName(courseName);
        setTitle(title);
        setDeadline(deadline);
        this.remark = remark;
        this.completed = completed;
    }

    /** 每次读取时按当前时间重新判断，避免程序运行期间状态过时。 */
    public String getStatus() {
        return getStatus(LocalDateTime.now());
    }

    /** 按指定时间判断状态，方便在同一时刻检查多条作业或测试时间边界。 */
    String getStatus(LocalDateTime now) {
        if (completed) {
            return "已完成";
        }

        Duration remaining = Duration.between(now, deadline);
        if (remaining.isNegative() || remaining.isZero()) {
            return "已逾期";
        }
        // 比较完整时长，避免把剩余 24 小时零 1 分钟截断成 24 小时。
        if (remaining.compareTo(REMINDER_WINDOW) <= 0) {
            return "即将截止";
        }
        return "待完成";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = Objects.requireNonNull(courseName, "课程名称不能为空");
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = Objects.requireNonNull(title, "作业名称不能为空");
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = Objects.requireNonNull(deadline, "截止时间不能为空");
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
