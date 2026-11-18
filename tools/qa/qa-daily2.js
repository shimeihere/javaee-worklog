const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();
(async()=>{
  const { j } = await login('wangfan');
  async function probe(over){
    const page = await req(j, '/report/edit'); const tk = token(page.body);
    const f = Object.assign({_token:tk, reportDate:'2026-11-18', projectId:'1', contentDone:'QA验收：完成日报模块回归', contentPlan:'x', hours:'8', action:'submit'}, over);
    const r = await req(j, '/report/save', 'POST', Q(f));
    const err = /class="[^"]*el-form-item__error[^"]*"[^>]*>([^<]+)/.exec(r.body) || /class="[^"]*alert[^"]*"[^>]*>([^<]+)/.exec(r.body);
    return { s:r.s, err: err?err[1].trim():null, hasMsg: (r.h.location||'') };
  }
  console.log('C 未来日期错误文案:', JSON.stringify(await probe({reportDate:'2026-11-20'})));
  console.log('D 工时越界错误文案:', JSON.stringify(await probe({hours:'25'})));
  console.log('E 内容过短错误文案:', JSON.stringify(await probe({contentDone:'三个字'})));

  // 撤回 → 删草稿 → 确认干净
  const page = await req(j, '/report/edit');
  const id = /name="id" value="(\d+)"/.exec(page.body)?.[1];
  const wd = await req(j, '/report/save', 'POST', Q({_token:token(page.body), action:'withdraw', id}));
  console.log('撤回:', wd.s, decodeURIComponent(wd.h.location||''));
  const p2 = await req(j, '/report/edit');
  const del = await req(j, '/report/save', 'POST', Q({_token:token(p2.body), action:'delete', id}));
  console.log('删草稿:', del.s, decodeURIComponent(del.h.location||''));
  const p3 = await req(j, '/report/edit');
  console.log('删除后页面提示:', /msg=deleted/.test(p3.body)?'deleted':'（无）');
})();
