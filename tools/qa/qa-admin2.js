const { req, login, token } = require('./lib');
const Q = s => new URLSearchParams(s).toString();
const loc = r => decodeURIComponent((r.h.location||'').replace('/Worklog',''));
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g,' ').replace(/<style[\s\S]*?<\/style>/g,' ').replace(/<[^>]+>/g,' ').replace(/\s+/g,' ').trim();
async function tok(j,p){ return token((await req(j,p)).body); }
(async()=>{
  const { j } = await login('admin');

  // 重名部门：抓 500 页面内容
  let t = await tok(j,'/admin/depts');
  let r = await req(j,'/admin/depts','POST',Q({_token:t,action:'create',deptName:'QA验收部',parentId:'1',sortOrder:'9'}));
  console.log('重名部门:', r.s, '| 页面:', strip(r.body).slice(0,80));

  // 批量导入（正确部门 23）：2 好 + 1 角色非法
  t = await tok(j,'/admin/users');
  r = await req(j,'/admin/users/batch','POST',Q({_token:t,rows:'qa_b1,QA批量一,EMPLOYEE,23\nqa_b2,QA批量二,DEPT_LEADER,23\nqa_b3,QA批量三,MANAGER,23'}));
  const page = await req(j,'/admin/users');
  const msg = strip(page.body);
  const m = /成功导入\s*\d+\s*条，失败\s*\d+\s*条（行号：[^）]*）/.exec(msg);
  console.log('批量导入:', r.s, loc(r), '|', m?m[0]:'结果条未渲染');

  // 有成员时删部门
  t = await tok(j,'/admin/depts');
  r = await req(j,'/admin/depts','POST',Q({_token:t,action:'delete',id:'23'}));
  console.log('删有人的部门:', r.s, loc(r));

  // 项目：建 → 改 → 删
  t = await tok(j,'/admin/projects');
  r = await req(j,'/admin/projects','POST',Q({_token:t,action:'create',projectName:'QA验收项目',deptId:'2',leaderId:'4',description:'验收用，可删',plannedEndDate:'2026-12-31',status:'0'}));
  console.log('建项目:', r.s, loc(r));
  // 负责人不是负责人角色 → 应拒绝
  t = await tok(j,'/admin/projects');
  r = await req(j,'/admin/projects','POST',Q({_token:t,action:'create',projectName:'QA负责人非法',deptId:'2',leaderId:'4',description:'x',plannedEndDate:'2026-12-31',status:'0'}));
  console.log('项目负责人=员工:', r.s, loc(r));

  // 用户状态/重置
  t = await tok(j,'/admin/users');
  r = await req(j,'/admin/users','POST',Q({_token:t,action:'status',id:'74',status:'1'}));
  console.log('禁用 qa_user:', r.s, loc(r));
  const dis = await login('qa_user','123456');
  console.log('禁用后登录:', dis.status, '| 页面含「禁用」:', /已被禁用/.test(dis.body));
  t = await tok(j,'/admin/users');
  r = await req(j,'/admin/users','POST',Q({_token:t,action:'reset',id:'74'}));
  console.log('重置密码:', r.s, loc(r));
})();
