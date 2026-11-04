<template>
  <div class="ai-page">
    <!-- 提问区：全宽分区，容器与首页同宽（1280） -->
    <section class="ask-section" :class="{ 'is-thread': !isEmpty }">
      <div class="page-container ask-inner">
        <template v-if="isEmpty">
          <span class="index-badge">
            <span class="badge-dot"></span>
            已索引 {{ indexedCount }} 篇文章
          </span>
          <h1 class="hero-title">向 CodeSpace 文章库提问</h1>
          <p class="hero-lede">AI 助手会阅读你博客中的全部文章，并基于其中的观点、代码和案例给出可溯源的回答。</p>
        </template>

        <div class="ask-box">
          <svg
            class="ask-icon"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            aria-hidden="true"
          >
            <path
              d="M12 3l1.9 4.6L18.5 9.5 13.9 11.4 12 16l-1.9-4.6L5.5 9.5l4.6-1.9zM19 15l.8 2 2 .8-2 .8-.8 2-.8-2-2-.8 2-.8zM5 16l.6 1.5 1.5.6-1.5.6L5 20.2l-.6-1.5-1.5-.6 1.5-.6z"
            />
          </svg>
          <input
            v-model="inputMessage"
            type="text"
            class="ask-input"
            :disabled="isTyping"
            placeholder="例如：React 19 的 Server Components 和 SSR 有什么区别？"
            @keydown.enter.prevent="sendMessage"
          />
          <input ref="fileInputRef" type="file" accept="image/*" class="file-input" @change="handleImageUpload" />
          <button v-if="!isEmpty" type="button" class="ghost-btn" title="清空对话" @click="clearChat">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
              <path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2" />
            </svg>
          </button>
          <button type="button" class="ghost-btn" title="上传图片" @click="triggerFileUpload">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
              <rect x="3" y="3" width="18" height="18" rx="2" />
              <circle cx="8.5" cy="8.5" r="1.5" />
              <path d="M21 15l-5-5L5 21" />
            </svg>
          </button>
          <button
            type="button"
            class="ask-btn"
            :disabled="(!inputMessage.trim() && !selectedImage) || isTyping"
            @click="sendMessage"
          >
            提问
          </button>
        </div>

        <div v-if="selectedImage" class="image-preview">
          <img :src="selectedImage" alt="待发送的图片" />
          <button type="button" class="remove-btn" title="移除图片" @click="removeSelectedImage">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
              <path d="M18 6L6 18M6 6l12 12" />
            </svg>
          </button>
        </div>

        <div v-if="isEmpty" class="quick-prompts">
          <button
            v-for="(question, index) in quickQuestions"
            :key="index"
            type="button"
            class="pill"
            @click="sendQuickQuestion(question)"
          >
            {{ question }}
          </button>
        </div>
      </div>
    </section>

    <!-- 回答区：设计稿里的"示例回答"段落 -->
    <section v-if="!isEmpty" class="thread-section">
      <div class="page-container thread-inner">
        <template v-for="(message, index) in messages" :key="index">
          <!-- 我的提问 -->
          <div v-if="message.role === 'user'" class="ask-row">
            <div class="ask-col">
              <div class="bubble">{{ message.content }}</div>
              <img v-if="message.image" :src="message.image" alt="我上传的图片" class="bubble-image" />
              <span class="msg-time">{{ message.time }}</span>
            </div>
            <span class="msg-avatar mine">我</span>
          </div>

          <!-- 助手回答 -->
          <div v-else class="answer-block">
            <div class="answer-head">
              <span class="bot-tile">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                  <path d="M12 8V4H8" />
                  <rect x="4" y="8" width="16" height="12" rx="3" />
                  <path d="M2 14h2M20 14h2M15 13v2M9 13v2" />
                </svg>
              </span>
              <span class="answer-name">AI 文章助手</span>
              <span class="msg-time">{{ message.time }}</span>
            </div>

            <article class="answer-card">
              <h2 class="answer-title">{{ message.question }}</h2>
              <p v-for="(paragraph, pIndex) in message.paragraphs" :key="pIndex" class="answer-p">
                {{ paragraph }}
              </p>

              <div v-if="message.sources.length" class="sources">
                <p class="sources-label">参考文章</p>
                <div class="sources-grid">
                  <router-link
                    v-for="(source, sIndex) in message.sources"
                    :key="sIndex"
                    :to="{ name: 'ArticleList' }"
                    class="source-item"
                  >
                    <span class="source-index">{{ sIndex + 1 }}</span>
                    <span class="source-text">
                      <span class="source-title">{{ source.title }}</span>
                      <span class="source-meta">{{ source.date }} · {{ source.category }}</span>
                    </span>
                  </router-link>
                </div>
              </div>

              <div class="answer-foot">
                <span v-if="message.rated" class="rated-tip">感谢您的评价</span>
                <template v-else>
                  <button type="button" class="foot-btn" @click="rateMessage(index, 'up')">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                      <path
                        d="M14 9V5a3 3 0 00-3-3l-4 9v11h11.28a2 2 0 002-1.7l1.38-9a2 2 0 00-2-2.3zM7 22H4a2 2 0 01-2-2v-7a2 2 0 012-2h3"
                      />
                    </svg>
                    有用
                  </button>
                  <button type="button" class="foot-btn" @click="rateMessage(index, 'down')">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                      <path
                        d="M10 15v4a3 3 0 003 3l4-9V2H5.72a2 2 0 00-2 1.7l-1.38 9a2 2 0 002 2.3zm7-13h2.67A2.31 2.31 0 0122 4v7a2.31 2.31 0 01-2.33 2H17"
                      />
                    </svg>
                    没帮助
                  </button>
                </template>
              </div>
            </article>
          </div>
        </template>

        <!-- 输入状态 -->
        <div v-if="isTyping" class="typing">
          <span class="dot"></span>
          <span class="dot"></span>
          <span class="dot"></span>
        </div>
      </div>
    </section>

    <!-- 能力说明 -->
    <section v-if="isEmpty" class="capabilities">
      <div class="page-container cap-inner">
        <h2 class="cap-title">AI 助手能做什么</h2>
        <div class="cap-grid">
          <div class="cap-card">
            <span class="cap-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="11" cy="11" r="7" />
                <path d="M20 20l-4.3-4.3" />
              </svg>
            </span>
            <h3>跨文章检索</h3>
            <p>在全部文章中寻找答案，不必逐篇翻阅。</p>
          </div>
          <div class="cap-card">
            <span class="cap-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <path d="M7 8h4v4a3 3 0 01-3 3H7M13 8h4v4a3 3 0 01-3 3h-1" />
              </svg>
            </span>
            <h3>答案可溯源</h3>
            <p>每个回答都会标注参考文章来源，方便核实。</p>
          </div>
          <div class="cap-card">
            <span class="cap-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <path d="M9 18l-6-6 6-6M15 6l6 6-6 6" />
              </svg>
            </span>
            <h3>理解代码</h3>
            <p>基于文章中的代码示例解释实现细节。</p>
          </div>
        </div>
      </div>
    </section>

    <div ref="endRef"></div>
  </div>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { message as antMessage } from 'ant-design-vue'

const inputMessage = ref('')
const selectedImage = ref(null)
const messages = ref([])
const isTyping = ref(false)
const fileInputRef = ref(null)
const endRef = ref(null)

/** 目前问答走前端 mock，篇数与问答库一起写死；接上后端检索后改从这里取真实计数 */
const indexedCount = 128

const isEmpty = computed(() => messages.value.length === 0 && !isTyping.value)

const quickQuestions = [
  'React 19 新特性总结',
  'TypeScript 泛型最佳实践',
  '前端性能优化有哪些思路？',
  'Next.js App Router 入门',
]

/** 问答库：paragraphs 按段落给出，sources 是答案标注的参考文章 */
const qaDatabase = {
  'React 19 的 Server Components 和 SSR 有什么区别？': {
    paragraphs: [
      '虽然 Server Components 和 SSR 都在服务端发生，但它们解决的问题不同。SSR 关注的是「首屏渲染」：把组件在服务端渲染成 HTML 字符串，再发送给浏览器，目的是提升首屏速度和 SEO。',
      'Server Components 则关注的是「组件级别的数据获取和包体积」。它允许部分组件仅在服务端运行，可以直接访问数据库或文件系统，且其代码不会打包到客户端，从而减少前端 bundle 体积。',
      '在 React 19 中，两者可以结合使用：Server Components 负责数据获取和静态结构，SSR 负责快速输出初始 HTML，Client Components 负责交互。',
    ],
    sources: [
      { title: 'React 19 中你必须知道的 5 个变化', date: '2026-09-18', category: '前端框架' },
      { title: '深入理解 Server Components', date: '2026-09-10', category: '架构设计' },
      { title: 'SSR Hydration 原理与陷阱', date: '2026-08-22', category: '性能优化' },
    ],
  },
  'React 19 新特性总结': {
    paragraphs: [
      'React 19 把 Actions 正式引入表单：useActionState 管理提交态与错误信息，useFormStatus 让提交按钮自己感知 pending，不再需要手写一堆 loading 布尔值。',
      '编译器方向上，React Compiler 可以自动做记忆化，useMemo、useCallback 和 memo 的大多数场景不再需要人工添加。',
      '另外新增的 ref 作为 prop 传递、上下文在 Server/Client 之间的透传、以及 <Context.Provider> 可写作 <Context> 的简写，都是为了减少历史样板代码。',
    ],
    sources: [
      { title: 'React 19 中你必须知道的 5 个变化', date: '2026-09-18', category: '前端框架' },
      { title: '用 Actions 重写表单：从受控到声明式', date: '2026-09-02', category: '实践笔记' },
    ],
  },
  'TypeScript 泛型最佳实践': {
    paragraphs: [
      '泛型参数的命名要有语义：T 表示被包裹的类型，K/V 表示键值对，而 U、V 只是第二个、第三个占位，读者无从推断含义。',
      '约束优先于断言。能用 extends 收窄就不要用 as 强行绕过检查，as 会把真实存在的类型错误推到运行时。',
      '需要「保留字面量类型」时用 const 泛型约束（在 5.0 之后可直接写 <const T>），需要可组合的工具类型时优先考虑条件类型与 infer，而不是重载一堆签名。',
    ],
    sources: [
      { title: 'TypeScript 泛型进阶：从约束到条件类型', date: '2026-08-30', category: '类型系统' },
      { title: '为什么你的 infer 总写错', date: '2026-07-19', category: '类型系统' },
    ],
  },
  '前端性能优化有哪些思路？': {
    paragraphs: [
      '先量再改：用 Performance 面板和 Lighthouse 定位瓶颈，区分「加载慢」与「渲染慢」，前者是网络与包体积问题，后者多为主线程被长任务占满。',
      '加载侧的三板斧是路由与组件级代码分割、图片走合适尺寸与懒加载、把非首屏依赖延后（动态 import 或 preload 策略调整）。',
      '渲染侧则关注列表虚拟化、避免在渲染函数里创建新对象或数组、把昂贵计算放进 computed 或缓存，以及用 content-visibility 让屏外内容跳过渲染。',
    ],
    sources: [
      { title: '首屏 2 秒到 0.8 秒：一次真实的优化复盘', date: '2026-09-05', category: '性能优化' },
      { title: 'SSR Hydration 原理与陷阱', date: '2026-08-22', category: '性能优化' },
      { title: '长列表虚拟滚动的坑与解法', date: '2026-06-28', category: '实践笔记' },
    ],
  },
  'Next.js App Router 入门': {
    paragraphs: [
      'App Router 以文件夹为路由单元，layout.tsx 描述持久化的嵌套结构，page.tsx 描述该层的内容，路由组 (group) 只用于组织代码而不改变 URL。',
      '组件默认是 Server Component；需要 useState、useEffect 或事件绑定时，在文件首行加「use client」。',
      '这条边界要划在交互最小的那个叶子上，而不是整个页面。',
      '数据获取可以直接在 Server Component 里 await，路由段用 generateStaticParams 预渲染，动态数据则靠 revalidate 与路由段缓存配置控制新鲜度。',
    ],
    sources: [
      { title: 'Next.js App Router 迁移实录', date: '2026-09-12', category: '前端框架' },
      { title: '深入理解 Server Components', date: '2026-09-10', category: '架构设计' },
    ],
  },
}

const getCurrentTime = () => {
  const now = new Date()
  const hours = now.getHours().toString().padStart(2, '0')
  const minutes = now.getMinutes().toString().padStart(2, '0')
  return `${hours}:${minutes}`
}

/** 页面按设计稿整体滚动，所以把最新一条滚进视口，而不是滚动某个容器 */
const scrollToLatest = async () => {
  await nextTick()
  endRef.value?.scrollIntoView({ behavior: 'smooth', block: 'end' })
}

const triggerFileUpload = () => {
  fileInputRef.value?.click()
}

const handleImageUpload = (event) => {
  const file = event.target.files[0]
  if (file) {
    if (!file.type.startsWith('image/')) {
      antMessage.warning('请选择图片文件')
      return
    }
    const reader = new FileReader()
    reader.onload = (e) => {
      selectedImage.value = e.target.result
    }
    reader.readAsDataURL(file)
  }
  event.target.value = ''
}

const removeSelectedImage = () => {
  selectedImage.value = null
}

const sendQuickQuestion = (question) => {
  inputMessage.value = question
  sendMessage()
}

const sendMessage = async () => {
  const content = inputMessage.value.trim()
  if (!content && !selectedImage.value) return

  messages.value.push({
    role: 'user',
    content: content,
    image: selectedImage.value,
    time: getCurrentTime(),
  })

  inputMessage.value = ''
  selectedImage.value = null

  await scrollToLatest()

  isTyping.value = true

  setTimeout(
    async () => {
      const hit = qaDatabase[content]
      const paragraphs = hit
        ? hit.paragraphs
        : [
            `文章库里暂时没有直接回答「${content}」的内容。`,
            '换个说法再试一次，或者把问题缩小到具体的框架、报错信息和配置项。',
          ]

      isTyping.value = false

      messages.value.push({
        role: 'assistant',
        question: content || '（图片提问）',
        paragraphs,
        sources: hit ? hit.sources : [],
        time: getCurrentTime(),
        rated: false,
      })

      await scrollToLatest()
    },
    1000 + Math.random() * 1000,
  )
}

const rateMessage = (index, type) => {
  messages.value[index].rated = true
  antMessage.success(type === 'up' ? '感谢您的好评！' : '我们会继续改进~')
}

const clearChat = () => {
  if (messages.value.length === 0) return

  if (confirm('确定要清空当前对话吗？')) {
    messages.value = []
    antMessage.success('对话已清空')
  }
}
</script>

<style scoped>
/* ---------- 提问区（全宽分区） ---------- */
.ask-section {
  padding: 48px 0 40px;
  border-bottom: 1px solid var(--line);
}
.ask-inner {
  text-align: center;
}
/* 对话进行中：提问框收成一条细栏并吸顶，回答在它下面滚动 */
.ask-section.is-thread {
  position: sticky;
  top: var(--header-offset);
  z-index: 40;
  padding: 14px 0;
  background: rgba(249, 248, 242, 0.95);
  -webkit-backdrop-filter: blur(14px) saturate(150%);
  backdrop-filter: blur(14px) saturate(150%);
}
.index-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: var(--brand-soft);
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 500;
}
.badge-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: var(--brand);
}
.hero-title {
  margin: 24px 0 16px;
  color: var(--ink);
  font: 600 clamp(28px, 3vw, 40px)/1.15 var(--font-display);
  letter-spacing: -0.015em;
}
.hero-lede {
  max-width: 576px;
  margin: 0 auto 32px;
  color: var(--muted);
  font-size: 18px;
  line-height: 1.65;
}

/* 提问盒：设计稿 max-w-2xl 居中 */
.ask-box {
  display: flex;
  align-items: center;
  gap: 12px;
  max-width: 672px;
  margin: 0 auto;
  padding: 16px 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  box-shadow: var(--shadow-static);
  text-align: left;
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.ask-box:focus-within {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}
.ask-icon {
  flex-shrink: 0;
  width: 20px;
  height: 20px;
  color: var(--brand);
}
.ask-input {
  min-width: 0;
  flex: 1;
  border: 0;
  outline: none;
  color: var(--ink);
  background: transparent;
  font-size: 16px;
}
.ask-input::placeholder {
  color: var(--muted);
}
.ask-input:disabled {
  cursor: progress;
}
.file-input {
  display: none;
}
.ghost-btn {
  display: inline-grid;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  place-items: center;
  border: 0;
  border-radius: var(--radius-md);
  color: var(--muted);
  background: transparent;
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s;
}
.ghost-btn:hover {
  color: var(--ink);
  background: var(--soft);
}
.ghost-btn svg {
  width: 18px;
  height: 18px;
}
.ask-btn {
  flex-shrink: 0;
  padding: 8px 16px;
  border: 0;
  border-radius: 12px;
  color: var(--surface);
  background: var(--brand);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s;
}
.ask-btn:hover:not(:disabled) {
  background: var(--brand-dark);
}
.ask-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.image-preview {
  position: relative;
  display: inline-block;
  margin-top: 12px;
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
}
.image-preview img {
  display: block;
  width: 160px;
  height: 120px;
  object-fit: cover;
}
.remove-btn {
  position: absolute;
  top: 6px;
  right: 6px;
  display: inline-grid;
  width: 24px;
  height: 24px;
  place-items: center;
  border: 0;
  border-radius: 999px;
  color: var(--surface);
  background: rgba(26, 38, 24, 0.62);
  cursor: pointer;
}
.remove-btn svg {
  width: 14px;
  height: 14px;
}

.quick-prompts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  max-width: 672px;
  margin: 24px auto 0;
}
.pill {
  padding: 6px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--muted);
  background: transparent;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition:
    color 0.2s,
    border-color 0.2s,
    background 0.2s;
}
.pill:hover {
  border-color: var(--brand-300);
  color: var(--brand-700);
  background: var(--brand-soft);
}

/* ---------- 回答区 ---------- */
.thread-section {
  padding: 40px 0;
}
.thread-inner {
  display: flex;
  flex-direction: column;
  gap: 24px;
}
.ask-row {
  display: flex;
  flex-direction: row-reverse;
  align-items: flex-start;
  gap: 12px;
}
.ask-col {
  display: flex;
  min-width: 0;
  max-width: min(70%, 720px);
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}
.msg-avatar {
  display: grid;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 999px;
  color: var(--surface);
  background: var(--brand);
  font-size: 12px;
  font-weight: 500;
}
.bubble {
  padding: 10px 16px;
  border: 1px solid var(--brand);
  border-radius: var(--radius-lg);
  border-top-right-radius: 6px;
  color: var(--surface);
  background: var(--brand);
  font-size: 14px;
  line-height: 1.625;
  white-space: pre-wrap;
  word-break: break-word;
}
.bubble-image {
  max-width: 240px;
  border: 1px solid var(--line);
  border-radius: 12px;
}
.msg-time {
  padding: 0 4px;
  color: var(--muted);
  font-size: 12px;
}

.answer-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.bot-tile {
  display: grid;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: var(--radius-md);
  color: var(--surface);
  background: var(--brand);
}
.bot-tile svg {
  width: 16px;
  height: 16px;
}
.answer-name {
  color: var(--ink);
  font-size: 14px;
  font-weight: 600;
}

.answer-card {
  padding: 24px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  box-shadow: var(--shadow-static);
}
.answer-title {
  margin: 0 0 16px;
  color: var(--ink);
  font-size: 18px;
  font-weight: 600;
  line-height: 1.35;
  text-align: left;
}
.answer-p {
  margin: 0 0 16px;
  color: var(--ink);
  font-size: 14px;
  line-height: 1.625;
  text-align: left;
}
.answer-p:last-of-type {
  margin-bottom: 0;
}

.sources {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
  text-align: left;
}
.sources-label {
  margin: 0 0 12px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 500;
}
.sources-grid {
  display: grid;
  gap: 12px;
}
.source-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 12px;
  transition:
    background 0.2s,
    border-color 0.2s;
}
.source-item:hover {
  border-color: var(--brand-300);
  background: var(--soft);
}
.source-index {
  display: grid;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: var(--radius-md);
  color: var(--brand-700);
  background: var(--brand-soft);
  font-size: 12px;
  font-weight: 500;
}
.source-text {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}
.source-title {
  color: var(--ink);
  font-size: 14px;
  font-weight: 500;
  transition: color 0.2s;
}
.source-item:hover .source-title {
  color: var(--brand);
}
.source-meta {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
}

.answer-foot {
  display: flex;
  gap: 8px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}
.foot-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--muted);
  background: transparent;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition:
    color 0.2s,
    border-color 0.2s,
    background 0.2s;
}
.foot-btn:hover {
  border-color: var(--brand-300);
  color: var(--brand-700);
  background: var(--brand-soft);
}
.foot-btn svg {
  width: 14px;
  height: 14px;
}
.rated-tip {
  color: var(--muted);
  font-size: 12px;
}

.typing {
  display: flex;
  gap: 6px;
  align-self: flex-start;
  padding: 16px 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
}
.typing .dot {
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: var(--warm-500);
  animation: dot-bounce 1.4s infinite;
}
.typing .dot:nth-child(2) {
  animation-delay: 0.2s;
}
.typing .dot:nth-child(3) {
  animation-delay: 0.4s;
}
@keyframes dot-bounce {
  0%,
  60%,
  100% {
    transform: translateY(0);
  }
  30% {
    transform: translateY(-6px);
  }
}

/* ---------- 能力说明（整条暖色带） ---------- */
.capabilities {
  padding: 40px 0;
  border-top: 1px solid var(--line);
  background: var(--paper);
}
.cap-title {
  margin: 0 0 32px;
  color: var(--ink);
  font: 600 clamp(21.6px, 2vw, 28px)/1.25 var(--font-body);
  letter-spacing: -0.01em;
  text-align: center;
}
.cap-grid {
  display: grid;
  gap: 20px;
}
.cap-card {
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  text-align: left;
}
.cap-icon {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  margin-bottom: 16px;
  border-radius: 12px;
  color: var(--brand-700);
  background: var(--brand-soft);
}
.cap-icon svg {
  width: 20px;
  height: 20px;
}
.cap-card h3 {
  margin: 0 0 4px;
  color: var(--ink);
  font-size: 14px;
  font-weight: 600;
}
.cap-card p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.625;
}

@media (min-width: 640px) {
  .sources-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .cap-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (min-width: 1024px) {
  .ask-section {
    padding: 64px 0 48px;
  }
  .thread-section {
    padding: 56px 0;
  }
  .answer-card {
    padding: 32px;
  }
  .capabilities {
    padding: 56px 0;
  }
}

@media (max-width: 700px) {
  .ask-section {
    padding: 32px 0 24px;
  }
  .ask-section.is-thread {
    padding: 10px 0;
  }
  .hero-title {
    margin-top: 18px;
    font-size: 26px;
  }
  .hero-lede {
    margin-bottom: 24px;
    font-size: 16px;
  }
  .ask-box {
    padding: 12px 14px;
  }
  .thread-section,
  .capabilities {
    padding: 24px 0;
  }
  .ask-col {
    max-width: 84%;
  }
}

@media (prefers-reduced-motion: reduce) {
  .typing .dot {
    animation: none;
  }
}
</style>
