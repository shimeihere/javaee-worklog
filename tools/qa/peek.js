const { req, login } = require('./lib');
(async()=>{
  const r = await login('wangfan');
  const p = await req(r.j, '/report/edit');
  const fields = [...p.body.matchAll(/<(input|select|textarea)[^>]*name="([^"]+)"[^>]*>/g)].map(m=>m[1]+':'+m[2]);
  console.log('字段:', fields.join(', '));
  console.log('令牌:', /name="_token"\s+value="([^"]*)"/.exec(p.body)?.[1]?.slice(0,8));
  const opt = [...p.body.matchAll(/<option value="(\d+)"[^>]*>([^<]{1,20})/g)].slice(0,8).map(m=>m[1]+':'+m[2].trim());
  console.log('项目选项:', opt.join(' | '));
  console.log('今日是否已填:', /已提交|已填写|编辑中/.test(p.body));
  const today = new Date().toISOString().slice(0,10);
  console.log('页面默认日期:', /name="reportDate"[^>]*value="([^"]*)"/.exec(p.body)?.[1] || '（读不到）');
})();
