/**
 * 提交日报之后，负责人与高管的数字必须立刻变 —— 跨角色一致性回归。
 * 前置：Tomcat 在跑，库是刚导入的干净状态。
 *
 * node tools/qa/qa-sync.js
 */
const { req, login, token } = require('./lib.js');
const { execSync } = require('child_process');
const MYSQL = '"C:/Program Files/MySQL/MySQL Server 9.7/bin/mysql.exe"';
const q = s => execSync(`${MYSQL} -uroot -p123456 --default-character-set=utf8mb4 -N -e "USE worklog; ${s}"`,
  { encoding: 'utf8', stdio: ['pipe', 'pipe', 'ignore'] }).trim();
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g, '').replace(/<[^>]*>/g, '\n')
  .split('\n').map(s => s.trim()).filter(Boolean);

let pass = 0, fail = 0;
const ok = (name, cond, extra) => {
  if (cond) { pass++; console.log('  PASS  ' + name + (extra ? '  [' + extra + ']' : '')); }
  else { fail++; console.log('  FAIL  ' + name + (extra ? '  [' + extra + ']' : '')); }
};
const find = (lines, kw) => lines.filter(l => l.includes(kw));

(async () => {
  const D = execSync(`${MYSQL} -uroot -p123456 -N -e "SELECT CURDATE()"`,
    { encoding: 'utf8', stdio: ['pipe', 'pipe', 'ignore'] }).trim();

  // 王帆今天的日报在种子里是「草稿」，正是这条用例要的状态（李悦看得到未交）。
  // 用例会把它提交掉，跑完必须还原 —— 否则下一个人跑 qa-fix 时技术中心已经全员交齐，
  // 「今日未交名单」为空，那 4 条用例会假失败。
  const snapshot = JSON.parse(q("SELECT JSON_OBJECT('status',status,'done',content_done,'plan',content_plan,"
    + "'hours',hours,'pid',project_id) FROM daily_report WHERE report_date=CURDATE() "
    + "AND user_id=(SELECT id FROM sys_user WHERE username='wangfan')") || 'null');
  const restore = () => {
    const esc = v => (v === null || v === undefined ? 'NULL' : "'" + String(v).replace(/'/g, "''") + "'");
    if (snapshot) {
      q("UPDATE daily_report SET status=" + snapshot.status + ", content_done=" + esc(snapshot.done)
        + ", content_plan=" + esc(snapshot.plan) + ", hours=" + snapshot.hours
        + ", project_id=" + (snapshot.pid === null ? 'NULL' : snapshot.pid)
        + " WHERE report_date=CURDATE() AND user_id=(SELECT id FROM sys_user WHERE username='wangfan')");
    } else {
      q("DELETE FROM daily_report WHERE report_date=CURDATE() AND user_id=(SELECT id FROM sys_user WHERE username='wangfan')");
    }
  };

  const li = await login('liyue', '123456');
  const bo = await login('boss', '123456');
  ok('李悦登录落点 /summary', li.status === 302 && /summary/.test(li.loc), li.loc);
  ok('高管登录落点 /board', bo.status === 302 && /board/.test(bo.loc), bo.loc);

  // 1. 先造出「王帆没交」的状态
  q("DELETE FROM daily_report WHERE user_id=(SELECT id FROM sys_user WHERE username='wangfan') AND report_date=CURDATE();");

  let lw = strip((await req(li.j, '/workbench')).body);
  let bw = strip((await req(bo.j, '/workbench')).body);
  ok('提交前 李悦看到 2/3 人已提交', find(lw, '人已提交').some(l => l.includes('2 / 3')), find(lw, '人已提交').join());
  ok('提交前 高管看到 6 人 / 60%', find(bw, '人提交').some(l => l.includes('6 人提交')) && find(bw, '提交率').some(l => l.includes('60')), find(bw, '人提交').join());
  ok('提交前 李悦的未交名单里有王帆', q("SELECT COUNT(*) FROM daily_report r JOIN sys_user u ON u.id=r.user_id WHERE u.username='wangfan' AND r.report_date=CURDATE() AND r.status=1") === '0');

  // 区间只有一天且那天是周末时，应提交工作日 = 0，分母为 0 是正确口径，不算失败
  const dow = Number(q("SELECT DAYOFWEEK(CURDATE())"));
  const weekend = dow === 1 || dow === 7;
  const expectBefore = weekend ? '0 / 0' : '0 / 1';

  const smBefore = (await req(li.j, `/summary?dim=user&from=${D}&to=${D}`)).body;
  ok(`提交前 汇总(按人,今天) 王帆 ${expectBefore}`,
    new RegExp('王帆[\\s\\S]{0,80}?' + expectBefore.replace('/', '\\/')).test(strip(smBefore).join(' ')));

  // 2. 王帆提交
  const wf = await login('wangfan', '123456');
  const ed = await req(wf.j, '/report/edit');
  const sv = await req(wf.j, '/report/save', 'POST',
    `_token=${token(ed.body)}&reportDate=${D}`
    + `&contentDone=${encodeURIComponent('同步验收：提交后负责人与高管应立刻看到')}`
    + `&contentPlan=${encodeURIComponent('复跑一致性用例')}&hours=4&projectId=1&action=submit`);
  ok('王帆提交成功', sv.s === 302 && /msg=submitted/.test(sv.h.location || ''), sv.h.location);
  ok('库里 status=1', q("SELECT status FROM daily_report WHERE user_id=(SELECT id FROM sys_user WHERE username='wangfan') AND report_date=CURDATE()") === '1');

  // 3. 两侧立刻变
  lw = strip((await req(li.j, '/workbench')).body);
  bw = strip((await req(bo.j, '/workbench')).body);
  ok('提交后 李悦 3/3 人已提交', find(lw, '人已提交').some(l => l.includes('3 / 3')), find(lw, '人已提交').join());
  ok('提交后 高管 7 人 / 70%', find(bw, '人提交').some(l => l.includes('7 人提交')) && find(bw, '提交率').some(l => l.includes('70')), find(bw, '人提交').join(' / '));

  const smAfter = strip((await req(li.j, `/summary?dim=user&from=${D}&to=${D}`)).body).join(' ');
  const reAfter = weekend ? /王帆[\s\S]{0,60}?1 \/ 0/ : /王帆[\s\S]{0,60}?1 \/ 1[\s\S]{0,20}?100%/;
  ok(`提交后 汇总(按人,今天) 王帆 ${weekend ? '1 / 0（周末无应提交）' : '1 / 1 100%'}`,
    reAfter.test(smAfter), (smAfter.match(/王帆[^王]{0,60}/) || [''])[0]);

  const bd = strip((await req(bo.j, '/board?range=week')).body).join(' ');
  ok('高管看板能查到技术中心的提交率', /技术中心/.test(bd), '');

  // 4. 消息中心不能出现「人名 + 没交」这种会过期的硬编码
  const msg = strip((await req(li.j, '/message')).body).join(' ');
  ok('消息中心没有「王帆的日报还是草稿」这类过期文案', !/王帆的日报还是草稿/.test(msg));

  // 5. 还原成跑之前的样子（王帆仍是草稿），别把后面的用例带崩
  //    跑之前如果没有这一行（比如上一条用例刚删掉），还原成「没有记录」也是对的
  restore();
  const expectStatus = snapshot ? String(snapshot.status) : '';
  ok('跑完已还原王帆今天的日报', q("SELECT status FROM daily_report WHERE user_id=(SELECT id FROM sys_user WHERE username='wangfan') AND report_date=CURDATE()") === expectStatus, snapshot ? 'status=' + expectStatus : '本就没有记录');
  const lw2 = strip((await req(li.j, '/workbench')).body);
  ok('还原后李悦的未交名单里又有王帆', find(lw2, '人已提交').some(l => l.includes('2 / 3')), find(lw2, '人已提交').join());

  console.log(`\n${pass} PASS / ${fail} FAIL`);
  process.exit(fail ? 1 : 0);
})();
