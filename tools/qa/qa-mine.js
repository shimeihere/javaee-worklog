// 「我的看板」的接口级回归：权限矩阵 / 轴与卡片的对应关系 / 超期与未到期的相对位置 / 空态
//
// 注意：这里不写死「应该有几个节点」。节点数由"sprint 里有没有项目"决定 ——
// 管理员归档一个项目、或者新建一个，数量就变了，写死 4 会让用例在正常操作后变红。
// 真正要守的不变量是「关系」：卡片与节点一一对应、超期在「今天」左边、未到期在右边。
const { req, login, jar } = require('./lib');

const out = [];
function ok(name, cond, extra) {
  out.push((cond ? 'PASS ' : 'FAIL ') + name + (extra ? '   ' + extra : ''));
}

/** 从 HTML 里数时间轴节点 */
function nodes(html) {
  return (html.match(/class="mtl-node /g) || []).length;
}

/** 每个节点的横坐标（与卡片同序：for 循环里先节点后卡片） */
function nodesX(html) {
  const re = /class="mtl-node [^"]*"\s+style="left:(\d+)px"/g;
  const list = [];
  let m;
  while ((m = re.exec(html)) !== null) {
    list.push(parseInt(m[1], 10));
  }
  return list;
}

/** 解析每张卡片：left 坐标、项目名、右下角的剩/超期标签 */
function cards(html) {
  const re = /<article class="mtl-card[^"]*"\s+style="left:(\d+)px"[\s\S]*?<\/article>/g;
  const list = [];
  let m;
  while ((m = re.exec(html)) !== null) {
    const block = m[0];
    const name = (/<h3[^>]*>([^<]*)<\/h3>/.exec(block) || [, ''])[1];
    const badge = (/<span class="pill[^"]*">([^<]*)<\/span>/.exec(block) || [, ''])[1].trim();
    list.push({
      left: parseInt(m[1], 10),
      name: name.trim(),
      badge: badge,
      late: /is-late/.test(block),
    });
  }
  return list;
}

(async () => {
  // ---------- 1. 未登录 ----------
  const anon = jar();
  const g0 = await req(anon, '/mine');
  ok('/mine 未登录拦截', g0.s === 302 && /login/.test(g0.h.location || ''), `${g0.s}`);

  // ---------- 2. 员工：能进，节点与卡片一一对应 ----------
  const w = await login('wangfan', '123456');
  const wm = await req(w.j, '/mine');
  ok('员工可以进我的看板', wm.s === 200, `${wm.s}`);

  const cs = cards(wm.body);
  ok('时间轴有项目卡片', cs.length > 0, `${cs.length} 张`);
  ok('节点与卡片一一对应', nodes(wm.body) === cs.length, `节点 ${nodes(wm.body)} / 卡片 ${cs.length}`);
  ok('每张卡都标了剩余天数', cs.every(c => c.badge.length > 0 && /(剩|超期|逾期)/.test(c.badge)),
    cs.map(c => c.badge).join(' / '));
  ok('卡片按 left 递增排列', cs.every((c, i) => i === 0 || c.left > cs[i - 1].left), '');

  // 超期的在「今天」左侧、没到期的在右侧 —— 逐张卡验，不依赖具体是哪几个项目
  // 位置看节点圆点的 x，不看卡片 left：卡片以节点为中心、靠边时会被 clamp 到 8px，
  // 于是紧挨着「今天」的那张卡左边可能落到今天左侧 —— 那是排版的收敛，不是时序错了。
  const t = /class="mtl-today" style="left:(\d+)px"/.exec(wm.body);
  const todayX = t ? parseInt(t[1], 10) : -1;
  const nx = nodesX(wm.body);
  const late = cs.filter(c => c.late);
  const future = cs.filter(c => !c.late);
  const xOf = c => nx[cs.indexOf(c)];
  ok('「今天」节点只有一个', (wm.body.match(/class="mtl-today"/g) || []).length === 1, `x=${todayX}`);
  ok('超期项目落在今天左侧', late.every(c => xOf(c) < todayX),
    late.length ? late.map(c => `${c.name} x=${xOf(c)}`).join('；') + ` 今天=${todayX}` : '本次无超期项目（跳过）');
  ok('未到期项目落在今天右侧', future.every(c => xOf(c) > todayX),
    future.length ? future.map(c => `${c.name} x=${xOf(c)}`).join('；') + ` 今天=${todayX}` : '本次无未到期项目（跳过）');

  // ---------- 3. 负责人：只看到自己的项目，没有组织排行 ----------
  const l = await login('liyue', '123456');
  const lm = await req(l.j, '/mine');
  ok('负责人可以进我的看板', lm.s === 200, `${lm.s}`);
  const lcs = cards(lm.body);
  ok('负责人时间轴同样自洽', nodes(lm.body) === lcs.length && lcs.length > 0,
    `节点 ${nodes(lm.body)} / 卡片 ${lcs.length}`);
  ok('负责人的项目都在轴内', lcs.every(c => c.left >= 0), '');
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
