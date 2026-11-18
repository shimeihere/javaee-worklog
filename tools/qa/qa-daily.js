const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();

async function submit(j, over = {}) {
  const page = await req(j, '/report/edit');
  const tk = token(page.body);
  const f = Object.assign({ _token: tk, reportDate:'2026-11-18', projectId:'1',
    contentDone:'QA验收：完成日报模块回归', contentPlan:'明天继续回归', hours:'8', action:'submit' }, over);
  const r = await req(j, '/report/save', 'POST', Q(f));
  return { status: r.s, loc: decodeURIComponent(r.h.location||'') };
}

(async()=>{
  const { j } = await login('wangfan');
  console.log('A 正常提交      ', JSON.stringify(await submit(j)));
  console.log('B 同日再提交    ', JSON.stringify(await submit(j, {contentDone:'QA验收：重复提交测试'})));
  console.log('C 未来日期      ', JSON.stringify(await submit(j, {reportDate:'2026-11-20'})));
  console.log('D 工时 25       ', JSON.stringify(await submit(j, {hours:'25'})));
  console.log('E 内容 3 字     ', JSON.stringify(await submit(j, {contentDone:'三个字'})));
  console.log('F 空项目        ', JSON.stringify(await submit(j, {projectId:'', contentDone:'QA验收：无项目'})));
  // 页面回显
  const p = await req(j, '/report/edit');
  console.log('G 回显状态      ', ['已提交','草稿','未填写'].filter(w=>p.body.includes(w)).join('/'), '| 含刚填内容:', p.body.includes('QA验收'));
  // 撤回
  const id = /data-report-id="(\d+)"/.exec(p.body)?.[1];
  console.log('H 撤回          ', id ? JSON.stringify(await req(j,'/report/save','POST',Q({_token:token(p.body), action:'withdraw', id}))) : '页面未暴露 data-report-id');
})();
