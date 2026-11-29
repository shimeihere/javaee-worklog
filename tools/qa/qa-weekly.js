/**
 * 周报写入口验收：撤回窗口（本周 + 上周）+ 未来周拦截。
 *
 * 口径：
 *   - 周报撤回窗口 = start_date >= 上周一（即本周和上周的周报可撤回）
 *   - 更早的周报只读，服务端返回 msg=weeklylocked
 *   - 未来周（下周一及以后）不能保存也不能提交，页面直接给校验文案
 *
 * 用法：先跑本脚本，再按 id 还原库（脚本不直接连库，避免和业务口径混淆）。
 *   node tools/qa/qa-weekly.js
 */
const { req, login, token } = require('./lib.js');

const Q = o => Object.entries(o).map(([k, v]) => k + '=' + encodeURIComponent(v)).join('&');
const has = (r, s) => (r.body || '').indexOf(s) >= 0;
const msg = loc => {
  const m = /[?&]msg=([^&#]*)/.exec(loc || '');
  return m ? m[1] : '(none)';
};

const d = new Date();
const dow = (d.getDay() + 6) % 7;                       // 0 = 周一
const monday = new Date(d.getFullYear(), d.getMonth(), d.getDate() - dow);
const nextMonday = new Date(monday.getTime() + 7 * 86400000);
const fmt = x => x.getFullYear() + '-' + String(x.getMonth() + 1).padStart(2, '0')
  + '-' + String(x.getDate()).padStart(2, '0');
const THIS_WEEK = fmt(monday);
const NEXT_WEEK = fmt(nextMonday);

/** 表单令牌是一次性的：每次 POST 前重新取一次，否则第二个请求会被令牌层 403。 */
async function post(s, path, params, pageForToken) {
  const page = await req(s.j, pageForToken);
  return req(s.j, path, 'POST', Q(Object.assign({ _token: token(page.body) }, params)));
}

(async () => {
  console.log('本周一 ' + THIS_WEEK + ' / 下周一 ' + NEXT_WEEK);

  const w = await login('wangfan');

  // A/B：未来周，保存和提交都应被挡，并且内容原样带回
  const a = await post(w, '/weekly/save', {
    action: 'save', week: NEXT_WEEK,
    summary: '未来周的草稿不该被写进去，这里放一段够长的正文', plan: ''
  }, '/weekly/edit');
  console.log('A 未来周保存草稿    ' + a.s + '  ' + (has(a, '还没到的周不能填写') ? '通过（已拦下）' : '不符合预期'));

  const b = await post(w, '/weekly/save', {
    action: 'submit', week: NEXT_WEEK,
    summary: '未来周的周报不该被提交，这里放一段够长的正文', plan: ''
  }, '/weekly/edit');
  console.log('B 未来周提交        ' + b.s + '  ' + (has(b, '还没到的周不能填写') ? '通过（已拦下）' : '不符合预期'));

  // C：本周（id=1）撤回
  const c = await post(w, '/weekly/save', {
    action: 'withdraw', id: '1', back: 'mine'
  }, '/weekly/edit?week=' + THIS_WEEK);
  console.log('C 本周周报撤回      ' + c.s + '  msg=' + msg(c.h.location)
    + '  ' + (msg(c.h.location) === 'withdrawn' ? '通过' : '不符合预期'));

  // D：撤回后重新提交（窗口内允许再交）
  const dd = await post(w, '/weekly/save', {
    action: 'submit', week: THIS_WEEK,
    summary: '[QA] 周报窗口用例临时正文，跑完按 id 还原', plan: '', projectId: '1'
  }, '/weekly/edit?week=' + THIS_WEEK);
  console.log('D 窗口内重新提交    ' + dd.s + '  msg=' + msg(dd.h.location)
    + '  ' + (msg(dd.h.location) === 'submitted' ? '通过' : '不符合预期'));

  // E：上周（11-16，赵琳 id=2）本人撤回，窗口内应允许
  const z = await login('zhaolin');
  const e = await post(z, '/weekly/save', {
    action: 'withdraw', id: '2', back: 'mine'
  }, '/weekly/edit?week=2026-11-16');
  console.log('E 上周周报撤回      ' + e.s + '  msg=' + msg(e.h.location)
    + '  ' + (msg(e.h.location) === 'withdrawn' ? '通过' : '不符合预期'));

  // F：上上周（临时插入的 id=90），窗口外应拒
  const f = await post(w, '/weekly/save', {
    action: 'withdraw', id: '90', back: 'mine'
  }, '/weekly/edit');
  console.log('F 上上周撤回        ' + f.s + '  msg=' + msg(f.h.location)
    + '  ' + (msg(f.h.location) === 'weeklylocked' ? '通过' : '不符合预期'));

  // G：越权撤回别人的周报（王帆撤赵琳的 id=2），不该生效
  const g = await post(w, '/weekly/save', {
    action: 'withdraw', id: '2', back: 'mine'
  }, '/weekly/edit');
  console.log('G 撤回他人周报      ' + g.s + '  msg=' + msg(g.h.location)
    + '  ' + (msg(g.h.location) !== 'withdrawn' ? '通过（未生效）' : '不符合预期'));

  // H：页面渲染——上上周那条应显示禁用按钮与归档说明
  const ph = await req(w.j, '/weekly/edit?week=2026-11-09');
  console.log('H 归档周页面提示    ' + (has(ph, '已归档只读') ? '通过（有提示）' : '不符合预期（无提示）'));

  // I：本周页面仍应给出可撤回按钮
  const pi = await req(w.j, '/weekly/edit?week=' + THIS_WEEK);
  console.log('I 本周页面可撤回    ' + (has(pi, 'name="action" value="withdraw"') ? '通过' : '不符合预期'));
})();
