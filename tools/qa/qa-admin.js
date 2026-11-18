const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();
const loc = r => decodeURIComponent((r.h.location||'').replace('/Worklog',''));
async function pageToken(j, path){ const p = await req(j, path); return token(p.body); }
(async()=>{
  const { j } = await login('admin');

  // 1. 建部门
  let t = await pageToken(j, '/admin/depts');
  let r = await req(j, '/admin/depts', 'POST', Q({_token:t, action:'create', deptName:'QA验收部', parentId:'1', sortOrder:'9'}));
  console.log('建部门        ', r.s, loc(r));
  // 2. 重名部门
  t = await pageToken(j, '/admin/depts');
  r = await req(j, '/admin/depts', 'POST', Q({_token:t, action:'create', deptName:'QA验收部', parentId:'1', sortOrder:'9'}));
  console.log('重名部门      ', r.s, loc(r));
  // 3. 建用户（缺密码，看默认值）
  t = await pageToken(j, '/admin/users');
  r = await req(j, '/admin/users', 'POST', Q({_token:t, action:'create', username:'qa_user', realName:'QA测试员', role:'EMPLOYEE', deptId:'22'}));
  console.log('建用户(无密码)', r.s, loc(r));
  // 4. 账号非法
  t = await pageToken(j, '/admin/users');
  r = await req(j, '/admin/users', 'POST', Q({_token:t, action:'create', username:'qa 用户', realName:'QA', role:'EMPLOYEE', deptId:'22'}));
  console.log('非法账号      ', r.s, loc(r));
  // 5. 批量导入：2 好 + 1 坏（角色写错）
  t = await pageToken(j, '/admin/users');
  const rows = 'qa_b1,QA批量一,EMPLOYEE,22\nqa_b2,QA批量二,DEPT_LEADER,22\nqa_b3,QA批量三,MANAGER,22';
  r = await req(j, '/admin/users/batch', 'POST', Q({_token:t, rows}));
  console.log('批量导入      ', r.s, loc(r));
  const res = await req(j, '/admin/users?msg=batch_done');
  const m = /成功导入\s*(\d+)\s*条，失败\s*(\d+)\s*条（行号：([^）]*)）/.exec(res.body.replace(/<[^>]+>/g,''));
  console.log('批量结果文案  ', m ? m[0] : '（未找到结果条）');
  // 6. 审计
  const aud = await req(j, '/admin/audit');
  const acts = [...aud.body.matchAll(/<td[^>]*>\s*(CREATE_USER|BATCH_CREATE_USER|CREATE_DEPT|UPDATE_USER|RESET_PASSWORD|DISABLE_USER)[^<]*</g)].map(x=>x[1]);
  console.log('审计动作      ', [...new Set(acts)].join(',') || '(未解析到)');
})();
