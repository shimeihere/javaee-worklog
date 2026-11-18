-- =====================================================================
--  演示数据「原地续命」脚本  sql/refresh-demo-date.sql
--
--  和 init.sql 的区别：
--    init.sql        删库重建，一切回到出厂状态（手工录入的数据会丢）；
--    本脚本          保留所有数据，只把日期整体平移到"今天"附近。
--
--  什么时候用：你在浏览器里手动录了一批演示数据（更真实、更有个人色彩），
--              但那是几周前录的，看板上的趋势图已经空了一大截。
--
--  原理：算出「最新一条日报」距离今天的天数 gap，把所有时间字段整体 +gap 天。
--        因为整批同向平移，记录之间的相对关系不变，不会撞唯一键。
--        为避开平移过程中「A 先挪到 B 的位置、B 还没挪走」的瞬时冲突，
--        先整体 +10000 天做中转，再统一减回来。
--
--  用法：mysql -uroot -p123456 --default-character-set=utf8mb4 worklog < sql/refresh-demo-date.sql
--        执行完重启 Tomcat（Druid 连接池里还是旧连接，虽不影响查询，重启更稳）。
-- =====================================================================

USE worklog;

-- 1. 计算平移天数：最新日报 → 今天
SET @gap = (SELECT DATEDIFF(CURDATE(), MAX(report_date)) FROM daily_report);
SET @gap = IFNULL(@gap, 0);

SELECT CONCAT('最新日报距今 ', @gap, ' 天，开始整体平移') AS 进度;

-- 2. 日报
UPDATE daily_report SET report_date = DATE_ADD(report_date, INTERVAL 10000 DAY);
UPDATE daily_report SET report_date = DATE_SUB(report_date, INTERVAL (10000 - @gap) DAY);

-- 3. 周报
UPDATE weekly_report SET start_date = DATE_ADD(start_date, INTERVAL 10000 DAY),
                         end_date   = DATE_ADD(end_date,   INTERVAL 10000 DAY);
UPDATE weekly_report SET start_date = DATE_SUB(start_date, INTERVAL (10000 - @gap) DAY),
                         end_date   = DATE_SUB(end_date,   INTERVAL (10000 - @gap) DAY);

-- 4. 站内信与审计日志（只动创建时间，内容不动）
UPDATE sys_message    SET created_at = DATE_ADD(created_at, INTERVAL @gap DAY);
UPDATE sys_audit_log  SET created_at = DATE_ADD(created_at, INTERVAL @gap DAY);

-- 5. 项目：计划完成日与创建日一起平移，保持"还剩多少天"的观感
UPDATE project SET planned_end_date = DATE_ADD(planned_end_date, INTERVAL @gap DAY),
                   created_at       = DATE_ADD(created_at,       INTERVAL @gap DAY)
WHERE planned_end_date IS NOT NULL;

-- 6. 自检
SELECT '日报' AS 表, MIN(report_date) AS 最早, MAX(report_date) AS 最新 FROM daily_report
UNION ALL SELECT '周报', MIN(start_date), MAX(end_date) FROM weekly_report
UNION ALL SELECT '今天', CURDATE(), CURDATE();
