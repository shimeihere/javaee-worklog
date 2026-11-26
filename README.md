# 周览 Worklog · 企业日报周报与项目看板系统（JavaEE 版）

> 课程作业版：把原型（Spring Boot 3 + Vue 3 + MyBatis-Plus，见 `D:\IDEA_experience\Worklog`）
> 按老师要求的「纯手工 JavaEE」技术栈一比一复刻业务与界面。

> **刚 clone 下来？三步就能跑起来：**
> ① `mysql -uroot -p你的密码 --default-character-set=utf8mb4 < sql/init.sql`（建库 + 灌演示数据，
> 或者直接双击 `db-reset.bat`）；② 把 `src/main/resources/druid.properties` 里的密码改成你自己的；
> ③ `mvn clean package`，把 `target/Worklog.war` 丢进 Tomcat 9 的 `webapps`。
>
> **演示数据不会过期。** `init.sql` 里没有一个写死的日期，日报周报都用 `CURDATE()` / `DATE_SUB()` 现算 ——
> **哪一天导入，生成的就是哪一天的数据**：本周工作日已交、上周有缺交、超期项目落在今天左侧。
> 所以 clone 之后导入即可，不需要手工改数据；库放久了觉得"过期"，重跑一次 `db-reset.bat` 即可（详见第六节）。

技术栈（硬性约束，一条都不许破）：

| 层 | 用的东西 | 明确禁止 |
|---|---|---|
| 视图 | JSP + JSTL + 手写 CSS + ECharts 5.5.1（本地 js） | Thymeleaf、Vue、Element Plus |
| 控制 | 原生 `HttpServlet`（20 个），全部在 `web.xml` 注册 | `@WebServlet` 等任何注解配置 |
| 数据 | 原生 JDBC：`Connection` / `PreparedStatement` / `ResultSet` + Druid 连接池 | MyBatis、JPA、Hibernate、JdbcTemplate |
| 容器 | 外部 Tomcat 9（`D:\Tomcat_9`，8080），打 `Worklog.war` | 内嵌 Tomcat、Spring Boot |
| 依赖 | `javax.servlet-api` 4.0.1（provided）、jstl 1.2、Druid 1.2.20、mysql-connector-j 8.0.33、fastjson 1.2.83 | jakarta.*、Spring 全家桶 |

---

## 一、和原型的功能对照

| 原型（Vue + Spring Boot） | 本工程（JavaEE） | 说明 |
|---|---|---|
| `/login` 登录页（渐变左栏 + 账号卡） | `login.jsp` | 同一套 D2 设计令牌（#f7f6f3 / #3f4a5a / #7a6a93 / #b99a7a） |
| `/workbench` 工作台 | `/workbench` | 四个角色四种内容（员工 / 负责人 / 高管 / 管理员） |
| `/reports/daily` 日报填报 | `/report/list`、`/report/edit`、`/report/save` | 草稿 / 提交 / 撤回 / 删除，事务 + 状态条件防并发 |
| 日报日历（`ReportCalendar` 组件） | `/report/calendar` | 自己算月历网格，色块表示 已提交 / 草稿 / 逾期 |
| `/reports/weekly` 周报填报 | `/weekly/list`、`/weekly/edit`、`/weekly/save` | 一周一份，`start_date` 恒为周一 |
| `/reports/summary` 汇总中心 | `/summary` | 四维度（人 / 部门 / 项目 / 日）+ 日期区间 + 关键字 + 下钻 + CSV 导出 |
| `/dashboard` 数据看板 | `/board` | 趋势折线、部门横向柱、项目环形、工时排行（服务端算坐标，内联 SVG） |
| —— | `/mine` 我的看板 | 员工视角，只有两块：可拖拽的项目时间线（还剩几天）+ 我的日报周报（就地展开看正文） |
| 消息中心 + 催报 | `/message` | 负责人在工作台「今日未交」弹窗内一键催报，同一天不重复打扰 |
| 个人中心 | `/profile` | 档案 + 改密码 |
| 系统设置（用户/部门/项目/审计） | `/admin/users`、`/admin/depts`、`/admin/projects`、`/admin/audit` | 全 CRUD + 操作审计留痕 |
| JWT + 拦截器鉴权 | session + 手写 `AuthFilter` | 课程要求手写过滤器防越权 |
| 附件上传 | **未做**（见"已知取舍"） | 需要 multipart + 文件落盘，优先级低于大盘与后台 |

---

## 二、四角色权限矩阵（`AuthFilter` 一张表说了算）

| 模块 | EMPLOYEE 员工 | DEPT_LEADER 负责人 | EXECUTIVE 高管 | ADMIN 管理员 |
|---|---|---|---|---|
| `/workbench`、`/message`、`/profile` | ✅ | ✅ | ✅ | ✅ |
| `/report/*`（日报） | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/weekly/*`（周报） | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/summary`、`/board` | ❌ 403 | ✅（仅本部门） | ✅（全公司） | ❌ 403 |
| `/mine` 我的看板 | ✅（只看自己） | ✅（只看自己） | ❌ 403 | ❌ 403 |
| `/admin/*` | ❌ 403 | ❌ 403 | ❌ 403 | ✅ |

- 菜单是**服务端**按角色渲染（`head.jspf` 里的 `c:if`），无权限的菜单不会出现在 HTML 里；
- 数据范围在服务端从 session 取 `deptId`，URL 上不带部门参数，改地址也拿不到别部门的数据；
- 管理员**看不到任何业务数据**（防内部泄密），只能做系统维护；
- `/board` 与 `/mine` 是两张不同的表：前者看「组织」（全公司 / 本部门的提交率与排行），后者看「自己」
  （我参与的项目还剩几天、我的日报周报）。员工没有组织级权限，但项目进度本来就该他自己看得见，
  所以单开一页只读自己的数据，而不是把 `/board` 的权限放给员工。

登录后落地页：员工 → 工作台，负责人 → 汇总中心，高管 → 数据看板，管理员 → 用户管理。

测试账号（密码统一 `123456`，`zhouxin` 是禁用账号用于验证拦截）：

| 账号 | 姓名 | 角色 | 部门 |
|---|---|---|---|
| boss | 周明远 | EXECUTIVE | — |
| liyue | 李悦 | DEPT_LEADER | 技术中心 |
| chenxi | 陈曦 | DEPT_LEADER | 产品设计部 |
| yulan | 于岚 | DEPT_LEADER | 质量保障部 |
| wangfan / zhaolin | 王帆 / 赵琳 | EMPLOYEE | 技术中心 |
| sunqi / zhouyang | 孙琪 / 周洋 | EMPLOYEE | 产品设计部 |
| chenjia | 陈嘉 | EMPLOYEE | 质量保障部 |
| zhouxin | 周欣 | EMPLOYEE（已禁用） | 市场运营部 |
| admin | 张启明 | ADMIN | — |

---

## 三、目录结构

```
Worklog/
├─ pom.xml                      # war 打包，finalName=Worklog，JDK 8 语法级别
├─ package-Worklog.bat          # 双击：mvn clean package
├─ deploy-Worklog.bat           # 双击：拷贝 war 到 D:\Tomcat_9\webapps 并启动
├─ db-reset.bat                 # 双击：重灌演示数据（答辩前跑一次，见第六节）
├─ db-reset.sh                  # 同上，macOS / Linux / Git Bash 版
├─ sql/
│  ├─ init.sql                  # 建库 worklog + 8 张表 + 演示数据（日期相对 CURDATE()）
│  ├─ refresh-demo-date.sql     # 保留数据，只把日期整体平移到今天（可选）
│  └─ backup_before_v3.sql      # 改造前的旧库备份（4 张表版本）
├─ screenshots/                 # 各角色主要页面实拍（15 张）
└─ src/main/
   ├─ java/com/example/report/
   │  ├─ entity/                # User Department Project DailyReport WeeklyReport SysMessage AuditLog
   │  ├─ dto/                   # ReportRow WeeklyRow SummaryRow UserRow StatItem DeptNode CalendarDay
   │  │                         # MessageRow AuditRow TimelineNode（时间轴节点，坐标在 Servlet 里算）
   │  ├─ dao/                   # BaseDao（ThreadLocal 事务）、UserDao、DepartmentDao、ProjectDao、
   │  │                         # DailyReportDao、WeeklyReportDao、MessageDao、AuditDao、StatsDao（聚合）
   │  ├─ filter/                # EncodingFilter、AuthFilter（角色矩阵）、FormTokenFilter（防重复提交）
   │  ├─ servlet/               # 27 个 Servlet：Index/Login/Logout/Lifecycle/Workbench/MyBoard
   │  │                         #   report/{List,Edit,Save,Calendar}
   │  │                         #   weekly/{List,Edit,Save}
   │  │                         #   Summary、SummaryRoster、SummaryDetail、Board、Message、Profile
   │  │                         #   admin/{AdminUser,AdminDept,AdminProject,AdminAudit,AdminMembers}
   │  └─ util/                  # JDBCUtils、DateUtils、Web、RoleRouter、Rhythm（本周七格）
   ├─ resources/druid.properties
   └─ webapp/
      ├─ login.jsp
      ├─ css/app.css            # 全站样式（手写，约 1000 行）
      ├─ js/echarts.min.js      # 本地 ECharts 5.5.1，离线也能画图
      ├─ fonts/                 # Inter + JetBrains Mono（原型同款）
      ├─ error/404.jsp 500.jsp
      └─ WEB-INF/
         ├─ web.xml             # 3 个过滤器 + 27 个 Servlet + 错误页 + jsp-config(UTF-8)
         └─ views/
            ├─ common/head.jspf foot.jspf      # 侧边栏 + 顶栏 + 页脚
            ├─ workbench/index.jsp
            ├─ mine/index.jsp                    # 我的看板（员工视角）
            ├─ report/{list,edit,calendar}.jsp
            ├─ weekly/{list,edit}.jsp
            ├─ summary/index.jsp
            ├─ board/index.jsp
            ├─ message/index.jsp
            ├─ profile/index.jsp
            └─ admin/{users,depts,projects,audit}.jsp
```

---

## 四、数据库（8 张表）

| 表 | 说明 | 关键约束 |
|---|---|---|
| `department` | 两级部门树 | `parent_id=0` 为顶级，`uk_dept_name` |
| `sys_user` | 账号 | `uk_username`，`role` 四种，`status` 0/1 |
| `project` | 项目 | `leader_id`、`dept_id`（数据权限锚点） |
| `project_member` | 项目成员 | `uk_project_user` |
| `daily_report` | 日报 | **`uk_user_date`（一人一天一份）** |
| `weekly_report` | 周报 | **`uk_user_start`（一人一周一份）** |
| `sys_message` | 站内信 | `msg_type` 1 催报 / 2 通知 |
| `sys_audit_log` | 操作审计 | 只增不改 |

初始化：`mysql -uroot -p123456 < sql/init.sql`（会先 `DROP DATABASE worklog` 再重建）。

---

## 五、几个必须能讲清楚的点

### 1. 手写事务 + 并发提交

- `BaseDao` 用 `ThreadLocal<Connection>` 做「一线程一连接」：`beginTransaction()` 取连接、`setAutoCommit(false)`、绑定当前线程；事务内所有 Dao 复用同一条连接；`commit/rollback` 只作用于本线程；`releaseTransaction()` 先解绑、复位 `autoCommit(true)`、再还池。
- **错误写法**是把 `Connection` 放 `static`：线程 A 的 `commit()` 会提交 B 的半截事务，B 的 `rollback()` 又会撤掉 A 的数据 —— 这正是"并发提交异常"的来源。
- 提交用乐观条件：`UPDATE daily_report SET ... , status=1 WHERE id=? AND user_id=? AND status=0`，受影响行数 = 1 才算成功；0 行说明已被别处提交（或不是自己的），`executeInTransaction` 整体回滚，页面提示「已提交过」。

### 2. 防重复提交：两层

1. `FormTokenFilter`：GET 时把 UUID 放进 session，页面用 `${sessionScope.formToken}` 放进 hidden 域；POST 先比对，通过后立刻换新 token → 连点两次、刷新重发、回退重提交全部被 403 挡掉（页面提示"这次提交已经处理过了"）。
2. SQL 条件 + 唯一键：`status=0` 条件 + `uk_user_date`，即使令牌被绕过也写不出重复数据。

### 3. 防越权：三层

| 层 | 做法 |
|---|---|
| URL 层 | `AuthFilter` 按「模块 → 允许角色」矩阵，越权直接 403（中文提示自己写 HTML，不用 Tomcat 错误页，避免乱码） |
| 数据层 | 一律用 session 里的 `userId` / `deptId`，绝不从请求参数取；`/report/edit?id=xx` 校验 `user_id` |
| 写操作层 | `WHERE user_id=? AND status=0`，别人的 / 已提交的行天然命中 0 行 |

**管理员能看到什么、看不到什么**（面试和答辩都会被追问这一条）：

| | 组织关系 | 工作内容 |
|---|---|---|
| 部门管理 | ✅ 点部门名看花名册（`/admin/members?kind=dept`） | ❌ 打不开任何人的日报 |
| 项目管理 | ✅ 点项目名看成员，跨部门显示所属部门 | ❌ 同上 |
| 汇总中心 / 看板 | ❌ 整个模块对 ADMIN 是 403 | ❌ |

「谁属于哪个部门、哪个项目」是系统维护必需的信息，属于组织关系；
「这个人写了什么日报」是业务内容，管理员一概不碰 —— 防的是内部泄密。
花名册弹窗里的人名是纯文本、不可点，不是没做完，是刻意断掉这条跳转。

### 4. 统计口径（工作台、日历、汇总、看板四处的数字必须一致）

- 应提交 = **填报名额**（员工 + 部门负责人，`status=0`）× **区间内已过去的工作日数**（周末不算，未来不算）；
- 提交率 = 已提交 ÷ 应提交，展示封顶 100%（周末也填报的人会出现分子大于分母）；
- 逾期未填 = 工作日 + 已过去 + 当天没有"已提交"记录；
- 管理员 / 高管不参与填报，不进分母；管理员也看不到任何业务数字。

### 5. JSP 的两个坑（都踩过）

1. **`.jspf` 静态包含片段默认按 ISO-8859-1 解析**：即使外层页面写了 `pageEncoding="UTF-8"`，片段里的中文依然变乱码（`å·¥ä½œå°`）。解法是在 `web.xml` 里用 `<jsp-config><jsp-property-group>` 给 `*.jsp` / `*.jspf` 统一声明 `page-encoding=UTF-8`。
2. **taglib 必须在最外层页面声明**，`.jspf` 里不能再声明：静态包含是文本拼接，`c:if` 先出现、`taglib` 指令后出现，Jasper 直接报 `prefix [c] ... previously used by an action`。

### 6. 看板聚合为什么在服务端算

`BoardServlet` 把折线的 `points`、面积图的 `path`、柱子的 `x/y/height` 全部算成字符串再输出，页面只有内联 SVG，一个图表库都不引：刷新即出图、不闪白、答辩现场断网也能看。聚合 SQL 全部在 `StatsDao`，用 `GROUP BY` + `CASE WHEN` 一次取完，不在 Java 里循环查库。

### 7. 我的看板的时间轴：为什么坐标也自己算

`/mine` 那条可拖拽的时间轴没有用甘特图库，规则写在 `MyBoardServlet.layout()` 里，三条：

1. **今天固定，未来往右、超期往左** —— 超期项目是真的"已经过去了"，画到右边会误导；
2. **相邻节点至少隔一个卡片宽**（`NODE_GAP = 268 + 26`）—— 两个项目同期截止时按真实天数算会完全重叠，所以做一次「推挤」：轴因此不是严格等比，但趋势是对的、卡片永远可读；
3. **跨过今天的那个节点额外让开 92px**（`MIN_FROM_TODAY`）—— 否则最近的节点会贴在「今天」上，节点旁那行日期和"今天"两个字糊成一团。

前端 JS 只做两件事：拖拽改 `scrollLeft`、没得滚时把箭头与提示藏掉。布局一行都不碰，禁用 JS 也看得完整。

### 8. 日报周报为什么用 `<details>`

这一页的第二块是"我的日报/周报"，要能看正文。三种做法里选了最轻的一种：不用弹窗、
不跳列表页、也不发第二次请求 —— 正文随列表一次带回，套在原生 `<details>` 里，
点一行就地展开。浏览器自带开合、键盘可达、禁用 JS 也能展开（`<details>` 是 HTML 行为，
不是脚本行为）。切换日报/周报只切 `hidden`，同样不碰服务端。

---

## 六、跑起来

### 1. 建库 / 重灌演示数据

```bash
mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/init.sql
# 或者直接双击 db-reset.bat（自动找 mysql.exe，带二次确认）
```

连接串在 `src/main/resources/druid.properties`（当前 `root/123456`，库名 `worklog`）。

**演示数据为什么不会过期。** `init.sql` 里没有任何写死的日期，日报用
`DATE_SUB(CURDATE(), INTERVAL 5 DAY)`、周报用 `WEEKDAY(CURDATE())` 算出的本周一，
所以**不管哪一天导入，数据都落在「最近 6 天 + 本周」**。
不需要每天维护，答辩前一天跑一次 `db-reset.bat` 就是最新鲜的状态。

| 场景 | 怎么做 | 代价 |
|---|---|---|
| 答辩前刷新数据 | 双击 `db-reset.bat`（约 2 秒） | 浏览器里手录的数据会被清掉 |
| 手录了很多演示数据，舍不得删 | `mysql ... < sql/refresh-demo-date.sql` | 数据全保留，只把日期整体平移到今天 |
| 换电脑 / 别人 clone 仓库 | `db-reset.bat`（Windows）或 `./db-reset.sh` | 同上 |

> `refresh-demo-date.sql` 的算法：算出「最新一条日报」距今天几天，
> 把所有时间字段整体 +N 天；先 +10000 天做中转再减回来，避免平移途中撞唯一键。

四个测试账号（密码统一 `123456`）：

| 账号 | 姓名 | 角色 | 登录后落点 |
|---|---|---|---|
| `admin` | 张启明 | 系统管理员 | `/admin/users` |
| `boss` | 周明远 | 高管 | `/workbench` → 看板 |
| `liyue` | 李悦 | 部门负责人（技术中心） | `/workbench` |
| `wangfan` | 王帆 | 员工 | `/report/list` |
| `zhouxin` | 周欣 | 员工（**已禁用**） | 登录被拦，用于验证拦截 |

### 2. 打包

```bash
mvn -B clean package -DskipTests
# 或者双击 package-Worklog.bat
```

产物：`target/Worklog.war`（约 8.8 MB，`WEB-INF/lib` 里只有 5 个运行期 jar，`servlet-api` 是 provided 不会打进去）。

### 3. 部署到外部 Tomcat 9

```bash
copy target\Worklog.war D:\Tomcat_9\webapps\
D:\Tomcat_9\bin\startup.bat
# 或者双击 deploy-Worklog.bat（会判断 8080 是否已在监听，已启动则只热部署 war）
```

访问：<http://localhost:8080/Worklog/>

> 本机 Tomcat 9 是课程那个实例：`D:\Tomcat_9`（9.0.124，HTTP 8080 / shutdown 8006），
> `bin\setenv.bat` 指向 `JAVA_HOME=D:\jdkk`（JDK 21）。JDK 21 跑 `javax.servlet` 的 Tomcat 9 没问题，
> 编译目标是 1.8，符合课程「JDK 8 语法」的要求。

---

## 七、验收清单（全部实跑过，HTTP 状态 + 内容断言）

| # | 操作 | 预期 | 实测 |
|---|---|---|---|
| 1 | 访问 `/Worklog/` | 未登录 → `login.jsp` | ✅ 302 |
| 2 | `wangfan/123456` 登录 | 进工作台，菜单只有填报 + 协作 | ✅ |
| 3 | 写日报 → 保存草稿 | 列表出现「草稿」，可继续填写 | ✅ `msg=saved` |
| 4 | 同一份「直接提交」 | 状态变「已提交」，操作变 查看/撤回 | ✅ `msg=submitted` |
| 5 | 再提交一次（换新令牌） | 被 `status=0` 条件拦下 | ✅ `msg=locked` |
| 6 | 同一令牌重发 POST | 403「这次提交已经处理过了」 | ✅ 403 |
| 7 | 内容写 1 个字提交 | 回到表单并提示「至少写 5 个字」 | ✅ |
| 8 | 手敲别人的日报 id | 退回列表 `msg=notfound` | ✅ |
| 9 | 员工访问 `/board`、`/summary`、`/admin/*` | 403 | ✅ |
| 10 | 高管访问 `/report/list` | 403（不在业务口） | ✅ |
| 11 | 管理员访问 `/report/*`、`/board`、`/summary` | 403 | ✅ |
| 12 | 负责人访问 `/summary` | 200，只含本部门 | ✅ |
| 13 | 负责人催报 | 工作台「今日未交」弹窗内一键发送，同一天不重复 | ✅ `n=1` |
| 14 | 管理员新建用户 / 部门 / 项目 | 列表可见 + 审计留痕 | ✅ |
| 15 | 删除还有人的部门 | 拒绝并提示 | ✅ `err_hasuser` |
| 16 | 汇总中心导出 CSV | 带 BOM 的 UTF-8，Excel 不乱码 | ✅ |
| 17 | 日历「逾期未填」 | 只算已过去的工作日 | ✅ |
| 18 | `/lifecycle` 反复刷新 | 实例 hashCode 不变，控制台每次一条 doGet | ✅ |
| 19 | 未登录访问 `/lifecycle` | 302 回登录页（不在白名单） | ✅ 302 |
| 20 | 新建重名部门 `技术中心` | 回列表并提示「已存在同名部门」 | ✅ `err_dup`（修复前 500） |
| 21 | 部门名输 70 个字 | 提示「最多 64 个字」 | ✅ `err_long` |
| 22 | 新建用户填不存在的 deptId | 拒绝并提示 | ✅ `err_dept` |
| 23 | 批量导入账号后看审计 | 动作显示「批量导入 / 用户」 | ✅ 无英文枚举 |
| 24 | 审计明细 | 只写「重置了谁的密码」，无明文 | ✅ |
| 25 | 汇总按人 vs 看板人数 | 都是 8 人（禁用账号不参与） | ✅ 修复前 9 vs 8 |
| 26 | 部门列表点「3 人」 | 弹窗列出本部门成员，停用账号带「已禁用」标记 | ✅ |
| 27 | 项目列表点「3 人」 | 弹窗列出成员，跨部门显示各自部门 | ✅ |
| 28 | 员工 / 负责人访问 `/admin/members` | 403 | ✅ |
| 29 | 管理员消息中心 | 3 条系统通知（2 未读），不再空白 | ✅ |
| 30 | 员工访问 `/mine` | 200，时间轴节点数 = 自己参与的项目数（王帆 4 个） | ✅ |
| 31 | 高管 / 管理员访问 `/mine` | 403（矩阵只给员工与负责人） | ✅ 403 |
| 32 | 负责人访问 `/mine` | 200，只含自己参与的项目，看不到全公司排行 | ✅ |

截图在 `screenshots/`：登录页、高管看板、高管汇总、负责人工作台、消息中心、汇总下钻、员工日报列表/日历/填写/周报、管理员用户/项目/部门/审计、403 拦截页；`shots/` 里另有「我的看板」的时间轴整页与特写（`M1`~`M9`）。

---

## 八、已知取舍 / 下一步

1. **密码明文**：按课程契约存明文，仅演示用；生产要换 BCrypt / PBKDF2 加盐哈希。
2. **附件上传未做**：需要 multipart 解析 + 文件落盘 + 权限校验，工作量大且不在四角色核心链路里，留作扩展（`attachment` 表结构可参考原型 `schema.sql`）。日报/周报表单里那块区域**明确写着「MVP 版本暂不开放上传」**，不做假按钮。
3. **催报只发站内信**：没有接邮件/短信网关。
4. **分页**：日报/周报列表是 `LIMIT 60`，用户量上来要改真分页。
5. **大盘实时聚合**：每次请求都扫表，数据量大要改成按日预聚合的统计表。
6. **CSRF**：已用一次性表单令牌防重复提交，但没有独立的 CSRF token 校验（同源策略 + 令牌已覆盖主要风险）。
