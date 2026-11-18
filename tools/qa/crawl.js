const { req, login } = require('./lib');
const ROLES = {
  admin:   ['/workbench','/message','/profile','/admin/users','/admin/depts','/admin/projects','/admin/audit','/admin/settings','/report/edit','/summary','/board'],
  boss:    ['/workbench','/message','/summary','/summary?dim=dept','/summary?dim=project','/board','/profile','/admin/users','/report/edit'],
  liyue:   ['/workbench','/message','/report/edit','/report/list','/report/calendar','/weekly/edit','/weekly/list','/summary','/board','/profile','/admin/users'],
  wangfan: ['/workbench','/message','/report/edit','/report/list','/report/calendar','/weekly/edit','/weekly/list','/profile','/summary','/board','/admin/users']
};
(async()=>{
  for (const [u, paths] of Object.entries(ROLES)) {
    const r = await login(u);
    console.log(`\n## ${u}  登录=${r.status} -> ${r.loc.replace('/Worklog','')}`);
    for (const p of paths) {
      const x = await req(r.j, p);
      const t = /<title>([^<]*)<\/title>/.exec(x.body);
      const forb = /仅对「/.test(x.body) ? ' [403页]' : '';
      console.log(`  ${String(x.s).padEnd(3)} ${p.padEnd(22)} ${(t?t[1]:'').trim().slice(0,26)}${forb}`);
    }
  }
})();
