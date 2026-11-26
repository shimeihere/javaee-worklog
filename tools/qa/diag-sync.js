const { req, login, token } = require('./lib.js');
const { execSync } = require('child_process');
const MYSQL = '"C:/Program Files/MySQL/MySQL Server 9.7/bin/mysql.exe"';
const q = s => execSync(`${MYSQL} -uroot -p123456 --default-character-set=utf8mb4 -N -e "USE worklog; ${s}"`,
  { encoding: 'utf8', stdio: ['pipe','pipe','ignore'] }).trim();
const grab = (html, re) => (html.match(re) || []).map(x => x.replace(/<[^>]*>/g,'').trim()).filter(Boolean);

(async () => {
  q("DELETE FROM daily_report WHERE user_id=(SELECT id FROM sys_user WHERE username='wangfan') AND report_date=CURDATE();");
  console.log('删掉王帆今天的日报，模拟「没交」\n');

  const li = await login('liyue', '123456');
  console.log('李悦登录:', li.status, li.loc);

  let wb = await req(li.j, '/workbench');
  const unpaid1 = grab(wb.body, /王帆/g);
  console.log('未交名单里出现「王帆」次数:', unpaid1.length);
  const nums = grab(wb.body, /\d+\s*\/\s*\d+|\d+(\.\d+)?%/g).slice(0,8);
  console.log('工作台数字:', nums.join(' | '));

  const wf = await login('wangfan', '123456');
  const ed = await req(wf.j, '/report/edit');
  const t = token(ed.body);
  const body = `_token=${t}&reportDate=2026-11-26&contentDone=${encodeURIComponent('验证：提交后负责人应立刻看到')}`
    + `&contentPlan=${encodeURIComponent('联动验证')}&hours=4&projectId=1&action=submit`;
  const sv = await req(wf.j, '/report/save', 'POST', body);
  console.log('\n王帆提交:', sv.s, sv.h.location || '');
  console.log('库:', q("SELECT id,report_date,status FROM daily_report WHERE user_id=(SELECT id FROM sys_user WHERE username='wangfan') AND report_date=CURDATE();").replace(/\t/g,' | '));

  wb = await req(li.j, '/workbench');
  console.log('提交后 未交名单里「王帆」次数:', grab(wb.body, /王帆/g).length);

  const sm = await req(li.j, '/summary?dim=user');
  const row = (sm.body.match(/<tr>[\s\S]*?王帆[\s\S]*?<\/tr>/) || ['(没找到)'])[0].replace(/<[^>]*>/g,' ').replace(/\s+/g,' ').trim();
  console.log('汇总按人-王帆行:', row.slice(0,120));

  const bo = await login('boss', '123456');
  const bd = await req(bo.j, '/board');
  console.log('高管看板数字:', grab(bd.body, /\d+(\.\d+)?%|\d+\s*\/\s*\d+/g).slice(0,8).join(' | '));
})();
