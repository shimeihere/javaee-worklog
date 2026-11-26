const { req, login, token } = require('./lib.js');
const { execSync } = require('child_process');
const MYSQL = '"C:/Program Files/MySQL/MySQL Server 9.7/bin/mysql.exe"';
const q = s => execSync(`${MYSQL} -uroot -p123456 --default-character-set=utf8mb4 -N -e "USE worklog; ${s}"`,{encoding:'utf8',stdio:['pipe','pipe','ignore']}).trim();
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,'').replace(/<[^>]*>/g,'\n').split('\n').map(s=>s.trim()).filter(Boolean);
const kpi = (lines, kw) => lines.filter(l => l.includes(kw)).slice(0,3).join(' / ');

(async () => {
  const today = '2026-11-26';
  const li = await login('liyue','123456');
  const bo = await login('boss','123456');

  q("DELETE FROM daily_report WHERE user_id=(SELECT id FROM sys_user WHERE username='wangfan') AND report_date=CURDATE();");

  const before = {};
  let lw = strip((await req(li.j,'/workbench')).body);
  before.liyue = lw.filter(l=>/人已提交|需填日报|未交/.test(l)).join(' / ');
  let bw = strip((await req(bo.j,'/workbench')).body);
  before.boss = bw.filter(l=>/人提交|提交率/.test(l)).join(' / ');
  let sm = (await req(li.j, `/summary?dim=user&from=${today}&to=${today}`)).body;
  before.sumUser = ((sm.match(/<tr>[\s\S]*?王帆[\s\S]*?<\/tr>/)||[''])[0].replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim());

  const wf = await login('wangfan','123456');
  const ed = await req(wf.j,'/report/edit');
  await req(wf.j,'/report/save','POST', `_token=${token(ed.body)}&reportDate=${today}`
    + `&contentDone=${encodeURIComponent('验收：提交后两侧都要立刻看到')}&contentPlan=x&hours=4&projectId=1&action=submit`);

  const after = {};
  lw = strip((await req(li.j,'/workbench')).body);
  after.liyue = lw.filter(l=>/人已提交|需填日报|未交/.test(l)).join(' / ');
  bw = strip((await req(bo.j,'/workbench')).body);
  after.boss = bw.filter(l=>/人提交|提交率/.test(l)).join(' / ');
  sm = (await req(li.j, `/summary?dim=user&from=${today}&to=${today}`)).body;
  after.sumUser = ((sm.match(/<tr>[\s\S]*?王帆[\s\S]*?<\/tr>/)||[''])[0].replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim());

  console.log('李悦 工作台\n  提交前: ' + before.liyue + '\n  提交后: ' + after.liyue);
  console.log('高管 工作台\n  提交前: ' + before.boss + '\n  提交后: ' + after.boss);
  console.log('李悦 汇总(按人, 区间=今天)\n  提交前: ' + before.sumUser + '\n  提交后: ' + after.sumUser);
})();
