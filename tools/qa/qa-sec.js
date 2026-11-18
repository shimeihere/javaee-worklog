const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,' ').replace(/<[^>]+>/g,' ').replace(/\s+/g,' ').trim();
(async()=>{
  // 1. 无令牌 POST
  const anon = await login('admin');
  let r = await req(anon.j, '/admin/depts', 'POST', Q({action:'create', deptName:'无令牌部门', parentId:'1'}));
  console.log('1 无令牌 POST /admin/depts ->', r.s, strip(r.body).slice(0,40));

  // 2. 直接访问 WEB-INF 视图
  r = await req(anon.j, '/WEB-INF/views/admin/users.jsp');
  console.log('2 直访 WEB-INF ->', r.s);

  // 3. 登出后访问
  await req(anon.j, '/logout');
  r = await req(anon.j, '/workbench');
  console.log('3 登出后 /workbench ->', r.s, '跳', (r.h.location||'').replace('/Worklog',''));

  // 4. SQL 注入
  const inj = await login("' OR '1'='1", "' OR '1'='1");
  console.log('4 注入登录 ->', inj.status, '报错页:', /用户名或密码错误/.test(inj.body));
  const a2 = await login('admin');
  r = await req(a2.j, "/admin/users?keyword=" + encodeURIComponent("' OR 1=1 -- "));
  console.log('5 注入筛选 ->', r.s, '| 命中行数:', (r.body.match(/<tr[\s>]/g)||[]).length);

  // 6. XSS：写一条带脚本的日报
  const w = await login('wangfan');
  const page = await req(w.j, '/report/edit');
  const tk = token(page.body);
  r = await req(w.j, '/report/save', 'POST', Q({_token:tk, reportDate:'2026-11-18', projectId:'1',
    contentDone:'<img src=x onerror=alert(1)>QA XSS 验收', contentPlan:'x', hours:'8', action:'submit'}));
  console.log('6 XSS 写入 ->', r.s, (r.h.location||''));
  const b = await login('boss');
  const det = await req(b.j, '/summary/detail?userId=4&tab=daily');
  console.log('7 明细渲染：含原始标签?', det.body.includes('<img src=x'), '| 已转义?', det.body.includes('&lt;img'));
})();
