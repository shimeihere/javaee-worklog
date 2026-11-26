// 「我的看板」的接口级回归：权限矩阵 / 节点数 / 超期项目的轴位置 / 空态
const { req, login, jar } = require('./lib');

const out = [];
function ok(name, cond, extra) {
  out.push((cond ? 'PASS ' : 'FAIL ') + name + (extra ? '   ' + extra : ''));
}

/** 从 HTML 里数时间轴节点 */
function nodes(html) {
  return (html.match(/class="mtl-node /g) || []).length;
}

/** 取某个项目卡片的 style="left:XXXpx" */
function cardLeft(html, name) {
  const re = new RegExp('mtl-card[^>]*?style="left:(\\d+)px"[\\s\\S]{0,400}?' + name);
  const m = re.exec(html);
  return m ? parseInt(m[1], 10) : -1;
}

(async () => {
  // ---------- 1. 未登录 ----------
  const anon = jar();
  const g0 = await req(anon, '/mine');
  ok('/mine 未登录拦截', g0.s === 302 && /login/.test(g0.h.location || ''), `${g0.s}`);

  // ---------- 2. 员工：能进，节点数 = 参与项目数 ----------
  const w = await login('wangfan', '123456');
  const wm = await req(w.j, '/mine');
  ok('员工可以进我的看板', wm.s === 200, `${wm.s}`);
  ok('员工时间轴节点数 = 4', nodes(wm.body) === 4, `${nodes(wm.body)} 个`);

  // 超期项目在「今天」左侧（left 更小）
  const t = /class="mtl-today" style="left:(\d+)px"/.exec(wm.body);
  const todayX = t ? parseInt(t[1], 10) : -1;
  const lateX = cardLeft(wm.body, '报表查询性能专项');
  const farX = cardLeft(wm.body, '周览 Worklog 平台建设');
  ok('超期项目落在今天左侧', lateX > 0 && todayX > 0 && lateX < todayX, `超期 left=${lateX} 今天=${todayX}`);
  ok('未到期项目落在今天右侧', farX > lateX, `远端 left=${farX}`);

  // ---------- 3. 负责人：只看到自己的项目，没有组织排行 ----------
  const l = await login('liyue', '123456');
  const lm = await req(l.j, '/mine');
  ok('负责人可以进我的看板', lm.s === 200, `${lm.s}`);
  ok('负责人时间轴节点数 = 2', nodes(lm.body) === 2, `${nodes(lm.body)} 个`);
  // 只看页面主体（class="pg-mine" 之后）。head.jspf 的头像弹层里有站内信预览，
  // 那是全站公共外壳，不是「我的看板」的内容，不该算进来。
  const mineMain = lm.body.split('class="pg-mine"')[1] || '';
  ok('我的看板不含组织排行', !/部门提交率|团队总提交率|排行/.test(mineMain), '');

  // ---------- 4. 高管 / 管理员：403 ----------
  const b = await login('boss', '123456');
  const bm = await req(b.j, '/mine');
  ok('高管访问 /mine 403', bm.s === 403, `${bm.s}`);

  const a = await login('admin', '123456');
  const am = await req(a.j, '/mine');
  ok('管理员访问 /mine 403', am.s === 403, `${am.s}`);

  // ---------- 5. 我的看板不影响数据看板 ----------
  const bd = await req(b.j, '/board');
  ok('高管数据看板仍可访问', bd.s === 200, `${bd.s}`);

  console.log(out.join('\n'));
  const failed = out.filter(x => x.startsWith('FAIL')).length;
  console.log(failed ? `\n${failed} FAILED` : '\nALL PASS');
})();
