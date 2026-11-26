# 周览 Worklog

> 面向中小团队的企业日报、周报与项目看板系统。四类角色（员工 / 部门负责人 / 高管 / 管理员）各有独立工作台，
> 把「谁没写、写得怎样、项目还剩几天」这三件事摆在一张屏上。

![Java](https://img.shields.io/badge/Java-8-007396?logo=openjdk&logoColor=white)
![Servlet](https://img.shields.io/badge/Servlet-4.0-C7202C)
![JSP](https://img.shields.io/badge/JSP%20%2B%20JSTL-1.2-6E4C1E)
![JDBC](https://img.shields.io/badge/JDBC-Druid%201.2.20-2E7D32)
![Tomcat](https://img.shields.io/badge/Tomcat-9-F8DC75?logo=apachetomcat&logoColor=black)
![Packaging](https://img.shields.io/badge/packaging-war-blue)

**这个工程的意义在于「不用框架也把活干完」**：没有 Spring、没有 MyBatis、没有 Thymeleaf、没有一行注解配置。
路由在 `web.xml` 里一条条写，SQL 在 `PreparedStatement` 里一行行拼，事务用 `ThreadLocal` 手工管，
图表坐标在服务端算完再输出 SVG。JDK 8 语法级别，外置 Tomcat 9，打成 war 部署。

当前规模：Java 8,547 行 / 71 个类，JSP 3,844 行 / 28 个视图，手写 CSS 6,820 行，27 个 Servlet 全部在 `web.xml` 注册。

---

## 界面预览

| 登录页 | 员工 · 我的看板 |
|---|---|
| ![登录页](screenshots/00-登录页.png) | ![我的看板](screenshots/15-员工-我的看板.png) |

`/mine` 是员工自己的那一屏：一条可拖拽的项目时间线（今天是轴心，往右是还剩几天，往左是已经超期几天），
下面是自己的日报周报，点一行就地展开正文 —— 不弹窗、不跳页。

其余页面实拍都在 [`screenshots/`](screenshots)：高管数据看板、汇总中心下钻、负责人催报、日报日历、
管理员四张后台表、403 越权拦截页。

---

## 目录

- [功能](#功能)
- [技术栈](#技术栈)
- [快速开始](#快速开始)
- [演示数据为什么不会过期](#演示数据为什么不会过期)
- [测试账号](#测试账号)
- [目录结构](#目录结构)
- [数据库设计](#数据库设计)
- [权限模型](#权限模型)
- [几个值得讲的实现点](#几个值得讲的实现点)
- [验收脚本](#验收脚本)
- [已知取舍](#已知取舍)

---

## 功能

| 模块 | 路由 | 做了什么 |
|---|---|---|
| 登录 / 申请账号 | `/login` `/apply` | session 登录，禁用账号（`status=1`）在登录处即被拒；无账号可提交申请单 |
| 工作台 | `/workbench` | 四个角色四种内容：员工看今日待办与打卡式进度，负责人看本部门未交名单，高管看全公司概览，管理员看系统状态 |
| 日报 | `/report/list` `/report/edit` `/report/save` `/report/calendar` | 草稿 → 提交 → 撤回；一人一天一份；月历网格自己算，色块区分已提交 / 草稿 / 逾期 |
| 周报 | `/weekly/list` `/weekly/edit` `/weekly/save` | 一周一份，`start_date` 恒为该周周一 |
| 汇总中心 | `/summary` `/summary/roster` `/summary/detail` | 按人 / 部门 / 项目 / 日四个维度聚合，支持区间 + 关键字 + 下钻 + CSV 导出（带 BOM） |
| 数据看板 | `/board` | 趋势折线、部门横向柱、项目环形、工时排行 —— 全是服务端算好的内联 SVG |
| 我的看板 | `/mine` | 员工视角：项目时间线（还剩几天）+ 我的日报周报（行内展开） |
| 消息中心 | `/message` | 催报与系统通知；负责人在「今日未交」弹窗里一键催，同一天不重复打扰 |
| 个人中心 | `/profile` | 档案 + 改密码 |
| 系统管理 | `/admin/users` `/admin/depts` `/admin/projects` `/admin/audit` | 四张表的完整 CRUD、账号禁用/启用、批量建号、花名册弹窗、操作审计留痕 |

---

## 技术栈

| 层 | 用的东西 | 明确不用 |
|---|---|---|
| 视图 | JSP + JSTL 1.2 + 手写 CSS + 本地 ECharts 5.5.1 | Thymeleaf、Vue、Element Plus、Bootstrap |
| 控制 | 原生 `HttpServlet`，27 个全部在 `web.xml` 注册 | `@WebServlet` 及任何注解式配置 |
| 数据 | 原生 JDBC（`Connection` / `PreparedStatement` / `ResultSet`）+ Druid 连接池 | MyBatis、JPA、Hibernate、JdbcTemplate |
| 容器 | 外置 Tomcat 9，打 `Worklog.war` | 内嵌 Tomcat、Spring Boot、exec-war |
| 依赖 | `javax.servlet-api` 4.0.1（provided）、`jsp-api` 2.3.3（provided）、jstl 1.2、druid 1.2.20、mysql-connector-j 8.0.33 | `jakarta.*`、Spring 全家桶 |

`pom.xml` 里只有 5 个依赖会进 `WEB-INF/lib`，`servlet-api` 是 `provided` 不打进 war（否则与容器自带的类冲突）。

---

## 快速开始

### 0. 环境

- JDK 8（更高版本的 JDK 也能编译、也能跑，但源码级别锁在 1.8）
- Maven 3.6+
- MySQL 5.7 / 8.x
- Tomcat 9.x（必须是 9，10 起改成了 `jakarta.servlet`，本工程用 `javax.servlet`）

### 1. 建库并灌演示数据

```bash
mysql -uroot -p --default-character-set=utf8mb4 < sql/init.sql
```

`init.sql` 会先 `DROP DATABASE IF EXISTS worklog` 再重建，执行前请确认没有同名库要保留。
`--default-character-set=utf8mb4` 不能省，否则中文写进去是乱码。

### 2. 改数据库连接

编辑 `src/main/resources/druid.properties`，把 `username` / `password` 改成本机 MySQL 的：

```properties
url=jdbc:mysql://localhost:3306/worklog?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
username=root
password=你的密码
```

> 仓库里提交的是演示库的密码，只为让 clone 下来的人少改一处；真实项目这一行应当走环境变量或外部配置。

### 3. 打包

```bash
mvn clean package -DskipTests
```

产物 `target/Worklog.war`（约 8.8 MB）。`finalName` 是 `Worklog`，所以上下文路径就是 `/Worklog`。

### 4. 部署

把 war 丢进 Tomcat 的 `webapps`，启动 Tomcat：

```bash
cp target/Worklog.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh      # Windows: %CATALINA_HOME%\bin\startup.bat
```

访问 <http://localhost:8080/Worklog/>，未登录会跳到登录页。

> 改完 JSP 或 Java 重新打包时，如果 Tomcat 正在运行、文件被占用，先 `shutdown` 再拷贝；
> war 覆盖后 Tomcat 会自动重新解包，等几秒刷新即可。

---

## 演示数据为什么不会过期

`sql/init.sql` 里**没有一个写死的日期**。日报用 `DATE_SUB(CURDATE(), INTERVAL n DAY)` 生成，
周报用 `WEEKDAY(CURDATE())` 反推出本周一，项目起止日期也是相对今天算的。

结果是：**哪一天导入，长出来的就是哪一天的数据** —— 本周工作日已交、上周有缺交、
一个项目超期 5 天落在时间轴左侧、其余分别还剩 14 / 30 / 60 天。

所以 clone 下来直接导库就有全套数据，不需要手工改时间戳。库放久了（比如一周后再打开）想刷新，
两种办法：

| 场景 | 做法 | 代价 |
|---|---|---|
| 浏览器里没手录什么数据 | 重跑一遍 `init.sql` | 会清空现有数据 |
| 手录了不少演示数据，想留着 | `mysql -uroot -p worklog < sql/refresh-demo-date.sql` | 数据全保留，只把日期整体平移到今天 |

`refresh-demo-date.sql` 的算法：算出「最新一条日报」距今天几天，把所有时间字段整体加 N 天；
平移途中先统一 +10000 天做中转再减回来，避免撞上 `uk_user_date` 唯一键。

---

## 测试账号

密码统一 `123456`。

| 账号 | 姓名 | 角色 | 部门 | 登录后落点 |
|---|---|---|---|---|
| `admin` | 张启明 | 管理员 | — | `/admin/users` |
| `boss` | 周明远 | 高管 | — | `/board` |
| `liyue` | 李悦 | 部门负责人 | 技术中心 | `/summary` |
| `chenxi` | 陈曦 | 部门负责人 | 产品设计部 | `/summary` |
| `yulan` | 于岚 | 部门负责人 | 质量保障部 | `/summary` |
| `wangfan` | 王帆 | 员工 | 技术中心 | `/workbench` |
| `zhaolin` `sunqi` `zhouyang` `chenjia` | 赵琳 孙琪 周洋 陈嘉 | 员工 | 技术 / 产品 / 质量 | `/workbench` |
| `zhouxin` | 周欣 | 员工 | 市场运营部 | 曾被停用、后由管理员启用的账号，有完整日报，可用来演示启停 |
| `chenli` | 陈莉 | 部门负责人 | 市场运营部 | 后台新建的负责人账号，能进汇总中心与看板（仅本部门） |

想看时间轴效果，用 `wangfan` 登录再点「我的看板」：他参与 4 个项目，其中 1 个已超期。

---

## 目录结构

```
Worklog/
├─ pom.xml                      # war 打包，finalName=Worklog，源码级别 1.8
├─ sql/
│  ├─ init.sql                  # 建库 + 8 张表 + 演示数据（日期全部相对 CURDATE()）
│  └─ refresh-demo-date.sql     # 只平移日期，不动业务数据
├─ docs/
│  └─ acceptance-*.md           # 逐条验收记录（含修复前后对比）
├─ screenshots/                 # 各角色主要页面实拍
├─ tools/qa/                    # 接口级验收脚本（Node，需 Tomcat 在跑）
└─ src/main/
   ├─ java/com/example/report/
   │  ├─ entity/                # User Department Project DailyReport WeeklyReport SysMessage AuditLog
   │  ├─ dto/                   # *Row 视图数据 + CalendarDay / StatItem / TimelineNode 等
   │  ├─ dao/                   # BaseDao（ThreadLocal 事务）+ 各表 Dao + StatsDao（聚合）
   │  ├─ filter/                # EncodingFilter / AuthFilter / FormTokenFilter
   │  ├─ servlet/               # 27 个 Servlet，按模块分包
   │  └─ util/                  # JDBCUtils / DateUtils / Web / RoleRouter / CalendarBuilder / Rhythm
   ├─ resources/druid.properties
   └─ webapp/
      ├─ login.jsp  apply.jsp
      ├─ css/ app.css pages.css        # 全站样式，手写，无框架
      ├─ js/                           # 本地 echarts.min.js + 各页交互
      ├─ fonts/                        # Inter + JetBrains Mono（woff2，离线可用）
      ├─ error/404.jsp 500.jsp
      └─ WEB-INF/
         ├─ web.xml                    # 3 个过滤器 + 27 个 Servlet + 错误页 + jsp-config
         └─ views/
            ├─ common/head.jspf foot.jspf flash.jspf
            ├─ workbench/  mine/  report/  weekly/
            ├─ summary/  board/  message/  profile/  admin/
```

分包是按「实体 / 传输对象 / 数据访问 / 过滤器 / 控制器 / 工具」切的，没有引入任何框架的分层约定。

---

## 数据库设计

库名 `worklog`，8 张表，InnoDB + utf8mb4。

| 表 | 说明 | 关键约束 |
|---|---|---|
| `department` | 两级部门树 | `parent_id=0` 为顶级，`uk_dept_name` 防重名 |
| `sys_user` | 账号 | `uk_username`；`role` 四种；`status` 0 正常 / 1 禁用 |
| `project` | 项目 | `leader_id`、`dept_id`（数据权限锚点）、`start_date`、`plan_end_date`、`status` |
| `project_member` | 项目成员 | `uk_project_user` |
| `daily_report` | 日报 | **`uk_user_date`：一人一天一份** |
| `weekly_report` | 周报 | **`uk_user_start`：一人一周一份**，`start_date` 恒为周一 |
| `sys_message` | 站内信 | `msg_type` 1 催报 / 2 通知 |
| `sys_audit_log` | 操作审计 | 只增不改 |

两张报表表的唯一键是后文所有「防重复提交」的兜底 —— 应用层挡住了大部分，数据库挡住剩下那一小撮。

---

## 权限模型

`AuthFilter` 里一张 `MODULE_ROLES` 表说了算：URL 前缀 → 允许的角色集合，不在集合里直接 403。

| 模块 | 员工 | 部门负责人 | 高管 | 管理员 |
|---|:---:|:---:|:---:|:---:|
| `/workbench` `/message` `/profile` | ✅ | ✅ | ✅ | ✅ |
| `/report/*`（日报） | ✅ | ✅ | ❌ | ❌ |
| `/weekly/*`（周报） | ✅ | ✅ | ❌ | ❌ |
| `/summary` `/board` | ❌ | ✅ 仅本部门 | ✅ 全公司 | ❌ |
| `/mine` 我的看板 | ✅ 只看自己 | ✅ 只看自己 | ❌ | ❌ |
| `/admin/*` | ❌ | ❌ | ❌ | ✅ |

三条配套规则：

1. **菜单在服务端渲染**（`head.jspf` 里的 `c:if`）。没权限的菜单不会出现在 HTML 里，不是靠 CSS 藏起来。
2. **数据范围从 session 取**。部门维度一律读 `session.deptId`，URL 上不带部门参数 —— 改地址也拿不到别部门的数据。
3. **管理员看不到业务内容**。这是刻意的：

   | | 组织关系 | 工作内容 |
   |---|---|---|
   | 部门 / 项目管理 | ✅ 点开看花名册 | ❌ 打不开任何人的日报 |
   | 汇总中心 / 看板 | ❌ 整个模块 403 | ❌ |

   「谁在哪个部门、哪个项目」是系统维护必需的信息；「这个人写了什么」是业务内容，管理员一概不碰。
   花名册弹窗里的人名是纯文本、不可点，不是没做完，是故意把这条跳转断掉。

`/board` 与 `/mine` 是两张不同的表：前者看**组织**（提交率、排行、横向比较），后者看**自己**
（我参与的项目还剩几天、我的日报周报）。员工没有组织级权限，但项目进度本来就该他自己看得见，
所以单开一页只读自己的数据，而不是把 `/board` 的权限放给员工。

### 账号禁用 / 启用是「随时可做、立刻生效」的

管理员在「用户管理」列表的每一行上直接点「禁用 / 启用」，不用进编辑弹窗翻下拉框：

- 点「禁用」→ `sys_user.status=1` → 这个账号**下一次登录就进不去**（登录处校验 `status=0`），不需要重启、不需要清 session；
- 再点「启用」→ 立刻恢复，历史日报、周报、审计记录一条不动 —— 系统不做物理删除；
- 两次操作都写进审计（`DISABLE_USER` / `ENABLE_USER`），谁在什么时候把谁关了，查得到；
- 自己的账号不给这个入口，后端也挡了一层，防止把最后一个管理员锁在门外。

被禁用的账号会立即退出「应提交」分母，不拖累部门提交率 —— 这也是离职场景该用「禁用」而不是「删除」的原因。
演示时可以直接拿 `zhaolin` 试：禁用 → 登录被拒 → 启用 → 又正常了。

---

## 几个值得讲的实现点

### 1. 手写事务，为什么不能用 `static Connection`

`BaseDao` 用 `ThreadLocal<Connection>` 做「一线程一连接」：`beginTransaction()` 从池里取连接、
`setAutoCommit(false)`、绑定到当前线程；事务内所有 Dao 复用同一条连接；`commit` / `rollback`
只作用于本线程；`releaseTransaction()` 先解绑、复位 `autoCommit(true)`、再还池。

错误写法是把 `Connection` 放 `static`：线程 A 的 `commit()` 会提交线程 B 的半截事务，
B 的 `rollback()` 又会把 A 的数据一起撤掉 —— 这正是「并发提交异常」的来源。

提交本身用乐观条件，不靠先查后改：

```sql
UPDATE daily_report SET content=?, status=1, update_time=NOW()
 WHERE id=? AND user_id=? AND status=0
```

受影响行数 = 1 才算成功；0 行说明已被别处提交（或者根本不是自己的），整个事务回滚，页面提示「已提交过」。

### 2. 防重复提交：两层

1. `FormTokenFilter`：GET 时把 UUID 放进 session，页面以 `${sessionScope.formToken}` 塞进隐藏域；
   POST 先比对，通过后立刻换新 token。连点两次、刷新重发、回退重提交，全部 403。
2. SQL 条件 + 唯一键：`status=0` 条件加 `uk_user_date` / `uk_user_start`。即使令牌被绕过，也写不出重复数据。

### 3. 统计口径统一

工作台、日历、汇总、看板四处共用同一套算法，否则数字对不上：

- **应提交** = 填报名额（员工 + 部门负责人，`status=1` 的禁用账号不算）× 区间内**已过去的工作日数**（周末不算、未来不算）
- **提交率** = 已提交 ÷ 应提交，展示时封顶 100%（周末也加班填的人会让分子大于分母）
- **逾期未填** = 工作日 + 已过去 + 当天没有「已提交」记录
- 高管、管理员不参与填报，不进分母

口径代码抽在 `util/Rhythm.java`，两个页面共用一份，避免各写各的。

### 4. 看板图表为什么在服务端算坐标

`BoardServlet` 把折线的 `points`、面积图的 `path`、柱子的 `x/y/height` 全部算成字符串再输出，
页面只有内联 SVG，**一个图表库都不引**：刷新即出图、不闪白、断网也能看。

聚合 SQL 全部落在 `StatsDao`，用 `GROUP BY` + `CASE WHEN` 一次取完，不在 Java 里循环查库。

### 5. 我的看板的时间轴，坐标也是自己算的

`/mine` 那条可拖拽时间线没有用甘特图库。三条规则写在 `MyBoardServlet.layout()` 里：

1. **今天固定在左边，未来往右排、超期往左排** —— 超期项目是真的「已经过去了」，画到右边会误导。
2. **相邻节点至少隔一个卡片宽**（`NODE_GAP = 268 + 26`）。两个项目同期截止时按真实天数算会完全重叠，
   所以做一次「推挤」：轴因此不是严格等比，但趋势是对的、卡片永远可读。
3. **跨过今天的节点额外让开 92px**（`MIN_FROM_TODAY`），否则最近的节点会贴在「今天」上，
   节点旁那行日期和「今天」两个字会糊在一起。

前端 JS 只做两件事：拖拽改 `scrollLeft`、没得滚的时候把箭头和提示藏掉。布局一行都不碰，
禁用 JS 也看得完整。

### 6. 日报周报为什么用 `<details>` 展开

`/mine` 下半个卡片要能看正文。三种做法里选了最轻的：不弹窗、不跳列表页、也不发第二次请求 ——
正文随列表一次带回，套在原生 `<details>` 里，点一行就地展开。

浏览器自带开合、键盘可达、禁用 JS 也能展开（`<details>` 是 HTML 行为，不是脚本行为）。
切换「日报 / 周报」只切 `hidden`，同样不碰服务端。

### 7. JSP 的两个坑（都踩过）

1. **`.jspf` 静态包含片段默认按 ISO-8859-1 解析**。即使外层页面写了 `pageEncoding="UTF-8"`，
   片段里的中文照样乱码（`å·¥ä½œå°`）。解法是在 `web.xml` 里用 `<jsp-config><jsp-property-group>`
   给 `*.jsp` / `*.jspf` 统一声明 `page-encoding=UTF-8`。
2. **taglib 只能在最外层页面声明**。`.jspf` 里再声明会报
   `prefix [c] ... previously used by an action` —— 静态包含是文本拼接，`c:if` 先出现、
   `taglib` 指令后出现，Jasper 认为前缀被重复定义。

---

## 验收脚本

`tools/qa/` 下是接口级用例，用 Node 原生 `http` 带 cookie 串行跑，不依赖浏览器：

```bash
# 前置：Tomcat 在跑、库是刚导入的干净状态
node tools/qa/qa-fix.js     # 18 条：修复回归（重名部门、超长文本、跨部门数据等）
node tools/qa/qa-mine.js    # 11 条：我的看板（越权 403、节点数、超期项目落在轴左侧）
node tools/qa/qa-sec.js     # 越权与拦截
node tools/qa/qa-daily.js   # 日报全状态流转
```

断言的是 HTTP 状态码 + 响应内容片段，不是「肉眼看着对」。逐条记录在
[`docs/acceptance-2026-11-18.md`](docs/acceptance-2026-11-18.md)，包括三个「修复前是错的」用例。

---

## 已知取舍

1. **密码明文**。演示用，登录校验就是字符串比对。生产必须换 BCrypt / PBKDF2 加盐哈希。
2. **附件上传未做**。需要 multipart 解析 + 文件落盘 + 访问鉴权，不在四角色核心链路上。
   日报 / 周报表单里那块区域明确写着「当前版本暂不开放上传」，不是假按钮。
3. **催报只发站内信**。没接邮件或短信网关。
4. **列表没有真分页**。日报 / 周报是 `LIMIT 60`，数据量上来要改成 `LIMIT ?,?` + 总数查询。
5. **看板每次请求都扫表聚合**。数据量大要改成按日预聚合的统计表。
6. **CSRF 只有一次性表单令牌**。覆盖了重复提交这条主要风险，但没有独立的 CSRF token 校验。
7. **时间轴节点是推挤排布，不是严格等比**。取舍见上文第 5 点：优先保证卡片可读。
8. **`.edge-profile-*`、`shots/`、`target/` 等不进仓库**。截图脚本产物与构建产物都在 `.gitignore` 里。
