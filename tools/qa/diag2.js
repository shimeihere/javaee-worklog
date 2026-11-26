const { req, login } = require('./lib.js');
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,'').replace(/<[^>]*>/g,'\n').split('\n').map(s=>s.trim()).filter(Boolean);
(async () => {
  const li = await login('liyue','123456');
  const wb = await req(li.j, '/workbench');
  const lines = strip(wb.body);
  const idx = lines.reduce((a,l,i)=>{ if(l.includes('王帆')) a.push(i); return a; }, []);
  console.log('王帆出现行号:', idx.join(','));
  idx.forEach(i => console.log('\n--- 上下文 ---\n' + lines.slice(Math.max(0,i-8), i+4).join(' | ')));
})();
