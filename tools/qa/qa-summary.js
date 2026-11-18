const { req, login } = require('./lib');
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,' ').replace(/<style[\s\S]*?<\/style>/g,' ').replace(/<[^>]+>/g,' ').replace(/\s+/g,' ').trim();
(async()=>{
  const boss = await login('boss');
  const liyue = await login('liyue');

  let r = await req(boss.j, '/summary/roster?kind=project&id=1');
  console.log('高管 · 项目名单:', r.s, '|', strip(r.body).slice(0,120));

  r = await req(boss.j, '/summary/roster?kind=dept&id=2');
  console.log('高管 · 部门名单:', r.s, '|', strip(r.body).slice(0,160));

  r = await req(boss.j, '/summary/detail?userId=4&tab=daily');
  console.log('高管 · 王帆日报明细:', r.s, '| 份数:', (r.body.match(/共\s*(\d+)\s*份/)||[])[1] || '(未见)', '|', strip(r.body).slice(0,90));

  r = await req(boss.j, '/summary/detail?userId=4&tab=weekly');
  console.log('高管 · 王帆周报明细:', r.s, '| 份数:', (r.body.match(/共\s*(\d+)\s*份/)||[])[1] || '(未见)');

  r = await req(liyue.j, '/summary/detail?userId=4&tab=daily');
  console.log('负责人 · 本部门(王帆):', r.s);

  r = await req(liyue.j, '/summary/detail?userId=6&tab=daily');
  console.log('负责人 · 跨部门(孙琪):', r.s, '|', strip(r.body).slice(0,60));

  r = await req(liyue.j, '/summary/roster?kind=dept&id=3');
  console.log('负责人 · 跨部门名单:', r.s, '|', strip(r.body).slice(0,50));

  r = await req(boss.j, '/summary/roster?kind=project&id=999');
  console.log('不存在的项目:', r.s);
  r = await req(boss.j, '/summary/detail?userId=999');
  console.log('不存在的用户:', r.s);
})();
