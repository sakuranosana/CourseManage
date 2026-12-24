# CourseManage · 课程作业与截止日期管理系统

CourseManage 是一款用 JavaFX 编写的桌面应用。打开程序就能看到各门课程尚未完成的作业，截止时间越早，排列越靠前。作业保存在本机的 SQLite 数据库中，无需登录。

[快速开始](#快速开始) · [管理作业](#管理作业) · [截止时间与统计](#截止时间与统计) · [数据与备份](#数据与备份) · [常见问题](#常见问题) · [运行测试](#运行测试)

![主窗口示例，展示作业统计、课程和状态筛选以及按截止时间排列的作业列表](docs/main-window.png)

## 快速开始

如果已经配置好 JDK 和 JavaFX，双击项目根目录的 [run.cmd](run.cmd) 即可启动。首次运行会自动创建空数据库，截图中的作业仅供演示。

### 获取源码

已有项目文件可以跳过这一步。首次下载可直接[获取主分支 ZIP 压缩包](https://github.com/sakuranosana/CourseManage/archive/refs/heads/main.zip)并解压，或使用 Git 获取源码。

```powershell
git clone https://github.com/sakuranosana/CourseManage.git
Set-Location .\CourseManage
```

### 配置 Windows 环境

项目已在 Windows 64 位环境下使用 JDK 26.0.1 和 JavaFX SDK 25.0.5.1 验证。仓库已包含 SQLite JDBC 3.49.1.0，无需单独安装数据库、Maven 或 Gradle。

1. 安装 JDK，将其 `bin` 目录加入 `Path`。在 PowerShell 中运行 `java -version` 和 `javac -version`，确认两条命令都能显示版本号。
2. 解压 Windows 版 JavaFX SDK，保留完整目录。找到包含 `javafx.controls.jar` 的 `lib` 目录。
3. 在包含 `run.cmd` 的项目根目录打开 PowerShell，把下面的示例路径换成上一步找到的目录后运行。

```powershell
$env:PATH_TO_FX = 'C:\Java\javafx-sdk-25.0.5.1\lib'
.\run.cmd
```

脚本会自动编译源码、复制界面样式并启动程序。上面的 `$env:PATH_TO_FX` 仅在当前 PowerShell 窗口生效。要在以后的会话中双击启动，请将同一路径保存为 Windows 用户环境变量 `PATH_TO_FX`。

## 管理作业

想查看某门课在未来 24 小时内到期的作业，可以先选择课程，再选择“即将截止”。切换到“未完成”后，在默认排序下，已逾期的作业会排在最前面。

- **添加作业**　点击“添加作业”，输入课程和作业名称，选择截止日期与时间，按需填写备注。默认截止时间为当天 23:59。保存后，同一课程可直接从下拉框选择。
- **查看和修改**　双击作业或选中后按回车键查看详情。需要更改内容时，选中该行并点击“修改作业”。删除前会弹出确认窗口。
- **更新进度**　选中作业后点击“标记完成”。如果需要继续处理，可点击“恢复未完成”，程序会根据当前时间重新判断状态。
- **筛选和排序**　点击“重置”清除课程和状态筛选。点击表头可以更改组内顺序，未完成作业始终排在已完成作业前面。要恢复默认排序，选择“查看与筛选” → “按截止时间排序”。

## 截止时间与统计

窗口打开期间，程序每分钟更新状态、筛选结果和统计数量。已完成的作业始终显示为绿色。

| 列表状态 | 判断条件 |
| --- | --- |
| 🔴 已逾期 | 未完成，且已到或超过截止时间 |
| 🟠 即将截止 | 未完成，剩余时间大于 0 且不超过 24 小时 |
| 🔵 待完成 | 未完成，剩余时间超过 24 小时 |
| 🟢 已完成 | 已标记完成 |

顶部概览统计全部作业，列表标题旁的数字只统计当前筛选结果。以上图为例，5 项作业中有 1 项已完成，顶部“待完成”显示 4 项，其中包含 1 项已逾期、1 项即将截止和 2 项蓝色的待完成作业。

在“全部课程”下，选择 **未完成** 会显示上述 4 项，选择 **待完成** 只会显示蓝色的 2 项。

## 数据与备份

首次启动时，程序会在项目目录自动创建 `data/homework.db`。保存作业后即可关闭程序，下次启动时会重新加载。数据库已被 Git 忽略，克隆仓库不会带上个人作业。

备份时先关闭程序，再复制 `data/homework.db`。换电脑时，将备份放入新项目的 `data` 目录。如果目标目录已有同名文件，请先单独备份，避免覆盖现有作业。

## 常见问题

| 遇到的情况 | 检查方法 |
| --- | --- |
| 终端找不到 `javac` | 确认已安装完整 JDK，并将其 `bin` 目录加入 `Path`。重新打开 PowerShell 后执行 `javac -version`。 |
| 脚本提示设置 `PATH_TO_FX` | 运行 `Test-Path "$env:PATH_TO_FX\javafx.controls.jar"`，结果应为 `True`。注意路径末尾的 `lib`。 |
| 找不到 SQLite JDBC 驱动 | 检查项目的 `lib` 目录中是否有 `sqlite-jdbc-3.49.1.0.jar`。如果只下载了源代码文件，请获取完整仓库。 |
| 之前的作业没有显示 | 先点击“重置”清除筛选，再确认打开的是原项目目录里的 `run.cmd`。每份项目副本都有自己的 `data/homework.db`。 |

## 运行测试

在项目根目录执行以下命令。

| PowerShell 命令 | 检查内容 |
| --- | --- |
| `.\run.cmd test` | 作业状态与时间边界、SQLite 增删改查、重新连接后读取数据 |
| `.\run.cmd test-ui` | 表单校验、完成与恢复、排序、组合筛选、状态颜色和跨日刷新 |

数据库和界面测试使用临时数据库，不会修改个人作业。`test` 无需 JavaFX，`test-ui` 需要 JavaFX 和可用的桌面环境，运行时会短暂打开窗口。

## 源码导航

| 文件 | 职责 |
| --- | --- |
| [Main.java](src/homework/Main.java) | 程序入口、主窗口、排序、筛选、统计和定时刷新 |
| [Homework.java](src/homework/Homework.java) | 作业字段和截止状态判断 |
| [HomeworkDialog.java](src/homework/HomeworkDialog.java) | 添加与修改共用的表单及输入校验 |
| [HomeworkDAO.java](src/homework/HomeworkDAO.java) | 通过 JDBC 创建 SQLite 数据表并读写作业 |
| [main.css](src/homework/main.css) | 主窗口布局样式与状态颜色 |
| [test/homework](test/homework) | 实体、数据库及 JavaFX 界面测试 |
