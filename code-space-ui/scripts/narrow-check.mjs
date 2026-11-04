/**
 * 在窄屏下验证创作中心不会出现双层滚动或内容被裁切。
 */
import { spawn } from 'node:child_process'
import { createHmac } from 'node:crypto'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9473
const PAGE = 'http://127.0.0.1:3001'
const WIDTH = Number(process.argv[2] || 375)
const HEIGHT = Number(process.argv[3] || 720)

const signToken = (userId) => {
  const secret = 'please-change-this-jwt-secret-32-bytes!'
  const b64u = (buf) => Buffer.from(buf).toString('base64url')
  const header = b64u(JSON.stringify({ alg: 'HS256' }))
  const payload = b64u(JSON.stringify({ key: 'cls', id: String(userId), exp: Math.floor(Date.now() / 1000) + 3600 }))
  const sig = createHmac('sha256', secret).update(`${header}.${payload}`).digest('base64url')
  return `${header}.${payload}.${sig}`
}

const userDataDir = mkdtempSync(join(tmpdir(), 'dsh-narrow-'))
const chrome = spawn(
  CHROME,
  [
    '--headless=new',
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${userDataDir}`,
    '--no-first-run',
    '--disable-gpu',
    `--window-size=${WIDTH},${HEIGHT}`,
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
  throw new Error('未找到页面')
}

const target = await findTarget()
const ws = new WebSocket(target.webSocketDebuggerUrl)
let nextId = 1
const pending = new Map()
ws.addEventListener('message', (ev) => {
  const m = JSON.parse(ev.data)
  if (m.id && pending.has(m.id)) {
    pending.get(m.id)(m)
    pending.delete(m.id)
  }
})
const send = (method, params = {}) =>
  new Promise((resolve) => {
    const id = nextId++
    pending.set(id, resolve)
    ws.send(JSON.stringify({ id, method, params }))
  })
await new Promise((r) => ws.addEventListener('open', r))
await send('Runtime.enable')
await send('Page.enable')

const EMPTY = '000000000000000000000000000000000000000000000000'
await send('Emulation.setDeviceMetricsOverride', {
  width: WIDTH,
  height: HEIGHT,
  deviceScaleFactor: 1,
  mobile: true,
})
await send('Page.navigate', { url: `${PAGE}/` })
await sleep(2500)
await send('Runtime.evaluate', {
  expression: `localStorage.setItem('authorization', ${JSON.stringify(signToken(2))})`,
})
await send('Page.navigate', { url: `${PAGE}/#/userCenter/articles` })
await sleep(4000)

const evaluate = async (expression) => {
  const res = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
  return res.result?.result?.value
}

const out = await evaluate(`(() => {
  const el = document.querySelector('.workspace-content');
  if (!el) return { error: 'not on workspace page', hash: location.hash };
  const cs = getComputedStyle(el);
  return {
    viewport: window.innerWidth + 'x' + window.innerHeight,
    contentHeight: Math.round(el.getBoundingClientRect().height),
    contentOverflowY: cs.overflowY,
    contentScrollable: el.scrollHeight > el.clientHeight + 1,
    navHeight: Math.round(document.querySelector('.workspace-nav').getBoundingClientRect().height),
    pageScrollable: document.documentElement.scrollHeight > window.innerHeight + 1,
    doubleScroll: (el.scrollHeight > el.clientHeight + 1) && (document.documentElement.scrollHeight > window.innerHeight + 1),
  };
})()`)

console.log(JSON.stringify(out, null, 2))

ws.close()
chrome.kill()
await sleep(400)
try {
  rmSync(userDataDir, { recursive: true, force: true })
} catch {
  /* ignore */
}
process.exit(0)
