-- =====================================================================
--  周览 Worklog · 企业日报周报与项目看板系统（JavaEE 版）
--  数据库初始化脚本 init.sql   MySQL 8.0+ / 9.x   utf8mb4
--  说明：
--    1. 本脚本可重复执行（先删库再建库），共 8 张表 + 演示数据；
--    2. 演示数据的日期全部用 CURDATE() 相对生成，任何时候导入都像"最近几天"；
--    3. 密码为明文 123456，仅课程演示（生产必须换成加盐哈希）；
--    4. 与原型（Spring Boot + Vue 版）的 schema.sql 表结构保持一致，
--       字段命名差异：created_at / updated_at（原型为 create_time / update_time）。
--  用法：mysql -uroot -p < init.sql
-- =====================================================================

DROP DATABASE IF EXISTS worklog;
CREATE DATABASE worklog DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE worklog;

-- ---------------------------------------------------------------------
-- 1. 部门表 department（两级部门树，parent_id = 0 表示顶级）
-- ---------------------------------------------------------------------
CREATE TABLE department (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    parent_id  BIGINT      NOT NULL DEFAULT 0      COMMENT '上级部门，0=顶级',
    dept_name  VARCHAR(64) NOT NULL                COMMENT '部门名称',
    sort_order INT         NOT NULL DEFAULT 0       COMMENT '同级排序号',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dept_name (dept_name),
    KEY idx_parent (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '部门';

-- ---------------------------------------------------------------------
-- 2. 用户表 sys_user
--    role：EMPLOYEE 员工 / DEPT_LEADER 部门负责人 / EXECUTIVE 高管 / ADMIN 系统管理员
--    status：0 正常 / 1 禁用（禁用后登录直接拦截）
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    username   VARCHAR(32) NOT NULL                COMMENT '登录名',
    password   VARCHAR(64) NOT NULL                COMMENT '密码（演示期明文）',
    real_name  VARCHAR(32) NOT NULL                COMMENT '真实姓名',
    role       VARCHAR(16) NOT NULL                COMMENT '角色',
    dept_id    BIGINT      DEFAULT NULL            COMMENT '所属部门，高管/管理员可为空',
    status     TINYINT     NOT NULL DEFAULT 0      COMMENT '0 正常 / 1 禁用',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_dept (dept_id),
    KEY idx_role (role)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户';

-- ---------------------------------------------------------------------
-- 3. 项目表 project（数据权限核心字段：leader_id / dept_id）
-- ---------------------------------------------------------------------
CREATE TABLE project (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    project_name     VARCHAR(100) NOT NULL                COMMENT '项目名称',
    leader_id        BIGINT       NOT NULL                COMMENT '项目负责人',
    dept_id          BIGINT       NOT NULL                COMMENT '所属部门',
    description      VARCHAR(500) DEFAULT NULL            COMMENT '项目描述',
    planned_end_date DATE         DEFAULT NULL            COMMENT '计划完成日期',
    status           TINYINT      NOT NULL DEFAULT 0      COMMENT '0 进行中 / 1 已归档',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_project_name (project_name),
    KEY idx_leader (leader_id),
    KEY idx_project_dept (dept_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '项目';

-- ---------------------------------------------------------------------
-- 4. 项目成员 project_member：谁参与了这个项目（用户管理里分配）
-- ---------------------------------------------------------------------
CREATE TABLE project_member (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    project_id BIGINT   NOT NULL,
    user_id    BIGINT   NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_project_user (project_id, user_id),
    KEY idx_member_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '项目成员';

-- ---------------------------------------------------------------------
-- 5. 日报表 daily_report：一人一天一份（uk_user_date 是防重复的第一道闸）
-- ---------------------------------------------------------------------
CREATE TABLE daily_report (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL              COMMENT '填报人',
    project_id   BIGINT       DEFAULT NULL          COMMENT '关联项目，可为空',
    report_date  DATE         NOT NULL              COMMENT '上报日期',
    content_done TEXT                               COMMENT '今日完成',
    content_plan TEXT                               COMMENT '明日计划',
    hours        DECIMAL(4,1) DEFAULT 0.0           COMMENT '工时',
    status       TINYINT      NOT NULL DEFAULT 0    COMMENT '0 草稿 / 1 已提交',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, report_date),
    KEY idx_daily_project (project_id),
    KEY idx_report_date (report_date),
    KEY idx_daily_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日报';

-- ---------------------------------------------------------------------
-- 6. 周报表 weekly_report：一人一周一份（start_date 恒为周一）
-- ---------------------------------------------------------------------
CREATE TABLE weekly_report (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    project_id BIGINT   DEFAULT NULL,
    start_date DATE     NOT NULL                COMMENT '本周周一',
    end_date   DATE     NOT NULL                COMMENT '本周周日',
    summary    TEXT                             COMMENT '本周总结',
    plan       TEXT                             COMMENT '下周计划',
    status     TINYINT  NOT NULL DEFAULT 0      COMMENT '0 草稿 / 1 已提交',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_start (user_id, start_date),
    KEY idx_week_range (start_date, end_date),
    KEY idx_weekly_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '周报';

-- ---------------------------------------------------------------------
-- 7. 站内信 sys_message（催报提醒 / 系统通知）
-- ---------------------------------------------------------------------
CREATE TABLE sys_message (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL              COMMENT '接收人',
    title      VARCHAR(100) NOT NULL,
    content    VARCHAR(500) DEFAULT NULL,
    msg_type   TINYINT      NOT NULL DEFAULT 1    COMMENT '1 催报 / 2 系统通知',
    is_read    TINYINT      NOT NULL DEFAULT 0    COMMENT '0 未读 / 1 已读',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, is_read),
    KEY idx_msg_time (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内信';

-- ---------------------------------------------------------------------
-- 8. 操作审计 sys_audit_log：管理动作留痕（不含日报正文）
-- ---------------------------------------------------------------------
CREATE TABLE sys_audit_log (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    operator_id   BIGINT       DEFAULT NULL,
    operator_name VARCHAR(32)  DEFAULT NULL,
    action        VARCHAR(40)  NOT NULL          COMMENT 'CREATE_USER / UPDATE_USER ...',
    target_type   VARCHAR(20)  DEFAULT NULL      COMMENT 'USER / DEPT / PROJECT',
    target_id     BIGINT       DEFAULT NULL,
    detail        VARCHAR(500) DEFAULT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_action (action),
    KEY idx_audit_time (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作审计';

-- =====================================================================
--  演示数据
-- =====================================================================

-- 部门：总部 + 4 个二级部门
INSERT INTO department (id, parent_id, dept_name, sort_order) VALUES
    (1,  0, '周览科技',   1),
    (2,  1, '技术中心',   1),
    (3,  1, '产品设计部', 2),
    (4,  1, '市场运营部', 3),
    (21, 1, '质量保障部', 4);

-- 用户：12 个账号，密码统一 123456
-- 注：zhouxin 曾被管理员停用，后又在「账号编辑 - 账号状态」里启用（见 sys_audit_log 的 ENABLE_USER）。
-- 停用 / 启用是管理员随时可做的正常操作，停用后该账号立即无法登录，不需要改代码、也不需要重启
INSERT INTO sys_user (id, username, password, real_name, role, dept_id, status) VALUES
    (1,  'admin',    '123456', '张启明', 'ADMIN',       NULL, 0),
    (2,  'liyue',    '123456', '李悦',   'DEPT_LEADER', 2,    0),
    (3,  'chenxi',   '123456', '陈曦',   'DEPT_LEADER', 3,    0),
    (4,  'wangfan',  '123456', '王帆',   'EMPLOYEE',    2,    0),
    (5,  'zhaolin',  '123456', '赵琳',   'EMPLOYEE',    2,    0),
    (6,  'sunqi',    '123456', '孙琪',   'EMPLOYEE',    3,    0),
    (7,  'zhouyang', '123456', '周洋',   'EMPLOYEE',    3,    0),
    (8,  'zhouxin',  '123456', '周欣',   'EMPLOYEE',    4,    0),
    (9,  'boss',     '123456', '周明远', 'EXECUTIVE',   NULL, 0),
    (60, 'yulan',    '123456', '于岚',   'DEPT_LEADER', 21,   0),
    (61, 'chenjia',  '123456', '陈嘉',   'EMPLOYEE',    21,   0),
    -- 市场运营部负责人：管理员在后台新建（id=62 与界面上自增出来的一致）
    (62, 'chenli',   '123456', '陈莉',   'DEPT_LEADER', 4,    0);

-- 项目：负责人与所属部门
INSERT INTO project (id, project_name, leader_id, dept_id, description, planned_end_date, status, created_at) VALUES
    (1, '周览 Worklog 平台建设', 5, 2,  '企业日报周报与项目看板系统，MVP 阶段',        DATE_ADD(CURDATE(), INTERVAL 60 DAY), 0, DATE_SUB(NOW(), INTERVAL 45 DAY)),
    (2, '客户数据中台重构',     2, 2,  '统一客户主数据，替换旧版 ETL 链路',            DATE_ADD(CURDATE(), INTERVAL 30 DAY), 0, DATE_SUB(NOW(), INTERVAL 30 DAY)),
    (3, '品牌视觉升级 2.0',     3, 3,  '品牌色彩、字体与官网视觉体系升级',            DATE_ADD(CURDATE(), INTERVAL 45 DAY), 0, DATE_SUB(NOW(), INTERVAL 20 DAY)),
    (4, '移动端体验优化',       3, 3,  '移动端首屏性能与交互一致性优化',              DATE_ADD(CURDATE(), INTERVAL 14 DAY), 0, DATE_SUB(NOW(), INTERVAL 12 DAY)),
    -- 5 号项目故意设成「进行中但已超期」：演示「我的看板」时间轴时，
    -- 它落在「今天」左侧，能直接讲清楚"超期"在轴上的位置
    (5, '报表查询性能专项',     4, 2,  '日报汇总查询从 8s 优化到 1s 以内，覆盖四维统计口径', DATE_SUB(CURDATE(), INTERVAL 5 DAY), 0, DATE_SUB(NOW(), INTERVAL 25 DAY));

-- 项目成员
-- 王帆（4）刻意参与 4 个项目：一个超期、三个分别剩 14 / 30 / 60 天，
-- 这样「我的看板」的时间线有左有右、够长到需要拖动，演示不至于只有一张卡
INSERT INTO project_member (project_id, user_id) VALUES
    (1, 5), (1, 4), (1, 61), (1, 2),
    (2, 2), (2, 5), (2, 4),
    (3, 3), (3, 6), (3, 7),
    (4, 3), (4, 7), (4, 4),
    (5, 4), (5, 5), (5, 61),
    -- 市场运营部要落地品牌升级的对外推广，所以周欣、陈莉都挂在 3 号项目上
    (3, 8), (3, 62);

-- 日报：近 6 天，覆盖「已提交 / 草稿」「有项目 / 无项目」
INSERT INTO daily_report (user_id, project_id, report_date, content_done, content_plan, hours, status) VALUES
    (4, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '完成日报表单左侧日历组件联调，补充提交状态枚举。', '接入草稿自动保存，联调附件上传限制。', 8.0, 1),
    (4, 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '完成草稿保存接口与前端表单校验。', '联调附件上传 10MB 限制与预览。', 7.5, 1),
    (4, 1, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '附件上传联调完成，修复文件名中文乱码。', '开始周报模块表单与提交逻辑。', 8.0, 1),
    (4, 1, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '完成周报表单与提交链路，补齐状态机判断。', '写汇总中心四维筛选。', 7.0, 1),
    (4, 1, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '汇总中心按人 / 按部门 / 按项目 / 按日四个维度跑通。', '收尾数据看板图表。', 8.0, 1),
    (4, 1, CURDATE(),                            '开始数据看板 Hero 环图开发。', '完成环图与 KPI 卡片联动。', 3.0, 0),

    (5, 2, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '梳理旧版 ETL 任务清单与依赖关系。', '输出中台重构技术方案初稿。', 8.0, 1),
    (5, 2, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '完成客户主数据模型设计，评审通过。', '编写数据迁移脚本。', 6.5, 1),
    (5, 2, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '数据迁移脚本 60% 完成，补充脏数据清洗规则。', '完成迁移脚本并做一次全量演练。', 7.0, 1),
    (5, 2, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '迁移脚本完成，全量演练跑通一遍。', '补齐回滚方案。', 8.0, 1),
    (5, 2, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '回滚方案验证通过，压测 500 万行迁移耗时 95 分钟。', '输出上线检查清单。', 7.5, 1),
    (5, 2, CURDATE(),                            '整理迁移演练报告，同步接口清单给前端。', '配合 Worklog 平台联调项目维度统计。', 6.0, 1),

    (2, 2, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '拆解客户数据中台 Q4 里程碑，确认主数据模型与迁移排期。', '推进主数据评审，输出客户/联系人接口清单。', 8.0, 1),
    (2, 2, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '主持主数据模型评审，确认两张主表字段口径，驳回 3 处冗余设计。', '跟进 ETL 迁移脚本，准备全量演练环境。', 7.5, 1),
    (2, 2, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '全量迁移演练跑完一轮，回滚方案验证通过；梳理本部门本周提交情况。', '整理演练报告，输出下周上线检查清单。', 8.0, 1),
    (2, 2, CURDATE(),                            '评审技术中心本周日报，提醒漏报同学补齐。', '准备下周部门周会材料。', 5.0, 1),

    (6, 3, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '完成品牌辅助色延展，输出 3 套配色方案。', '与产品确认主视觉方向。', 6.0, 1),
    (6, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '确定配色方案 B，输出图标规范初稿。', '补充插画风格规范。', 7.0, 1),
    (6, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '官网首页高保真稿完成 2 版，组织内部评审。', '按反馈调整排版节奏。', 6.5, 1),
    (6, 3, CURDATE(),                            '整理评审意见，修改首页 Hero 区排版。', '输出第二版高保真稿。', 4.0, 0),

    (7, 3, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '完成官网首页视觉改版稿 2 版。', '根据反馈调整排版节奏。', 5.5, 1),
    (7, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '移动端首屏加载优化，图片懒加载上线。', '继续压测首屏耗时。', 7.0, 1),
    (7, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '首屏耗时从 2.8s 降到 1.4s。', '补充弱网场景。', 6.0, 0),

    -- 部门负责人自己也要填：汇总页里负责人 0% 提交率是说不通的
    (3, 3, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '主持品牌视觉升级周会，确认主视觉方向与交付节奏。', '跟进官网首页高保真稿第二轮评审。', 7.0, 1),
    (3, 4, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '评审移动端首屏优化方案，确认三条改造项与验收口径。', '跟进性能埋点上线。', 6.5, 1),
    (3, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '组织产品设计部周会，梳理两个项目的风险项并定责。', '输出设计规范补充章节。', 7.0, 1),
    (3, 4, CURDATE(),                            '跟进首屏弱网场景测试结果，确认两项遗留问题。', '整理本周部门周报。', 4.0, 1),

    (60, NULL, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '制定本轮回归测试计划，划分冒烟与全量两档。', '搭建回归环境，准备 42 条用例数据。', 8.0, 1),
    (60, 1,    DATE_SUB(CURDATE(), INTERVAL 2 DAY), '回归环境搭建完成，冒烟用例全部通过。', '执行全量用例并跟踪缺陷。', 7.5, 1),
    (60, 1,    DATE_SUB(CURDATE(), INTERVAL 1 DAY), '全量回归 38/42 通过，4 个缺陷已提单并定级。', '复核修复结果，准备质量门禁报告。', 8.0, 1),
    (60, NULL, CURDATE(),                            '整理质量周报数据，统计各部门缺陷密度。', '输出本周质量门禁结论。', 3.0, 0),

    (61, NULL, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '执行 Worklog 平台回归用例 42 条，发现 3 个接口返回字段缺失。', '补齐权限相关用例，覆盖四类角色。', 7.0, 1),
    (61, NULL, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '权限用例执行完成，管理员越权访问业务数据的问题已回归通过。', '输出本轮测试报告与遗留风险清单。', 6.5, 1),
    (61, 1,    DATE_SUB(CURDATE(), INTERVAL 1 DAY), '复核数据看板统计口径，提交率与日历页一致。', '跟进两个遗留缺陷。', 7.0, 1),
    (61, 1,    CURDATE(),                            '编写本周测试报告。', '准备下轮回归。', 3.5, 1),

    -- 市场运营部周欣：8 天前被管理员启用后开始正常填报。
    -- 他有日报这件事很重要 —— 账号一旦启用就进了「应提交」分母，
    -- 不给数据就会长期挂在"逾期未填"里，把整个部门提交率拖下去
    (8, 3, DATE_SUB(CURDATE(), INTERVAL 6 DAY), '品牌升级对外推广方案初稿，梳理公众号 / 官网 / 社群三个渠道的排期。', '与设计确认首轮物料清单与交付时间。', 7.5, 1),
    (8, 3, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '官网新版文案初稿 2 版，与产品对齐品牌调性与用词口径。', '补充产品卖点段落，准备评审。', 8.0, 1),
    (8, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '公众号推文发布，首日阅读 3200、转发 186，超预期。', '整理渠道投放数据，输出 ROI 对比。', 7.0, 1),
    (8, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '渠道 ROI 复盘完成，社群渠道转化率最高，建议下轮预算倾斜。', '准备品牌升级发布会的对外物料。', 6.5, 1),
    (8, 3, CURDATE(),                           '发布会物料清单定稿，对接三家供应商比价。', '确定供应商并锁定交付节点。', 5.0, 1),

    -- 市场运营部负责人陈莉：带团队 + 管渠道预算，和下属周欣同一个项目（3 号，对外推广）
    (62, 3, DATE_SUB(CURDATE(), INTERVAL 6 DAY), '复盘 11 月渠道预算执行，社群渠道 ROI 最高，把下月预算向社群倾斜 20%。', '组织部门周会，对齐品牌升级推广节奏。', 8.0, 1),
    (62, 3, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '主持部门周会，确认品牌升级对外推广的三阶段节奏与人员分工。', '跟进设计侧物料交付，盯官网改版节点。', 7.5, 1),
    (62, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '与产品设计部对齐官网改版视觉素材，锁定 12 月 3 日交付节点。', '审核周欣的渠道投放方案，评估预算合理性。', 8.0, 1),
    (62, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '审完渠道 ROI 复盘，同意社群渠道加投；驳回两笔超预算申请。', '筹备品牌升级发布会，确认场地与供应商比价结果。', 7.0, 1),
    (62, 3, CURDATE(),                           '发布会供应商定标，物料交付时间锁在 12 月 1 日；同步风险项给高管。', '准备部门月度总结，梳理下月渠道排期。', 6.5, 1);

-- 周报：本周 & 上周
INSERT INTO weekly_report (user_id, project_id, start_date, end_date, summary, plan, status) VALUES
    (4, 1, DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY),
          DATE_ADD(DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY), INTERVAL 6 DAY),
          '本周完成日报模块表单、草稿保存与汇总中心联调，修复 5 个缺陷。',
          '下周推进数据看板图表与四角色权限回归。', 1),
    (5, 2, DATE_SUB(CURDATE(), INTERVAL (WEEKDAY(CURDATE()) + 7) DAY),
          DATE_ADD(DATE_SUB(CURDATE(), INTERVAL (WEEKDAY(CURDATE()) + 7) DAY), INTERVAL 6 DAY),
          '完成客户主数据模型设计与评审，迁移脚本完成 60%。',
          '完成全量迁移演练并输出回滚方案。', 1),
    -- 部门负责人也要写周报，否则「我的看板」里 90 天周报一栏是 0，演示时不好解释
    (2, 2, DATE_SUB(CURDATE(), INTERVAL (WEEKDAY(CURDATE()) + 7) DAY),
          DATE_ADD(DATE_SUB(CURDATE(), INTERVAL (WEEKDAY(CURDATE()) + 7) DAY), INTERVAL 6 DAY),
          '本周推进客户数据中台主数据评审，协调两部门接口口径对齐；配合平台侧完成项目维度统计联调。',
          '下周盯迁移演练与性能专项排期，补齐各项目成员分工。', 1),
    (6, 3, DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY),
          DATE_ADD(DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY), INTERVAL 6 DAY),
          '品牌视觉升级完成辅助色延展与图标规范初稿。',
          '输出官网首页高保真稿并组织评审。', 1);

-- 站内信：每个角色都要有，否则某个人的消息中心是空的（管理员尤其明显）
-- created_at 用相对时间，列表才有"今天 / 昨天"的层次，不会全堆在同一秒
INSERT INTO sys_message (user_id, title, content, msg_type, is_read, created_at) VALUES
    (7,  '今日日报待提交',   '你今天的日报还未提交，请于 18:30 前完成填报。',                 1, 0, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
    (5,  '周报模板已更新',   '周报模板新增「下周计划」一栏，本周起按新版填写。',                 2, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
    (4,  '周报已汇总',       '你的本周周报已被部门负责人查看。',                             2, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
    (6,  '系统升级通知',     '系统将于本周日 22:00 - 23:00 进行维护升级。',                 2, 0, DATE_SUB(NOW(), INTERVAL 6 HOUR)),
    -- 站内信里不写死「谁没交」「今天几人交了」：那是快照，导入后过一天就自相矛盾
    -- （曾写过「王帆的日报还是草稿」，用户提交完再去消息中心一看，还是这句话）
    (2,  '日报汇总口径说明', '部门提交率按「所选区间内已过去的工作日」计算，草稿不计入提交。\n明细可在「汇总中心 · 按人」逐条下钻，未提交的成员会在 18:30 收到系统提醒。', 2, 0, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
    (2,  '周报汇总完成',     '技术中心本周 4 份周报已汇总，可在汇总中心查看。',             2, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
    (9,  '月度经营会材料',   '请在周五前提交各部门周报汇总，用于月度经营会。',             2, 0, DATE_SUB(NOW(), INTERVAL 8 HOUR)),
    (9,  '本月数据看板已更新', '11 月上半月全公司提交率较上月提升 4 个百分点，可在看板查看。', 2, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
    (61, '本周回归任务',     '本轮回归 42 条用例已完成 38 条，剩余 4 条待复测。',           2, 0, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
    -- 管理员：系统通知为主，不掺任何人的业务内容
    (1,  '账号申请 · 刘思远（质量保障部 / 员工）', '姓名：刘思远\n部门：质量保障部\n期望角色：员工\n联系方式：138-0013-8000\n申请理由：新入职，需要填报日报并查看项目看板', 2, 0, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
    (1,  '权限巡检提醒',     '系统将于本周五自动导出权限报表，请提前核对部门与角色。',     2, 0, DATE_SUB(NOW(), INTERVAL 9 HOUR)),
    (1,  '数据库备份完成',   '每日 02:00 的全量备份已完成，共 8 张表。',                     2, 1, DATE_SUB(NOW(), INTERVAL 16 HOUR));

-- 审计日志（时间用相对值，免得后台日志列表里全是"同一秒"）
INSERT INTO sys_audit_log (operator_id, operator_name, action, target_type, target_id, detail, created_at) VALUES
    (1, '张启明', 'CREATE_USER', 'USER', 62, '新建账号「chenli」，姓名=陈莉，角色=DEPT_LEADER，部门=市场运营部', DATE_SUB(NOW(), INTERVAL 40 DAY)),
    (1, '张启明', 'CREATE_USER', 'USER', 61, '新建账号「chenjia」，姓名=陈嘉，角色=EMPLOYEE，部门=质量保障部', DATE_SUB(NOW(), INTERVAL 26 DAY)),
    (1, '张启明', 'ENABLE_USER', 'USER', 8,  '启用账号「zhouxin」，状态=0', DATE_SUB(NOW(), INTERVAL 8 DAY)),
    (1, '张启明', 'RESET_PASSWORD', 'USER', 6, '重置「sunqi」的登录密码', DATE_SUB(NOW(), INTERVAL 9 DAY)),
    (1, '张启明', 'CREATE_PROJECT', 'PROJECT', 4, '新建项目「移动端体验优化」，负责人=陈曦', DATE_SUB(NOW(), INTERVAL 12 DAY)),
    (1, '张启明', 'CREATE_DEPT', 'DEPT', 21, '新建部门「质量保障部」，上级=1', DATE_SUB(NOW(), INTERVAL 38 DAY));

-- 自检
SELECT '部门' AS 表, COUNT(*) AS 行数 FROM department
UNION ALL SELECT '用户', COUNT(*) FROM sys_user
UNION ALL SELECT '项目', COUNT(*) FROM project
UNION ALL SELECT '日报', COUNT(*) FROM daily_report
UNION ALL SELECT '周报', COUNT(*) FROM weekly_report
UNION ALL SELECT '站内信', COUNT(*) FROM sys_message
UNION ALL SELECT '审计', COUNT(*) FROM sys_audit_log;
