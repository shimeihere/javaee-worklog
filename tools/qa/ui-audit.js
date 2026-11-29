const puppeteer=require('puppeteer-core');
const EDGE='C://Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const B='http://localhost:8080/Worklog';
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const PAGES={
 admin:[['/admin/users','a-users'],['/admin/depts','a-depts'],['/admin/projects','a-projects'],['/admin/audit','a-audit'],['/admin/users?editId=4','a-user-edit']],
 boss:[['/workbench','b-workbench'],['/summary','b-summary'],['/summary?dim=project','b-summary-proj'],['/board','b-board'],['/message','b-message']],
 liyue:[['/workbench','l-workbench'],['/report/edit','l-report-edit'],['/report/calendar','l-calendar'],['/weekly/edit','l-weekly'],['/mine','l-mine']],
 wangfan:[['/report/edit','w-report-edit'],['/profile','w-profile'],['/mine?st=draft','w-mine-draft']]
};
(async()=>{
const b=await puppeteer.launch({executablePath:EDGE,headless:'new',args:['--no-sandbox'],defaultViewport:{width:1440,height:900}});
for (const [u, list] of Object.entries(PAGES)) {
  const ctx=await b.createBrowserContext(); const p=await ctx.newPage();
  const errs=[]; p.on('pageerror',e=>errs.push('PAGEERROR '+e.message));
  p.on('console',m=>{ if(m.type()==='error') errs.push('CONSOLE '+m.text().slice(0,80)); });
  await p.goto(B+'/login',{waitUntil:'networkidle2'});
  await p.type('#username',u); await p.type('#password','123456');
  await Promise.all([p.waitForNavigation(),p.click('.lgs-btn')]);
  for (const [path, name] of list) {
    await p.goto(B+path,{waitUntil:'networkidle2'}); await sleep(350);
    const info=await p.evaluate(()=>{
      const h=document.querySelector('h1,.page-title,.wb-hello__name');
      const cs=h?getComputedStyle(h):null;
      const card=document.querySelector('.card,.panel,.kpi');
      const cc=card?getComputedStyle(card):null;
      return {
        overflow: document.documentElement.scrollWidth - document.documentElement.clientWidth,
        h1: h?`${h.textContent.trim().slice(0,10)} ${cs.fontSize}/${cs.fontWeight}`:'-',
        card: cc?`${cc.borderRadius} ${cc.backgroundColor}`:'-',
        inline: document.querySelectorAll('[style]').length,
        tables: document.querySelectorAll('table').length
      };
    });
    console.log(`${name.padEnd(15)} ovf=${info.overflow} h1=${info.h1} card=${info.card} 内联样式=${info.inline} 表格=${info.tables}`);
    await p.screenshot({path:`D:/WorkBuddy_Workspace/Worklog/shots/qa-${name}.png`, fullPage:false});
  }
  console.log(`  ${u} 错误: ${errs.length?errs.slice(0,3).join(' | '):'无'}\n`);
  await ctx.close();
}
await b.close();})();
