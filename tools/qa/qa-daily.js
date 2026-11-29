/**
 * 日报全状态流转的手工探针（打印结果，不做断言）。
 *
 * 注意：会真的写库。跑之前先 `mysql < sql/init.sql` 重灌基线，
 * 否则结果会掺进上一条用例留下的数据。
 *
 * 日期一律相对今天算 —— 早期版本写死了 2026-11-18，
 * 过几天再跑，"未来日期"那条就变成了合法日期，整份结果全错。
 */
const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();

/** 相对今天偏移 n 天的 yyyy-MM-dd（按本地时区，不能用 toISOString，会跨时区差一天） */
function ymd(offset) {
  const t = new Date();
  t.setDate(t.getDate() + offset);
  const m = String(t.getMonth() + 1).padStart(2, '0');
  const d = String(t.getDate()).padStart(2, '0');
  return t.getFullYear() + '-' + m + '-' + d;
}

const TODAY = ymd(0);
const TOMORROW = ymd(1);
/** 一周前：种子数据里通常没有这一天的日报，用来单独验"空项目"能被接受 */
const LAST_WEEK = ymd(-7);

async function submit(j, over = {}) {
  const page = await req(j, '/report/edit?date=' + TODAY);
  const tk = token(page.body);
  const f = Object.assign({
    _token: tk, reportDate: TODAY, projectId: '1',
    contentDone: 'QA验收：完成日报模块回归', contentPlan: '明天继续回归', hours: '8', action: 'submit'
  }, over);
  const r = await req(j, '/report/save', 'POST', Q(f));
  return { status: r.s, loc: decodeURIComponent(r.h.location || '') };
}

(async () => {
  const { j } = await login('wangfan');

  console.log('A 正常提交        ', JSON.stringify(await submit(j)), '← 期望 302 msg=submitted');
  console.log('B 同日再提交      ', JSON.stringify(await submit(j, { contentDone: 'QA验收：重复提交测试' })), '← 期望 302 msg=locked');
  console.log('C 未来日期        ', JSON.stringify(await submit(j, { reportDate: TOMORROW })), '← 期望 200（回表单报错）');
  console.log('D 工时 25         ', JSON.stringify(await submit(j, { hours: '25' })), '← 期望 200（回表单报错）');
  console.log('E 内容 3 字       ', JSON.stringify(await submit(j, { contentDone: '三个字' })), '← 期望 200（回表单报错）');
  console.log('F 空项目          ', JSON.stringify(await submit(j, { reportDate: LAST_WEEK, projectId: '', contentDone: 'QA验收：不挂项目的日报' })), '← 期望 302 msg=submitted');

  // 回显：编辑页应显示已提交，且带着刚写的内容
  const p = await req(j, '/report/edit?date=' + TODAY);
  console.log('G 回显            ', ['已提交', '草稿', '未填写'].filter(w => p.body.includes(w)).join('/'),
    '| 含刚填内容:', p.body.includes('QA验收'));

  // 撤回：从「我的看板」的记录行拿 id（列表页已并入 /mine）
  const mine = await req(j, '/mine?st=done');
  const id = /report\/edit\?id=(\d+)/.exec(mine.body)?.[1];
  console.log('H 撤回            ', id
    ? JSON.stringify(await req(j, '/report/save', 'POST', Q({ _token: token(p.body), action: 'withdraw', id })))
    : '没在 /mine 找到带 id 的记录行', '← 期望 302');

  // 撤回后应回到草稿：草稿行才有「继续填写」
  const after = await req(j, '/mine?st=draft');
  console.log('I 撤回后是草稿    ', /继续填写/.test(after.body) ? '是' : '否');

  // 跨周撤回：上周那条（F 写进去的）不该能被自己撤回
  const lastWeekPage = await req(j, '/report/edit?date=' + LAST_WEEK);
  const lastId = /name="id"\s+value="(\d+)"/.exec(lastWeekPage.body)?.[1];
  console.log('J 上周记录 id     ', lastId || '没取到');
  console.log('K 跨周撤回        ', lastId
    ? JSON.stringify(await req(j, '/report/save', 'POST', Q({ _token: token(lastWeekPage.body), action: 'withdraw', id: lastId })))
    : '跳过', '← 期望 302 msg=weeklocked');
  const stillDone = await req(j, '/report/edit?date=' + LAST_WEEK);
  console.log('L 跨周仍是已提交  ', /已提交/.test(stillDone.body) ? '是' : '否');
})();
