const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();
const loc = r => decodeURIComponent((r.h.location||'').replace('/Worklog',''));
(async()=>{
  const { j } = await login('liyue');
  const page = await req(j, '/weekly/edit');
  const fields = [...page.body.matchAll(/name="([a-zA-Z]+)"/g)].map(m=>m[1]);
  console.log('周报表单字段:', [...new Set(fields)].join(','));
  const sd = /name="startDate"[^>]*value="([^"]*)"/.exec(page.body)?.[1];
  const ed = /name="endDate"[^>]*value="([^"]*)"/.exec(page.body)?.[1];
  console.log('本周区间:', sd, '~', ed);

  let r = await req(j, '/weekly/save', 'POST', Q({_token:token(page.body), startDate:sd, endDate:ed,
    summary:'QA验收：本周完成汇总中心下钻联调', plan:'下周做验收整改', hours:'0', projectId:'', action:'submit'}));
  console.log('提交周报:', r.s, loc(r));
  const p2 = await req(j, '/weekly/edit');
  console.log('页面是否显示已提交:', /已提交/.test(p2.body));
  r = await req(j, '/weekly/save', 'POST', Q({_token:token(p2.body), startDate:sd, endDate:ed,
    summary:'QA验收：重复提交测试', plan:'x', action:'submit'}));
  console.log('同周再提交:', r.s, loc(r));
})();
