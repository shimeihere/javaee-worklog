// 本轮修复的回归验证：/lifecycle、部门重名、部门名超长、建用户部门校验、
// 批量审计中文化、审计脱敏、统计口径、看板一致性、文案、500 页
const { req, login, token, jar } = require('./lib');

const out = [];
function ok(name, cond, extra) {
  out.push((cond ? 'PASS ' : 'FAIL ') + name + (extra ? '   ' + extra : ''));
}

(async () => {
  // ---------- 1. /lifecycle 未登录必须被拦 ----------
  const anon = jar();
  const lc = await req(anon, '/lifecycle');
  ok('/lifecycle 未登录拦截', lc.s === 302 && /login/.test(lc.h.location || ''), `${lc.s} ${lc.h.location || ''}`);

  // ---------- 2. 管理员登录 ----------
  const a = await login('admin', '123456');
  ok('admin 登录', a.status === 302 && /\/admin\//.test(a.loc), `${a.status} ${a.loc}`);

  // ---------- 3. 部门重名 / 超长：都不能 500 ----------
  const g = await req(a.j, '/admin/depts');
  const dup = await req(a.j, '/admin/depts', 'POST',
    `action=create&deptName=${encodeURIComponent('技术中心')}&parentId=1&sortOrder=9&_token=${token(g.body)}`);
  ok('重名部门不 500', dup.s === 302 && /err_dup/.test(dup.h.location || ''), `${dup.s} ${dup.h.location || ''}`);

  const g2 = await req(a.j, '/admin/depts');
  const long = await req(a.j, '/admin/depts', 'POST',
    `action=create&deptName=${encodeURIComponent('超'.repeat(70))}&parentId=1&sortOrder=9&_token=${token(g2.body)}`);
  ok('超长部门名不 500', long.s === 302 && /err_long/.test(long.h.location || ''), `${long.s} ${long.h.location || ''}`);

  // ---------- 4. 建用户时校验部门存在 ----------
  const gu = await req(a.j, '/admin/users');
  const badDept = await req(a.j, '/admin/users', 'POST',
    `action=create&username=qa_baddept&realName=测试&role=EMPLOYEE&deptId=99999&password=123456&_token=${token(gu.body)}`);
  ok('不存在的部门被拒', badDept.s === 302 && /err_dept/.test(badDept.h.location || ''), `${badDept.s} ${badDept.h.location || ''}`);

  // ---------- 5. 批量导入 → 审计动作显示中文 ----------
  const gb = await req(a.j, '/admin/users');
  const batch = await req(a.j, '/admin/users/batch', 'POST',
    `_token=${token(gb.body)}&rows=${encodeURIComponent('qa_b1,测试一,EMPLOYEE,技术中心\nqa_b2,测试二,EMPLOYEE,技术中心')}`);
  const audit = await req(a.j, '/admin/audit');
  const hasCn = /批量导入/.test(audit.body);
  const hasEn = /BATCH_CREATE_USER/.test(audit.body);
  ok('审计动作显示「批量导入」', hasCn && !hasEn, `导入返回 ${batch.s}，中文=${hasCn}，英文枚举=${hasEn}`);

  // ---------- 6. 审计无明文密码 ----------
  const leaked = /(密码为|初始密码|密码[:：=])\s*[A-Za-z0-9]{4,}/.exec(audit.body);
  ok('审计日志无明文密码', !leaked, leaked ? '发现：' + leaked[0] : '未发现');

  // ---------- 7. 管理员登出，换高管看统计 ----------
  const b = await login('boss', '123456');
  const sumUser = await req(b.j, '/summary?dim=user&size=100');
  const userRows = (sumUser.body.match(/<tr>/g) || []).length - 1;   // 减表头
  // 口径：填报名额 = status=0 的员工 + 部门负责人（高管与管理员不参与填报）。
  // 现役 10 人 = 员工 6 + 负责人 4；周欣启用后重新计入、陈莉新建后也计入，
  // 只有被禁用的账号才该被剔出分母。
  const hasZhouxin = /周欣/.test(sumUser.body);
  ok('汇总按人 10 行且含已启用的周欣', userRows === 10 && hasZhouxin, `${userRows} 行，含周欣=${hasZhouxin}`);

  const sumDept = await req(b.j, '/summary?dim=dept');
  const market = /市场运营部/.test(sumDept.body);
  ok('汇总按部门可渲染', sumDept.s === 200 && market, `${sumDept.s}`);

  const board = await req(b.j, '/board');
  ok('看板可渲染', board.s === 200, `${board.s}`);

  // ---------- 8. 文案 ----------
  const csv = /导出 CSV/.test(sumDept.body);
  ok('导出按钮写 CSV', csv, `仍写 Excel=${/导出 Excel/.test(sumDept.body)}`);

  const l = await login('liyue', '123456');
  const wb = await req(l.j, '/workbench');
  const kpi = /今日未交<\/span>[\s\S]{0,120}?kpi__value">\s*(\d+)<span class="kpi__unit">([^<]+)<\/span>/.exec(wb.body);
  ok('「今日未交」单位为「人」且可点开名单',
    kpi && kpi[2] === '人' && /data-dialog="pendingDialog"/.test(wb.body) && /id="pendingDialog"/.test(wb.body),
    kpi ? `${kpi[1]} ${kpi[2]}` : '未匹配到 KPI');
  // 名单弹窗里必须真的有人名，否则"点开也不知道是谁"
  const names = [...wb.body.matchAll(/roster__name">\s*([^<]+)/g)].map(x => x[1].trim()).filter(Boolean);
  ok('未交名单含具体人名', names.length > 0, names.join(' / ') || '名单为空');

  // 催报按钮就在弹窗里，不必跳去消息中心
  ok('弹窗内有催报按钮',
    /name="action" value="remind"/.test(wb.body) && /name="from" value="workbench"/.test(wb.body),
    '');
  const r1 = await req(l.j, '/message', 'POST',
    `_token=${token(wb.body)}&action=remind&from=workbench`);
  ok('催报后回工作台', r1.s === 302 && /\/workbench\?msg=reminded/.test(r1.h.location || ''),
    r1.h.location || '');

  // 项目说明搬进弹窗
  const pd = await req(a.j, '/admin/members?kind=project&id=1');
  ok('项目弹窗带说明', pd.s === 200 && /mbr__desc/.test(pd.body),
    pd.s + ' ' + (/mbr__desc[\s\S]{0,120}>([^<]{4,})/.exec(pd.body) || [, ''])[1].trim().slice(0, 20));

  // 消息正文按「字段：值」分行，谁申请的、怎么联系要一眼看到
  const msgs = await req(a.j, '/message');
  ok('申请消息含姓名与联系方式',
    /姓名：/.test(msgs.body) && /联系方式：/.test(msgs.body) && /部门：/.test(msgs.body), '');

  // ---------- 9. 500 页不回显异常 ----------
  const e500 = await req(a.j, '/error/500.jsp');
  const noLeak = !/Exception|SQLException|com\.example|at java\.|org\.apache/i.test(e500.body);
  ok('500 页不回显异常', e500.s === 200 && noLeak && /服务端处理这个请求时出错了/.test(e500.body),
    `${e500.s}，泄露=${!noLeak}`);

  console.log(out.join('\n'));
  const fail = out.filter(x => x.startsWith('FAIL')).length;
  console.log('\n' + (fail === 0 ? 'ALL PASS' : fail + ' FAILED'));
})().catch(e => { console.error('ERR', e); });
