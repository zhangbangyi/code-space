/**
 * 量化「创作中心」切换侧边菜单时的布局抖动（CLS）。
 *
 * 做法：注入 LayoutShift 观察器收集偏移事件，逐个点击菜单项，
 * 记录每次切换的偏移分数与内容区高度变化。
 *
 * 用法：node scripts/cls-check.mjs [后端端口，默认 9090]
 */
import { spawn } from 'node:child_process'
import { createHmac } from 'node:crypto'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9472
const REWRITE_TO = process.argv[2] || ''
const PAGE = 'http://127.0.0.1:3001'

/** 用项目 .env 里的密钥签一个可用 token，避免被 requiresAuth 路由守卫弹回登录页 */
const signToken = (userId) => {
  const secret = 'please-change-this-jwt-secret-32-bytes!'
  const b64u = (buf) => Buffer.from(buf).toString('base64url')
  const header = b64u(JSON.stringify({ alg: 'HS256' }))
  const payload = b64u(
    JSON.stringify({ key: 'cls-check', id: String(userId), exp: Math.floor(Date.now() / 1000) + 3600 }),
  )
  const sig = createHmac('sha256', secret).update(`${header}.${payload}`).digest('base64url')
  return `${header}.${payload}.${sig}`
}

const TOKEN = signToken(2)

const userDataDir = mkdtempSync(join(tmpdir(), 'dsh-cls-'))
const chrome = spawn(
  CHROME,
  [
    '--headless=new',
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${userDataDir}`,
    '--no-first-run',
    '--no-default-browser-check',
    '--disable-gpu',
    '--window-size=1440,900',
    'about:blank',
  ],
  { stdio: 'ignore' },
)

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function findTarget() {
  for (let i = 0; i < 40; i++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json()
      const page = list.find((t) => t.type === 'page' && t.webSocketDebuggerUrl)
      if (page) return page
    } catch {
      /* 等 chrome */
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
    return
  }
  if (m.method === 'Fetch.requestPaused') {
    const { requestId, request } = m.params
    const url = REWRITE_TO ? request.url.replace(/:9090\b/, `:${REWRITE_TO}`) : request.url
    send('Fetch.continueRequest', { requestId, url })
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
if (REWRITE_TO) await send('Fetch.enable', { patterns: [{ urlPattern: '*' }] })

const evaluate = async (expression) => {
  const res = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
  if (res.result?.exceptionDetails) return { threw: res.result.exceptionDetails.text }
  return res.result?.result?.value
}

// 先落到前端源，注入有效 token，再进创作中心（该路由 requiresAuth）
await send('Page.navigate', { url: `${PAGE}/` })
await sleep(2500)
await evaluate(`localStorage.setItem('authorization', ${JSON.stringify(TOKEN)}); 'ok'`)

await send('Page.navigate', { url: `${PAGE}/#/userCenter/articles` })
await sleep(4000)

// 先确认页面确实停在创作中心（否则后续点击无从谈起）
const state = await evaluate(`({
  hash: location.hash,
  hasWorkspace: !!document.querySelector('.workspace'),
  hasNav: !!document.querySelector('.workspace-nav'),
  navButtons: Array.from(document.querySelectorAll('.workspace-nav button')).map((b) => b.textContent.trim()),
  hasContent: !!document.querySelector('.workspace-content'),
  text: document.body.innerText.replace(/\\s+/g, ' ').slice(0, 200),
})`)
console.log('=== 页面状态 ===')
console.log(JSON.stringify(state, null, 2))

// 安装 LayoutShift 观察器
await evaluate(`
  window.__shifts = [];
  window.__shiftStart = performance.now();
  new PerformanceObserver((list) => {
    for (const entry of list.getEntries()) {
      if (entry.hadRecentInput) continue;
      window.__shifts.push({
        value: Number(entry.value.toFixed(5)),
        at: Math.round(entry.startTime - window.__shiftStart),
        sources: entry.sources.map((s) => (s.node ? (s.node.className || s.node.nodeName) : '?')).slice(0, 3),
      });
    }
  }).observe({ type: 'layout-shift', buffered: true });
  'installed'
`)

const menuLabels = ['动态概览', '我的文章', '我的收藏', '我的评论', '我的消息']
const results = []

const heightOf = () =>
  evaluate(`(() => {
    const el = document.querySelector('.workspace-content');
    if (!el) return null;
    return {
      content: Math.round(el.getBoundingClientRect().height),
      page: Math.round(document.body.scrollHeight),
      innerH: window.innerHeight,
      innerW: window.innerWidth,
      mqMinH860: matchMedia('(min-height: 860px)').matches,
      mqMinW761: matchMedia('(min-width: 761px)').matches,
      overflowY: getComputedStyle(el).overflowY,
      cssHeight: getComputedStyle(el).height,
    };
  })()`)

results.push({ step: '初始(我的文章)', ...(await heightOf()) })

for (const label of menuLabels) {
  const clicked = await evaluate(`(() => {
    const btns = Array.from(document.querySelectorAll('.workspace-nav button'));
    const target = btns.find((b) => b.textContent.trim().includes(${JSON.stringify(label)}));
    if (!target) return false;
    target.click();
    return true;
  })()`)
  await sleep(1200)
  const h = await heightOf()
  const shifts = await evaluate(`(() => { const s = window.__shifts.slice(); window.__shifts = []; return s; })()`)
  const total = Array.isArray(shifts) ? shifts.reduce((sum, s) => sum + s.value, 0) : 0
  results.push({
    step: `点击「${label}」`,
    clicked,
    cls: Number(total.toFixed(4)),
    shiftCount: Array.isArray(shifts) ? shifts.length : -1,
    topSources: Array.isArray(shifts) ? [...new Set(shifts.flatMap((s) => s.sources))].slice(0, 4).join(' | ') : '',
    ...(h || {}),
  })
}

console.log('=== 侧边菜单切换 ===')
console.log(JSON.stringify(results, null, 2))

// 追加：验证「我的文章」里的状态筛选切换是否稳定（本地过滤，不应闪骨架/塌陷）
await evaluate(`(() => {
  const btns = Array.from(document.querySelectorAll('.workspace-nav button'));
  const t = btns.find((b) => b.textContent.includes('我的文章'));
  if (t) t.click();
  return true;
})()`)
await sleep(1500)
await evaluate(`window.__shifts = []`)

const filterResults = []
for (const label of ['已发布', '草稿', '全部']) {
  const clicked = await evaluate(`(() => {
    const btns = Array.from(document.querySelectorAll('.status-filter .el-radio-button'));
    const t = btns.find((b) => b.textContent.trim().startsWith(${JSON.stringify(label)}));
    if (!t) return false;
    (t.querySelector('input') || t).click();
    return true;
  })()`)
  await sleep(700)
  const h = await heightOf()
  const shifts = await evaluate(`(() => { const s = window.__shifts.slice(); window.__shifts = []; return s; })()`)
  filterResults.push({
    step: `筛选「${label}」`,
    clicked,
    cls: Array.isArray(shifts) ? Number(shifts.reduce((sum, s) => sum + s.value, 0).toFixed(4)) : -1,
    skeletons: await evaluate(`document.querySelectorAll('.loading-container .el-skeleton').length`),
    cards: await evaluate(`document.querySelectorAll('.article-card').length`),
    ...(h || {}),
  })
}
console.log('=== 「我的文章」状态筛选切换 ===')
console.log(JSON.stringify(filterResults, null, 2))

ws.close()
chrome.kill()
await sleep(400)
try {
  rmSync(userDataDir, { recursive: true, force: true })
} catch {
  /* ignore */
}
process.exit(0)
