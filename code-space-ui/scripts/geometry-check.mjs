/**
 * 测量创作中心各段落的真实几何尺寸，用于校准内容区高度公式。
 */
import { spawn } from 'node:child_process'
import { createHmac } from 'node:crypto'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9474
const PAGE = 'http://127.0.0.1:3001'
const W = Number(process.argv[2] || 1440)
const H = Number(process.argv[3] || 900)

const signToken = (id) => {
  const s = 'please-change-this-jwt-secret-32-bytes!'
  const b = (x) => Buffer.from(x).toString('base64url')
  const h = b(JSON.stringify({ alg: 'HS256' }))
  const p = b(JSON.stringify({ key: 'm', id: String(id), exp: Math.floor(Date.now() / 1000) + 3600 }))
  return `${h}.${p}.${createHmac('sha256', s).update(`${h}.${p}`).digest('base64url')}`
}

const dir = mkdtempSync(join(tmpdir(), 'dsh-geom-'))
const chrome = spawn(
  CHROME,
  [
    '--headless=new',
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${dir}`,
    '--no-first-run',
    '--disable-gpu',
    `--window-size=${W},${H}`,
    'about:blank',
  ],
  { stdio: 'ignore' },
)
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
async function findTarget() {
  for (let i = 0; i < 40; i++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json()
      const p = list.find((t) => t.type === 'page' && t.webSocketDebuggerUrl)
      if (p) return p
    } catch {
      /* wait */
    }
    await sleep(500)
  }
  throw new Error('no page')
}
const t = await findTarget()
const ws = new WebSocket(t.webSocketDebuggerUrl)
let id = 1
const pending = new Map()
ws.addEventListener('message', (e) => {
  const m = JSON.parse(e.data)
  if (m.id && pending.has(m.id)) {
    pending.get(m.id)(m)
    pending.delete(m.id)
  }
})
const send = (method, params = {}) =>
  new Promise((res) => {
    const i = id++
    pending.set(i, res)
    ws.send(JSON.stringify({ id: i, method, params }))
  })
await new Promise((r) => ws.addEventListener('open', r))
await send('Runtime.enable')
await send('Page.enable')
await send('Emulation.setDeviceMetricsOverride', { width: W, height: H, deviceScaleFactor: 1, mobile: false })
await send('Page.navigate', { url: `${PAGE}/` })
await sleep(2500)
await send('Runtime.evaluate', { expression: `localStorage.setItem('authorization', ${JSON.stringify(signToken(2))})` })
await send('Page.navigate', { url: `${PAGE}/#/userCenter/articles` })
await sleep(4000)

const ev = async (expr) => {
  const r = await send('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true })
  return r.result?.result?.value
}
const out = await ev(`(() => {
  const rect = (sel) => {
    const el = document.querySelector(sel);
    if (!el) return null;
    const r = el.getBoundingClientRect();
    const cs = getComputedStyle(el);
    return { top: Math.round(r.top), bottom: Math.round(r.bottom), h: Math.round(r.height),
             mt: cs.marginTop, mb: cs.marginBottom, pt: cs.paddingTop, pb: cs.paddingBottom };
  };
  const shell = document.querySelector('#app-shell');
  return {
    viewport: window.innerHeight,
    headerOffsetVar: getComputedStyle(document.documentElement).getPropertyValue('--header-offset').trim(),
    shellPaddingTop: shell ? getComputedStyle(shell).paddingTop : null,
    header: rect('.header-container'),
    workspaceHead: rect('.workspace-head'),
    summaryGrid: rect('.summary-grid'),
    workspaceLayout: rect('.workspace-layout'),
    workspaceContent: rect('.workspace-content'),
    workspaceNav: rect('.workspace-nav'),
    footer: rect('.site-footer'),
    docScrollHeight: document.documentElement.scrollHeight,
    bodyScrollHeight: document.body.scrollHeight,
    pageOverflow: document.documentElement.scrollHeight - window.innerHeight,
  };
})()`)
console.log(JSON.stringify(out, null, 2))
ws.close()
chrome.kill()
await sleep(300)
try {
  rmSync(dir, { recursive: true, force: true })
} catch {
  /* ignore */
}
process.exit(0)
