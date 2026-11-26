const { req, login } = require('./lib.js');
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,'').replace(/<[^>]*>/g,'\n').split('\n').map(s=>s.trim()).filter(Boolean);
(async () => {
  const b = await login('boss','123456');
  const wb = strip((await req(b.j,'/workbench')).body);
  console.log('===== boss 工作台全部文案 =====\n' + wb.slice(0,60).join('\n'));
})();
