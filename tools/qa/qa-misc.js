const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,' ').replace(/<style[\s\S]*?<\/style>/g,' ').replace(/<[^>]+>/g,' ').replace(/\s+/g,' ').trim();
(async()=>{
  const admin = await login('admin');
  // 消息列表 + 已读
  let r = await req(admin.j, '/message');
  console.log('消息中心:', r.s, '|', strip(r.body).match(/共\s*\d+\s*条|全部已读|未读/)?.[0], '| 未读角标:', /未读\s*(\d+)/.exec(strip(r.body))?.[1]);
  const ids = [...r.body.matchAll(/name="id"\s+value="(\d+)"/g)].map(m=>m[1]).slice(0,1);
  if (ids.length) {
    const t = token(r.body);
    const m = await req(admin.j, '/message', 'POST', Q({_token:t, action:'read', id:ids[0]}));
    console.log('标记已读:', m.s, (m.h.location||'').replace('/Worklog',''));
  } else console.log('标记已读: 页面未找到 id 隐藏域');

  // 导出 Excel
  const boss = await login('boss');
  r = await req(boss.j, '/summary?dim=user&export=1');
  console.log('导出:', r.s, r.h['content-type'], (r.h['content-disposition']||'').slice(0,40), r.len+'B');
  // 日报列表 / 日历
  const w = await login('wangfan');
  r = await req(w.j, '/report/list?month=2026-11');
  console.log('日报列表:', r.s, '| 条数标记:', (strip(r.body).match(/共\s*\d+\s*条/)||[])[0] || '(无)');
  r = await req(w.j, '/report/calendar?month=2026-11');
  console.log('日报日历:', r.s, '| 本月格子:', (r.body.match(/calendar__day|cal-day/g)||[]).length);
  // 看板
  r = await req(boss.j, '/board');
  console.log('看板:', r.s, '| 图表 canvas:', (r.body.match(/<canvas/g)||[]).length, '| 空态:', /暂无数据/.test(r.body));
  // 工作台三角色
  for (const u of ['admin','boss','liyue','wangfan']) {
    const l = await login(u); const p = await req(l.j, '/workbench');
    console.log('工作台', u.padEnd(7), p.s, '|', strip(p.body).slice(60,150));
  }
})();
