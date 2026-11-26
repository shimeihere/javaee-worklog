const { req, login } = require('./lib.js');
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,'').replace(/<[^>]*>/g,'\n').split('\n').map(s=>s.trim()).filter(Boolean);
(async () => {
  for (const u of ['boss','liyue']) {
    const s = await login(u,'123456');
    for (const path of ['/workbench','/board','/summary']) {
      const r = await req(s.j, path);
      const lines = strip(r.body);
      const hits = lines.filter(l => /未交|未提交|逾期|王帆|已提交|人提交/.test(l)).slice(0, 12);
      console.log(`\n===== ${u} ${path} (${r.s}) =====`);
      console.log(hits.join('\n'));
    }
  }
})();
