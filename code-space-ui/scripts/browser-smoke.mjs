/**
 * 用真实 Chrome 验证「全部文章 / 文章详情」在浏览器里能正常渲染。
 *
 * 背景：Node(jsdom) 不会执行 CORS，只有真实浏览器才暴露跨域问题。
 * 本脚本通过 CDP 的 Fetch 域把对后端(默认 9090)的请求改写到指定端口，
 * 因此可以在不重启当前后端的情况下验证配置修复效果。
 *
 * 用法：
 *   node scripts/browser-smoke.mjs                       # 默认 3001 前端 + 9090 后端
 *   node scripts/browser-smoke.mjs 9091                  # 请求改写到 9091
 *   node scripts/browser-smoke.mjs 9091 http://127.0.0.1:3001
 */
import { spawn } from 'node:child_process'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const DEBUG_PORT = 9470
const REWRITE_TO_PORT = process.argv[2] || ''
const PAGE_ORIGIN = process.argv[3] || 'http://127.0.0.1:3001'

const userDataDir = mkdtempSync(join(tmpdir(), 'dsh-smoke-'))
const chrome = spawn(
  CHROME,
  [
    '--headless=new',
    `--remote-debugging-port=${DEBUG_PORT}`,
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
      const list = await (await fetch(`http://127.0.0.1:${DEBUG_PORT}/json/list`)).json()
      const page = list.find((t) => t.type === 'page' && t.webSocketDebuggerUrl)
      if (page) return page
    } catch {
      /* 等待 chrome 起来 */
    }
    await sleep(500)
  }
  throw new Error('未找到可调试页面')
}

const target = await findTarget()
const ws = new WebSocket(target.webSocketDebuggerUrl)
let nextId = 1
const pending = new Map()
const errors = []

ws.addEventListener('message', (ev) => {
  const m = JSON.parse(ev.data)
  if (m.id && pending.has(m.id)) {
    pending.get(m.id)(m)
    pending.delete(m.id)
    return
  }
  if (m.method === 'Fetch.requestPaused') {
    const { requestId, request } = m.params
    const url = REWRITE_TO_PORT ? request.url.replace(/:(9090)\b/, `:${REWRITE_TO_PORT}`) : request.url
    // 放行并改写 URL；后续响应仍走正常 CORS 校验，因此能真实反映跨域结果
    send('Fetch.continueRequest', { requestId, url })
  }
  if (m.method === 'Log.entryAdded' && m.params.entry.level === 'error') {
    errors.push(m.params.entry.text)
  }
  if (m.method === 'Runtime.exceptionThrown') {
    errors.push(m.params.exceptionDetails?.exception?.description || m.params.exceptionDetails?.text)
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
await send('Log.enable')
await send('Page.enable')
if (REWRITE_TO_PORT) {
  await send('Fetch.enable', { patterns: [{ urlPattern: '*' }] })
}

const evaluate = async (expression) => {
  const res = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
  if (res.result?.exceptionDetails) return { threw: res.result.exceptionDetails.text }
  return res.result?.result?.value
}

const goto = async (url) => {
  await send('Page.navigate', { url })
  await sleep(5000)
}

const snapshot = () =>
  evaluate(`({
    hash: location.hash,
    cards: document.querySelectorAll('.article-card').length,
    stateCards: document.querySelectorAll('.state-card').length,
    hasContent: !!document.querySelector('.article-card .content, .article-detail .content'),
    title: (document.querySelector('.article-card h2') || {}).textContent || '',
    detailTitle: (document.querySelector('.article-detail h1') || {}).textContent || '',
    text: document.body.innerText.replace(/\\s+/g, ' ').slice(0, 160),
  })`)

const results = []
errors.length = 0
await goto(`${PAGE_ORIGIN}/#/layout/articles`)
results.push(['全部文章页', await snapshot()])

await goto(`${PAGE_ORIGIN}/#/article/1`)
results.push(['文章详情页', await snapshot()])

/*
 * SPA 内部跳转 + 浏览器后退。
 *
 * 必须用真实点击而不是 Page.navigate：整页加载永远是好的，
 * 空白只出现在前端路由切换时（out-in 过渡被打断或被 rAF 节流卡住），
 * 而 jsdom 不跑 CSS 过渡，单测同样测不出来。
 */
const viewState = () =>
  evaluate(`(() => {
    const main = document.querySelector('.app-main')
    const view = main ? main.firstElementChild : null
    const style = view ? getComputedStyle(view) : null
    return {
      hash: location.hash,
      outletChildren: main ? main.childElementCount : -1,
      cards: document.querySelectorAll('.article-card').length,
      opacity: style ? style.opacity : 'no-view',
      height: view ? Math.round(view.getBoundingClientRect().height) : 0,
    }
  })()`)

/** delayAfterClick 很小 = 复现"进详情页马上按后退"打断过渡 */
const spaBack = async (label, delayAfterClick) => {
  await goto(`${PAGE_ORIGIN}/#/layout/articles`)
  await evaluate(`document.querySelector('.article-card').click()`)
  await sleep(delayAfterClick)
  await evaluate(`history.back()`)
  await sleep(1500)
  const state = await viewState()
  return { label, state, ok: state.outletChildren > 0 && state.opacity === '1' && state.height > 0 }
}

const spaCases = [await spaBack('进详情后等动画结束再后退', 700), await spaBack('进详情立刻后退（打断过渡）', 40)]

console.log(`页面来源: ${PAGE_ORIGIN}   后端请求改写: ${REWRITE_TO_PORT || '不改写(直连 9090)'}`)
for (const [name, snap] of results) {
  console.log(`\n--- ${name} ---`)
  console.log(JSON.stringify(snap, null, 2))
}
console.log('\n--- 控制台错误 ---')
const corsErrors = errors.filter((e) => /CORS|Access to XMLHttpRequest|Access to fetch/i.test(e))
console.log(corsErrors.length ? corsErrors.slice(0, 5).join('\n') : '(无 CORS 错误)')
const otherErrors = errors.filter(
  (e) => !/CORS|Access to XMLHttpRequest|Access to fetch|Failed to load resource/i.test(e),
)
console.log('--- 其它错误 ---')
console.log(otherErrors.length ? otherErrors.slice(0, 5).join('\n') : '(无)')

console.log('\n--- SPA 路由切换后后退 ---')
for (const c of spaCases) {
  console.log(`${c.ok ? 'PASS' : 'FAIL'}  ${c.label}: ${JSON.stringify(c.state)}`)
}
const blankCases = spaCases.filter((c) => !c.ok)

ws.close()
chrome.kill()
await sleep(400)
try {
  rmSync(userDataDir, { recursive: true, force: true })
} catch {
  /* ignore */
}
process.exit(blankCases.length ? 1 : 0)
