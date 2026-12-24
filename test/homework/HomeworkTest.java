package homework;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 第二阶段控制台示例，直接运行 main 方法即可检查作业信息和状态。 */
public class HomeworkTest {
    // 固定判断时间，避免运行测试时的时间变化影响边界结果。
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 10, 12, 0);
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        showExamples();
        testDeadlineBoundaries();
        testHomeworkChanges();
        System.out.println("作业信息和状态检查全部通过。");
    }

    /** 展示四种状态，已完成的作业即使过了截止时间也保持已完成。 */
    private static void showExamples() {
        System.out.println("判断时间：" + NOW.format(FORMAT));
        showAndCheck(new Homework(1, "高等数学", "课后习题", NOW.minusDays(1), "第五章", false), "已逾期");
        showAndCheck(new Homework(2, "Java程序设计", "实验报告", NOW.plusHours(4), "第三次实验", false), "即将截止");
        showAndCheck(new Homework(3, "大学英语", "英语作文", NOW.plusDays(2), "150词", false), "待完成");
        showAndCheck(new Homework(4, "数据结构", "链表实验", NOW.minusHours(2), "已提交", true), "已完成");
    }

    private static void showAndCheck(Homework homework, String expectedStatus) {
        String status = homework.getStatus(NOW);
        System.out.printf("%d. %s | %s | 截止时间：%s | 备注：%s | %s%n",
                homework.getId(), homework.getCourseName(), homework.getTitle(),
                homework.getDeadline().format(FORMAT), homework.getRemark(), status);
        check(homework.getTitle(), expectedStatus, status);
    }

    /** 用同一份作业模拟时间推移，检查状态是否会自动变化。 */
    private static void testDeadlineBoundaries() {
        Homework homework = new Homework(5, "高等数学", "练习题", NOW, "", false);
        check("剩余24小时零1秒", "待完成", homework.getStatus(NOW.minusHours(24).minusSeconds(1)));
        check("恰好剩余24小时", "即将截止", homework.getStatus(NOW.minusHours(24)));
        check("剩余1秒", "即将截止", homework.getStatus(NOW.minusSeconds(1)));
        check("到达截止时间", "已逾期", homework.getStatus(NOW));
    }

    /** 验证字段读写，以及按系统当前时间判断完成和恢复后的状态。 */
    private static void testHomeworkChanges() {
        Homework homework = new Homework(6, "大学英语", "听力", NOW, "", false);
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        homework.setId(7);
        homework.setCourseName("Java程序设计");
        homework.setTitle("课程设计");
        homework.setDeadline(yesterday);
        homework.setRemark("提交源代码");
        homework.setCompleted(true);
        check("作业编号", 7, homework.getId());
        check("课程名称", "Java程序设计", homework.getCourseName());
        check("作业名称", "课程设计", homework.getTitle());
        check("截止时间", yesterday, homework.getDeadline());
        check("作业备注", "提交源代码", homework.getRemark());
        check("完成标记", true, homework.isCompleted());
        check("标记完成", "已完成", homework.getStatus());
        homework.setCompleted(false);
        check("恢复未完成", "已逾期", homework.getStatus());
    }

    private static void check(String item, Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(item + "：预期为“" + expected + "”，实际为“" + actual + "”");
        }
    }
}
