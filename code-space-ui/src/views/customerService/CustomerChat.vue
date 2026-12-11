<template>
  <div class="cs-page page-container">
    <!-- 提问区 -->
    <div class="ask-hero" :class="{ 'is-thread': !isEmpty }">
      <template v-if="isEmpty">
        <span class="indexed-chip">✦ 已索引 {{ indexedCount }} 篇文章</span>
        <h1>向 <span class="grad">CodeSpace 文章库</span>提问</h1>
        <p class="lede">AI 助手会阅读博客中的全部文章，并基于其中的观点、代码和案例给出可溯源的回答。</p>
      </template>

      <div class="ask-input">
        <input
          v-model="inputMessage"
          type="text"
          class="ask-field"
          :disabled="isTyping"
          placeholder="试着问：暗色主题下玻璃卡片的模糊值给多少？"
          @keydown.enter.prevent="sendMessage"
        />
        <input ref="fileInputRef" type="file" accept="image/*" class="file-input" @change="handleImageUpload" />
        <button v-if="!isEmpty" type="button" class="att" title="清空对话" @click="clearChat">🗑</button>
        <button type="button" class="att" title="上传图片" @click="triggerFileUpload">🖼</button>
        <button
          type="button"
          class="btn-primary"
          :disabled="(!inputMessage.trim() && !selectedImage) || isTyping"
          @click="sendMessage"
        >
          发送 ➤
        </button>
      </div>

      <div v-if="selectedImage" class="image-preview">
        <img :src="selectedImage" alt="待发送的图片" />
        <button type="button" class="remove-btn" title="移除图片" @click="removeSelectedImage">✕</button>
      </div>

      <div v-if="isEmpty" class="quick-qs">
        <button
          v-for="(question, index) in quickQuestions"
          :key="index"
          type="button"
          class="tag-pill"
          @click="sendQuickQuestion(question)"
        >
          {{ question }}
        </button>
      </div>
    </div>

    <!-- 问答区 -->
    <div v-if="!isEmpty" class="thread">
      <template v-for="(message, index) in messages" :key="index">
        <!-- 我的提问 -->
        <div v-if="message.role === 'user'" class="msg-row me">
          <span class="mini-avatar">我</span>
          <div class="msg-body">
            <div class="m-name">我 · {{ message.time }}</div>
            <div class="msg-bubble">{{ message.content }}</div>
            <img v-if="message.image" :src="message.image" alt="我上传的图片" class="bubble-image" />
          </div>
        </div>

        <!-- 助手回答 -->
        <div v-else class="msg-row">
          <span class="mini-avatar">AI</span>
          <div class="msg-body">
            <div class="m-name">AI 文章助手 · {{ message.time }}</div>
            <article class="answer-card glass">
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
                  <button type="button" class="foot-btn" @click="rateMessage(index, 'up')">👍 有用</button>
                  <button type="button" class="foot-btn" @click="rateMessage(index, 'down')">👎 没帮助</button>
                </template>
              </div>
            </article>
          </div>
        </div>
      </template>

      <!-- 输入状态 -->
      <div v-if="isTyping" class="msg-row">
        <span class="mini-avatar">AI</span>
        <div class="msg-body">
          <div class="m-name">AI 文章助手 正在输入…</div>
          <div class="msg-bubble typing-bubble"><i></i><i></i><i></i></div>
        </div>
      </div>
    </div>

    <!-- 能力说明 / 引导 -->
    <div class="caps-row">
      <div class="side-card glass">
        <h3><i></i>助手能力</h3>
        <div class="cap-list">
          <div class="cap-item">
            <b>🔍 跨文章检索</b>
            <p>在全部文章中寻找答案，不必逐篇翻阅。</p>
          </div>
          <div class="cap-item">
            <b>📎 答案可溯源</b>
            <p>每个回答都会标注参考文章来源，方便核实。</p>
          </div>
          <div class="cap-item">
            <b>⌨️ 代码示例解读</b>
            <p>基于文章中的代码示例解释实现细节。</p>
          </div>
        </div>
      </div>
      <div class="join-card">
        <h3>没找到答案？</h3>
        <p>去聊天室向 3,000+ 创作者直接提问。</p>
        <button type="button" class="btn-primary join-btn" @click="goChatroom">进入聊天室</button>
      </div>
    </div>

    <div ref="endRef"></div>
  </div>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { message as antMessage } from 'ant-design-vue'
import router from '@/router'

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

/** 页面容器自身滚动，把最新一条滚进视口 */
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

const goChatroom = () => {
  router.push({ name: 'Message' })
}
</script>

<style scoped>
/* ---------- 页面容器（fit：整列锁定，容器自身滚动） ---------- */
.cs-page {
  display: flex;
  flex-direction: column;
  padding-top: 0;
  padding-bottom: 24px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, 0.18) transparent;
}
.cs-page::-webkit-scrollbar {
  width: 5px;
}
.cs-page::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
}

/* ---------- 提问区 ---------- */
.ask-hero {
  flex: none;
  padding: 22px 0 8px;
  text-align: center;
}
.indexed-chip {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 20px;
  padding: 7px 18px;
  border: 1px dashed rgba(125, 255, 196, 0.35);
  border-radius: 999px;
  color: var(--mint);
  background: rgba(125, 255, 196, 0.08);
  font-family: var(--font-mono);
  font-size: 12.5px;
}
.ask-hero h1 {
  margin-bottom: 12px;
  font-family: var(--font-display);
  font-size: clamp(30px, 4vw, 46px);
  font-weight: 900;
  line-height: 1.25;
}
.ask-hero h1 .grad {
  background: linear-gradient(100deg, var(--cyan), var(--violet), var(--magenta));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.ask-hero p.lede {
  max-width: 40em;
  margin: 0 auto 30px;
  color: var(--ink-dim);
  font-size: 15px;
  line-height: 1.7;
}
.ask-input {
  display: flex;
  gap: 12px;
  align-items: center;
  width: min(720px, 100%);
  margin: 0 auto 16px;
  padding: 8px 8px 8px 22px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  -webkit-backdrop-filter: blur(18px);
  backdrop-filter: blur(18px);
  box-shadow: var(--shadow-glass), inset 0 1px 0 rgba(255, 255, 255, 0.2);
  text-align: left;
  transition: border-color 0.3s;
}
.ask-input:focus-within {
  border-color: rgba(89, 227, 255, 0.5);
}
.ask-input .ask-field {
  min-width: 0;
  flex: 1;
  border: 0;
  outline: none;
  color: var(--ink);
  background: transparent;
  font-family: var(--font-body);
  font-size: 14px;
}
.ask-input .ask-field::placeholder {
  color: var(--ink-faint);
}
.ask-input .ask-field:disabled {
  cursor: progress;
}
.file-input {
  display: none;
}
.ask-input .att {
  flex: none;
  width: 38px;
  height: 38px;
  border: none;
  border-radius: 50%;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.08);
  font-size: 15px;
  cursor: pointer;
  transition: all 0.3s;
}
.ask-input .att:hover {
  background: rgba(255, 255, 255, 0.16);
}
.btn-primary {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  flex: none;
  padding: 10px 26px;
  border: none;
  border-radius: 999px;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet) 70%, var(--magenta));
  background-size: 160% 100%;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 6px 24px rgba(120, 160, 255, 0.4);
  transition: all 0.35s;
}
.btn-primary:hover:not(:disabled) {
  background-position: 90% 0;
  transform: translateY(-2px);
  box-shadow: 0 10px 32px rgba(150, 130, 255, 0.55);
}
.btn-primary:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
.image-preview {
  position: relative;
  display: inline-block;
  margin-bottom: 16px;
  border: 1px solid var(--glass-border);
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
  color: var(--ink);
  background: rgba(11, 13, 28, 0.72);
  font-size: 12px;
  cursor: pointer;
}
.quick-qs {
  display: flex;
  gap: 9px;
  justify-content: center;
  flex-wrap: wrap;
}
.tag-pill {
  padding: 7px 15px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  border-radius: 999px;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.05);
  font-family: var(--font-body);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.3s;
}
.tag-pill:hover {
  border-color: transparent;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  transform: translateY(-2px);
}

/* ---------- 问答区 ---------- */
.thread {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: 100%;
  max-width: 880px;
  flex: none;
  margin: 0 auto;
  padding: 18px 0 6px;
}
.mini-avatar {
  display: grid;
  flex: none;
  width: 26px;
  height: 26px;
  place-items: center;
  border-radius: 50%;
  color: #0b0d1c;
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  font-size: 11px;
  font-weight: 700;
}
.msg-row {
  display: flex;
  gap: 12px;
  max-width: 84%;
  animation: msg-in 0.25s ease;
}
.msg-row.me {
  flex-direction: row-reverse;
  align-self: flex-end;
}
.msg-row .mini-avatar {
  width: 36px;
  height: 36px;
  margin-top: 22px;
  font-size: 13px;
}
.msg-body {
  min-width: 0;
}
.msg-body .m-name {
  margin-bottom: 6px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11.5px;
}
.msg-row.me .m-name {
  text-align: right;
}
.msg-bubble {
  padding: 12px 16px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 16px;
  border-top-left-radius: 4px;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.07);
  font-size: 13.5px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
  box-shadow: 0 6px 18px rgba(4, 6, 20, 0.3);
  text-align: left;
}
.msg-row.me .msg-bubble {
  border-color: rgba(167, 139, 255, 0.35);
  border-radius: 16px;
  border-top-right-radius: 4px;
  color: var(--ink);
  background: linear-gradient(120deg, rgba(167, 139, 255, 0.32), rgba(89, 227, 255, 0.22));
}
.bubble-image {
  display: block;
  max-width: 240px;
  margin-top: 8px;
  border: 1px solid var(--glass-border);
  border-radius: 12px;
}
.typing-bubble {
  display: inline-flex;
  gap: 5px;
  align-items: center;
  padding: 14px 16px;
}
.typing-bubble i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--cyan);
  animation: tp 1.2s ease-in-out infinite;
}
.typing-bubble i:nth-child(2) {
  animation-delay: 0.15s;
}
.typing-bubble i:nth-child(3) {
  animation-delay: 0.3s;
}
@keyframes tp {
  30% {
    opacity: 0.35;
    transform: translateY(-5px);
  }
}
@keyframes msg-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
}

.answer-card {
  padding: 22px 24px;
  border-radius: var(--radius-md);
  text-align: left;
}
.answer-title {
  margin: 0 0 14px;
  color: var(--ink);
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 700;
  line-height: 1.4;
}
.answer-p {
  margin: 0 0 14px;
  color: var(--ink-dim);
  font-size: 13.5px;
  line-height: 1.8;
}
.answer-p:last-of-type {
  margin-bottom: 0;
}
.sources {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
}
.sources-label {
  margin: 0 0 12px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11.5px;
}
.sources-grid {
  display: grid;
  gap: 12px;
}
.source-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  padding: 12px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 12px;
  transition:
    background 0.3s,
    border-color 0.3s;
}
.source-item:hover {
  border-color: rgba(89, 227, 255, 0.4);
  background: rgba(89, 227, 255, 0.06);
}
.source-index {
  display: grid;
  flex: none;
  width: 30px;
  height: 30px;
  place-items: center;
  border-radius: 10px;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet));
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 700;
}
.source-text {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}
.source-title {
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 600;
  transition: color 0.3s;
}
.source-item:hover .source-title {
  color: var(--cyan);
}
.source-meta {
  margin-top: 2px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11px;
}
.answer-foot {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
}
.foot-btn {
  padding: 6px 14px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 999px;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.05);
  font-family: var(--font-body);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s;
}
.foot-btn:hover {
  border-color: transparent;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
}
.rated-tip {
  color: var(--mint);
  font-family: var(--font-mono);
  font-size: 12px;
}

/* ---------- 能力说明 / 引导（fit：两列压缩） ---------- */
.caps-row {
  display: grid;
  flex: none;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  max-width: 880px;
  margin: 4px auto 0;
  width: 100%;
}
.side-card {
  padding: 16px 18px;
  border-radius: var(--radius-md);
}
.side-card h3 {
  display: flex;
  gap: 9px;
  align-items: center;
  margin-bottom: 10px;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
}
.side-card h3 i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--violet);
  box-shadow: 0 0 10px var(--violet);
}
.cap-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.cap-item b {
  font-size: 14px;
  font-weight: 600;
}
.cap-item p {
  margin: 2px 0 0;
  color: var(--ink-faint);
  font-size: 12.5px;
  line-height: 1.65;
}
.join-card {
  position: relative;
  padding: 16px 18px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: var(--radius-md);
  background: linear-gradient(140deg, rgba(167, 139, 255, 0.2), rgba(89, 227, 255, 0.12) 55%, rgba(255, 122, 217, 0.16));
  -webkit-backdrop-filter: blur(var(--blur));
  backdrop-filter: blur(var(--blur));
  box-shadow: var(--shadow-glass), inset 0 1px 0 rgba(255, 255, 255, 0.25);
  overflow: hidden;
}
.join-card h3 {
  margin-bottom: 10px;
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
}
.join-card p {
  margin-bottom: 10px;
  color: var(--ink-dim);
  font-size: 13px;
}
.join-card .join-btn {
  width: 100%;
  justify-content: center;
}

/* ---------- 对话进行中：提问框吸顶压缩 ---------- */
.ask-hero.is-thread {
  position: sticky;
  top: 0;
  z-index: 30;
  margin: 0 -24px 6px;
  padding: 12px 24px 10px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.09);
  background: rgba(11, 13, 28, 0.86);
  -webkit-backdrop-filter: blur(18px) saturate(150%);
  backdrop-filter: blur(18px) saturate(150%);
}
.ask-hero.is-thread .ask-input {
  margin-bottom: 0;
}

@media (min-width: 1024px) {
  .ask-hero.is-thread {
    margin: 0 -32px 6px;
    padding: 12px 32px 10px;
  }
}

/* ---------- 窄屏回退 ---------- */
@media (max-width: 1020px) {
  .cs-page {
    overflow: visible;
  }
}
@media (max-width: 700px) {
  .ask-hero {
    padding-top: 16px;
  }
  .ask-hero h1 {
    font-size: 26px;
  }
  .ask-hero p.lede {
    margin-bottom: 22px;
    font-size: 14px;
  }
  .ask-input {
    padding: 6px 6px 6px 16px;
  }
  .thread {
    padding-top: 14px;
  }
  .msg-row {
    max-width: 94%;
  }
  .caps-row {
    grid-template-columns: 1fr;
  }
  .join-card {
    padding: 18px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .msg-row {
    animation: none;
  }
  .typing-bubble i {
    animation: none;
  }
}
</style>
