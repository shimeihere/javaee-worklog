const http = require('http');
const BASE = { host:'127.0.0.1', port:8080 };
function jar(){ return { c:{} }; }
function cookieStr(j){ return Object.entries(j.c).map(([k,v])=>k+'='+v).join('; '); }
function req(j, path, method='GET', body=null, headers={}) {
  return new Promise((res, rej) => {
    const h = Object.assign({ 'User-Agent':'qa/1.0' }, headers);
    if (body) { h['Content-Type']='application/x-www-form-urlencoded'; h['Content-Length']=Buffer.byteLength(body); }
    if (cookieStr(j)) h.Cookie = cookieStr(j);
    const r = http.request(Object.assign({ path:'/Worklog'+path, method, headers:h }, BASE), resp => {
      let d=''; resp.setEncoding('utf8'); resp.on('data',c=>d+=c);
      resp.on('end',()=>{
        (resp.headers['set-cookie']||[]).forEach(sc=>{ const kv=sc.split(';')[0].split('='); j.c[kv[0]]=kv.slice(1).join('='); });
        res({ s:resp.statusCode, h:resp.headers, body:d, len:d.length });
      });
    });
    r.on('error', rej);
    if (body) r.write(body);
    r.end();
  });
}
function token(html){ const m=/name="_token"\s+value="([^"]*)"/.exec(html); return m?m[1]:null; }
function login(user, pass='123456'){
  return (async()=>{
    const j = jar();
    const g = await req(j, '/login');
    const t = token(g.body);
    const p = await req(j, '/login', 'POST', `username=${encodeURIComponent(user)}&password=${encodeURIComponent(pass)}` + (t?`&_token=${t}`:''));
    return { j, status:p.s, loc:p.h.location||'', body:p.body };
  })();
}
module.exports = { req, login, token, jar };
