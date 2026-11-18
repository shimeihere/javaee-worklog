const { req, login } = require('./lib');
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,' ').replace(/<style[\s\S]*?<\/style>/g,' ').replace(/<[^>]+>/g,' ').replace(/\s+/g,' ').trim();
(async()=>{
  const who = process.argv[2], path = process.argv[3];
  const { j } = await login(who);
  const r = await req(j, path);
  const t = strip(r.body);
  console.log(`[${who} ${path}] ${r.s} ${r.len}B`);
  console.log(t.slice(0, 1400));
})();
