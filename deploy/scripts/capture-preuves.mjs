// Genere les captures d'ecran de preuve dans docs/preuves/captures/ :
//   - pages de l'application chargees en HTTPS a travers Nginx (Edge headless pilote via CDP)
//   - preuves reseau issues du navigateur (protocole h2, TLS, gzip, cache)
//   - resultats des tests de securite / performance (docs/preuves/resultats-tests.txt)
// Usage : node deploy/scripts/capture-preuves.mjs   (Nginx + backend demarres, Node 22+)
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..', '..');
const OUT = path.join(ROOT, 'docs', 'preuves', 'captures');
const BASE = 'https://localhost:8443';
const EDGE = process.env.EDGE_EXE || 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const PORT = 9333;
const PASSWORD = process.env.TEST_PASSWORD || 'Test@1234';
fs.mkdirSync(OUT, { recursive: true });

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

// ---- lancement d'Edge headless
const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'edge-preuves-'));
const edge = spawn(EDGE, [
  '--headless=new', `--remote-debugging-port=${PORT}`, '--ignore-certificate-errors',
  `--user-data-dir=${profile}`, '--hide-scrollbars', '--no-first-run', '--window-size=1440,900', 'about:blank'
], { stdio: 'ignore' });

async function waitDevtools() {
  for (let i = 0; i < 60; i++) {
    try { const r = await fetch(`http://127.0.0.1:${PORT}/json/list`); const l = await r.json(); const p = l.find((t) => t.type === 'page'); if (p) return p.webSocketDebuggerUrl; } catch {}
    await sleep(500);
  }
  throw new Error('Edge headless ne repond pas');
}

const ws = new WebSocket(await waitDevtools());
await new Promise((r) => (ws.onopen = r));
let id = 0; const pending = new Map(); const listeners = [];
ws.onmessage = (m) => {
  const msg = JSON.parse(m.data);
  if (msg.id && pending.has(msg.id)) { const { res, rej } = pending.get(msg.id); pending.delete(msg.id); msg.error ? rej(new Error(msg.error.message)) : res(msg.result); }
  else listeners.forEach((l) => l(msg));
};
const send = (method, params = {}) => new Promise((res, rej) => { const i = ++id; pending.set(i, { res, rej }); ws.send(JSON.stringify({ id: i, method, params })); });
const once = (event) => new Promise((r) => { const l = (m) => { if (m.method === event) { listeners.splice(listeners.indexOf(l), 1); r(m.params); } }; listeners.push(l); });

await send('Page.enable'); await send('Network.enable'); await send('Runtime.enable');
await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false });

async function go(url, wait = 3000) { const loaded = once('Page.loadEventFired'); await send('Page.navigate', { url }); await Promise.race([loaded, sleep(15000)]); await sleep(wait); }
async function shot(name) { const { data } = await send('Page.captureScreenshot', { format: 'png' }); fs.writeFileSync(path.join(OUT, name + '.png'), Buffer.from(data, 'base64')); console.log('  capture', name + '.png'); }
const evalJs = async (expression) => (await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })).result.value;

// ---- 1. preuves reseau cote navigateur (premiere page)
const responses = [];
listeners.push((m) => { if (m.method === 'Network.responseReceived') responses.push(m.params); });
await go(`${BASE}/login/`, 3500);
const sec = responses.find((r) => r.response.securityDetails)?.response.securityDetails;
const rows = responses.filter((r) => r.response.url.startsWith(BASE)).slice(0, 14).map((r) => {
  const h = Object.fromEntries(Object.entries(r.response.headers).map(([k, v]) => [k.toLowerCase(), v]));
  return `<tr><td>${esc(r.response.url.replace(BASE, '') || '/')}</td><td>${r.response.status}</td><td class="k">${esc(r.response.protocol)}</td><td>${esc(h['content-encoding'] || '-')}</td><td>${esc(h['cache-control'] || '-')}</td><td>${esc(h['server'] || '-')}</td></tr>`;
}).join('');
const secBox = sec ? `<div class="box"><b>Connexion TLS vue par le navigateur</b><br>Protocole : <span class="k">${esc(sec.protocol)}</span> &nbsp; Chiffrement : <span class="k">${esc(sec.cipher)}</span><br>Certificat : ${esc(sec.subjectName)} (valide jusqu'au ${new Date(sec.validTo * 1000).toISOString().slice(0, 10)}) &nbsp; Echange de cles : ${esc(sec.keyExchange || '-')}</div>` : '';
const css = `body{background:#0f1a12;color:#e8efe9;font:15px Segoe UI,Arial;margin:0;padding:28px}h1{font-size:22px;color:#c9e265;margin:0 0 4px}h2{font-size:14px;color:#9db4a0;font-weight:400;margin:0 0 18px}pre{background:#0a110c;border:1px solid #28402c;border-radius:8px;padding:16px;font:14px Consolas,monospace;line-height:1.5;white-space:pre-wrap;word-break:break-all;color:#d7e6d9}table{border-collapse:collapse;width:100%;font-size:13px}td,th{border:1px solid #28402c;padding:6px 10px;text-align:left}th{background:#1a2e1f;color:#c9e265}.k{color:#7ee787;font-weight:600}.box{background:#12261a;border:1px solid #2f5a38;border-radius:8px;padding:12px 16px;margin-bottom:14px;line-height:1.7}.ok{color:#7ee787}.cmd{color:#79c0ff;margin-bottom:8px;font:13px Consolas,monospace}`;
async function renderCard(file, title, subtitle, bodyHtml) {
  const html = `<!doctype html><meta charset="utf-8"><style>${css}</style><h1>${esc(title)}</h1><h2>${esc(subtitle)}</h2>${bodyHtml}`;
  await go('data:text/html;base64,' + Buffer.from(html).toString('base64'), 400);
  await shot(file);
}
await renderCard('20-navigateur-h2-tls-gzip-cache', 'Preuves cote navigateur (Edge) - https://localhost:8443/login/',
  'Protocole HTTP/2 (h2), TLS, compression et cache observes sur les vraies requetes du navigateur', secBox + `<table><tr><th>Ressource</th><th>HTTP</th><th>Protocole</th><th>Content-Encoding</th><th>Cache-Control</th><th>Server</th></tr>${rows}</table>`);

// ---- 2. pages de l'application par role
const pages = [
  ['01-login', null, '/login/'],
  ['02-coop-dashboard', 'ag1@cooperative.tn', '/responsable/dashboard'],
  ['03-coop-carte-vergers', 'ag1@cooperative.tn', '/responsable/vergers'],
  ['04-coop-utilisateurs', 'ag1@cooperative.tn', '/responsable/users'],
  ['05-coop-collectes', 'ag1@cooperative.tn', '/responsable/collectes'],
  ['06-coop-tournees', 'ag1@cooperative.tn', '/responsable/tournees'],
  ['07-coop-unites-ressources', 'ag1@cooperative.tn', '/responsable/unites'],
  ['08-coop-journal-activites', 'ag1@cooperative.tn', '/responsable/activites'],
  ['09-agriculteur-vergers', 'ag2@cooperative.tn', '/agriculteur/vergers'],
  ['10-agriculteur-communaute', 'ag2@cooperative.tn', '/agriculteur/communaute'],
  ['11-logistique-tournees', 'ag3@cooperative.tn', '/responsable-logistique/tournees'],
  ['12-chef-recolte-collectes', 'ag4@cooperative.tn', '/chef-recolte/tours'],
  ['13-ouvrier-profil', 'ouv1@cooperative.tn', '/ouvrier/profile'],
];
let current = null;
for (const [name, email, route] of pages) {
  if (email !== current) {
    await go(`${BASE}/login/`, 800);
    await evalJs('localStorage.clear()');
    if (email) {
      const ok = await evalJs(`(async()=>{const r=await fetch('/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({email:${JSON.stringify(email)},password:${JSON.stringify(PASSWORD)}})});if(!r.ok)return r.status;const j=await r.json();localStorage.setItem('token',j.token);localStorage.setItem('user',JSON.stringify(j.user));return 200})()`);
      if (ok !== 200) console.warn(`  !! connexion ${email} -> ${ok}`);
    }
    current = email;
  }
  await go(BASE + route, 3500);
  await shot(name);
}

// ---- 3. cartes de resultats de tests (docs/preuves/resultats-tests.txt)
const cmds = {
  S1a: 'curl -I http://localhost:8000/login/', S1b: 'openssl s_client -connect localhost:8443 -tls1_1 | -tls1_2 | -tls1_3',
  S3: 'curl -k -I https://localhost:8443/login/', S6: 'curl -k -o NUL -w "%{http_code}" https://localhost:8443/<chemin sensible>',
  S7: 'curl -k https://localhost:8443/api/ai/planning', S4: 'curl -k -X TRACE https://localhost:8443/',
  S2: 'POST /api/auth/login x20 (rafale, mauvais mot de passe)', Fonctionnement: 'curl -k https://localhost:8443/api/verger',
  P1: 'curl -k -H "Accept-Encoding: gzip" -I https://localhost:8443/main-*.js', P2: 'openssl s_client -alpn h2,http/1.1',
  P5: 'curl -k -I https://localhost:8443/main-*.js  |  /login/', Isolation: 'netstat -ano | findstr :8080',
};
const txt = fs.readFileSync(path.join(ROOT, 'docs', 'preuves', 'resultats-tests.txt'), 'utf8').replace(/^\uFEFF/, '');
const sections = [...txt.matchAll(/==== (.+?) ====\r?\n([\s\S]*?)(?=\r?\n==== |$)/g)];
let n = 30;
for (const [, title, body] of sections) {
  const key = Object.keys(cmds).find((k) => title.startsWith(k));
  const cmd = key ? `<div class="cmd">&gt; ${esc(cmds[key])}</div>` : '';
  const slug = title.split('.')[0].replace(/[^A-Za-z0-9]+/g, '').toLowerCase() || 'test';
  await renderCard(`${n++}-test-${slug}`, title, 'Resultat reel obtenu sur la plateforme deployee (Nginx + Spring Boot)', cmd + `<pre>${esc(body.trim())}</pre>`);
}

ws.close(); edge.kill();
try { fs.rmSync(profile, { recursive: true, force: true }); } catch {}
console.log('Termine. Captures dans', OUT);
