<template>
  <div class="chat-page page-container">
    <div class="chat-layout">
      <!-- 主聊天面板 -->
      <div class="chat-main glass">
        <div class="chat-topbar">
          <b class="title">💬 聊天室</b>
          <span class="conn-chip" :class="{ on: isConnected }">
            <i></i>{{ isConnected ? '已连接' : connectionStatusText }}
          </span>
          <span class="conn-chip count-chip">在线 {{ onlineCount }} 人</span>
          <span class="spacer"></span>
          <button type="button" class="btn-ghost refresh-btn" @click="reconnect">⟳ 刷新</button>
        </div>

        <div ref="listRef" class="chat-stream">
          <div v-if="messages.length === 0" class="chat-empty">
            <el-icon class="chat-empty__icon"><ChatLineSquare /></el-icon>
            <h2>聊天室是空的</h2>
            <p>{{ isConnected ? '发送第一条消息，让大家看到你' : emptyHint }}</p>
          </div>

          <template v-for="message in messages" :key="message.id">
            <span v-if="message.type === 'system'" class="sys-chip">{{ message.content }}</span>
            <div v-else class="msg-row" :class="{ me: message.isSelf }">
              <span class="mini-avatar">{{ initialOf(message.senderName) }}</span>
              <div class="msg-body">
                <div class="m-name">{{ message.senderName }} · {{ message.time }}</div>
                <div class="msg-bubble">{{ message.content }}</div>
              </div>
            </div>
          </template>
        </div>

        <div class="chat-inputbar">
          <div class="chat-input-row">
            <el-input
              v-model="messageInput"
              type="textarea"
              :autosize="{ minRows: 1, maxRows: 4 }"
              :placeholder="isConnected ? '输入消息…' : '连接后可发送消息…'"
              :disabled="!isConnected"
              resize="none"
              @keydown.enter.exact.prevent="sendMessage"
            />
            <button type="button" class="emo" title="表情" @click="insertEmoji">😊</button>
            <button
              type="button"
              class="btn-primary send-btn"
              :disabled="!isConnected || !messageInput.trim()"
              @click="sendMessage"
            >
              发送 ➤
            </button>
          </div>
          <p class="chat-hint">
            <template v-if="isConnected"><b>● 已连接</b> · Enter 发送 · Shift + Enter 换行</template>
            <template v-else>
              {{ connectionStatusText }}，
              <button type="button" class="hint-link" @click="reconnect">重新连接</button>
            </template>
          </p>
        </div>
      </div>

      <!-- 右侧：在线成员 / 公告 -->
      <aside class="chat-side">
        <div class="side-card glass">
          <h3><i class="dot-mint"></i>在线成员 · {{ onlineCount }}</h3>
          <div v-if="onlineUsers.length" class="member-list">
            <div
              v-for="user in onlineUsers"
              :key="user.id"
              class="member-row"
              :class="{ 'is-self': user.id === currentUserId }"
            >
              <span class="mini-avatar md">{{ initialOf(user.name) }}</span>
              <div class="m-meta">
                <b>{{ user.name }}</b>
                <small>{{ user.id === currentUserId ? '我 · 刚刚活跃' : '刚刚活跃' }}</small>
              </div>
              <span class="st st-mint"></span>
            </div>
          </div>
          <p v-else class="side-empty">还没有人加入聊天室</p>
        </div>

        <div class="side-card glass announce-card">
          <h3><i class="dot-amber"></i>聊天室公告</h3>
          <p class="announce-text">
            请文明发言，禁止发布违法内容。技术讨论欢迎直接贴代码，生活闲聊请保持善意。
          </p>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { ChatLineSquare } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/authStore'
import router from '@/router'
import { API_BASE_URL } from '@/utils/request'

/** 聊天室 WebSocket 基址跟随后端 HTTP 基址推导，避免硬编码 localhost 导致换环境连不上 */
const WS_BASE_URL = API_BASE_URL.replace(/^http/, 'ws')

const ws = ref(null)
const messageInput = ref('')
const messages = ref([])
const isConnected = ref(false)
const connectionStatusText = ref('未连接')
const onlineUsers = ref([])
const onlineCount = ref(0)
const currentUserId = ref('')
const listRef = ref(null)
const connectionError = ref('')
const authStore = useAuthStore()

const emptyHint = computed(() => (connectionError.value ? '连接未建立，可点击下方重新连接' : '正在连接聊天室…'))

/** 头像位显示名字首字，与设计稿的字母头像一致 */
const initialOf = (name) => (name ? String(name).trim().charAt(0) : '?')

/**
 * 从自己的 token 里取出 userId。
 *
 * 只解 payload 不验签——签名由后端把关，这里只是为了知道"哪条气泡是我发的"。
 * 之前是从广播文本里抓"用户 X 加入了聊天室"，别人加入时把自己覆盖掉了。
 */
const readUserIdFromToken = (token) => {
  const payload = token?.split('.')[1]
  if (!payload) return ''
  try {
    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4)
    return String(JSON.parse(atob(padded)).id ?? '')
  } catch {
    return ''
  }
}

const formatTime = (epochMs) =>
  new Date(Number(epochMs) || Date.now()).toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  })

const scrollToBottom = async () => {
  await nextTick()
  const el = listRef.value
  if (el) el.scrollTop = el.scrollHeight
}

const addMessage = (message) => {
  messages.value.push({ ...message, id: Date.now() + Math.random() })
  scrollToBottom()
}

const connect = () => {
  const token = authStore.token
  if (!token) {
    connectionStatusText.value = '未登录'
    addMessage({ type: 'system', content: '系统消息：请先登录后再进入聊天室' })
    router.push({ name: 'UserLogin' })
    return
  }

  currentUserId.value = readUserIdFromToken(token)

  try {
    // token 属于敏感信息，不要打印到控制台
    ws.value = new WebSocket(`${WS_BASE_URL}/channel/echo/${token}`)
  } catch {
    connectionError.value = '连接失败'
    connectionStatusText.value = '连接失败'
    addMessage({ type: 'system', content: '系统消息：无法建立连接，请检查后端服务是否已启动' })
    return
  }

  ws.value.onopen = () => {
    isConnected.value = true
    connectionError.value = ''
    connectionStatusText.value = '已连接'
    addMessage({ type: 'system', content: '系统消息：连接已建立' })
  }

  ws.value.onmessage = (event) => handleMessage(event.data)

  ws.value.onclose = () => {
    isConnected.value = false
    if (!connectionError.value) connectionStatusText.value = '已断开'
    onlineUsers.value = []
    onlineCount.value = 0
    addMessage({ type: 'system', content: '系统消息：连接已关闭' })
  }

  // WebSocket 的 error 事件没有 message 字段，旧代码拼出来的永远是 "发生错误: undefined"
  ws.value.onerror = () => {
    connectionError.value = '连接失败'
    connectionStatusText.value = '连接失败'
    addMessage({ type: 'system', content: '系统消息：连接失败，请确认后端已启动且 WebSocket 开关已开启' })
  }
}

/** 顶栏「⟳ 刷新」：断开旧连接后重新握手 */
const reconnect = () => {
  if (ws.value) {
    ws.value.close()
    ws.value = null
  }
  connect()
}

const handleMessage = (data) => {
  if (typeof data !== 'string') return

  if (data.startsWith('系统消息：')) {
    addMessage({ type: 'system', content: data })

    const presenceMatch = data.match(/用户 (\d+) (加入了|离开了)聊天室/)
    if (!presenceMatch) return

    const [, userId, action] = presenceMatch
    if (action === '加入了') {
      if (!onlineUsers.value.some((user) => user.id === userId)) {
        onlineUsers.value.push({ id: userId, name: `用户${userId}` })
      }
    } else {
      onlineUsers.value = onlineUsers.value.filter((user) => user.id !== userId)
    }

    const countMatch = data.match(/当前在线人数：(\d+)/)
    if (countMatch) onlineCount.value = Number(countMatch[1])
    return
  }

  // 普通消息格式由后端 EchoChannel 拼装：[epochMs] userId: 内容
  const parsed = data.match(/^\[(\d+)\]\s+(\S+):\s+([\s\S]*)$/)
  if (!parsed) return

  const [, epoch, senderId, content] = parsed
  addMessage({
    type: 'user',
    senderId,
    senderName: `用户${senderId}`,
    isSelf: senderId === currentUserId.value,
    content,
    time: formatTime(epoch),
  })
}

const sendMessage = () => {
  const content = messageInput.value.trim()
  if (!content || !ws.value || ws.value.readyState !== WebSocket.OPEN) return
  ws.value.send(content)
  messageInput.value = ''
}

const insertEmoji = () => {
  messageInput.value += '😊'
}

const closeConnection = () => {
  if (ws.value) {
    ws.value.close()
    ws.value = null
  }
}

const clearMessages = () => {
  messages.value = []
}

onMounted(connect)

onUnmounted(closeConnection)
</script>

<style scoped>
/* ---------- 页面容器（fit：整列锁定，内部滚动） ---------- */
.chat-page {
  display: flex;
  flex-direction: column;
  padding-top: 24px;
  padding-bottom: 24px;
}

.chat-layout {
  display: grid;
  flex: 1;
  min-height: 0;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 22px;
  align-items: stretch;
  width: 100%;
}

.chat-main {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
  border-radius: var(--radius-lg);
}

/* ---------- 顶栏 ---------- */
.chat-topbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  flex: none;
  padding: 16px 24px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.09);
  background: rgba(255, 255, 255, 0.04);
}
.chat-topbar b.title {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 900;
}
.conn-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 15px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 999px;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.06);
  font-family: var(--font-mono);
  font-size: 12px;
}
.conn-chip.on {
  border-color: rgba(125, 255, 196, 0.3);
  color: var(--mint);
  background: rgba(125, 255, 196, 0.1);
}
.conn-chip i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--ink-faint);
}
.conn-chip.on i {
  background: var(--mint);
  box-shadow: 0 0 10px var(--mint);
  animation: pulse 2s infinite;
}
.chat-topbar .spacer {
  flex: 1;
}
.btn-ghost {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 7px 16px;
  border: 1px solid var(--glass-border);
  border-radius: 999px;
  color: var(--ink);
  background: rgba(255, 255, 255, 0.05);
  font-family: var(--font-body);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.3s;
}
.btn-ghost:hover {
  background: rgba(255, 255, 255, 0.11);
  transform: translateY(-2px);
}
.btn-primary {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 11px 24px;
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

/* ---------- 消息流（fit：撑满面板高度，内部滚动） ---------- */
.chat-stream {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  gap: 16px;
  padding: 24px 26px 16px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, 0.18) transparent;
}
.chat-stream::-webkit-scrollbar {
  width: 5px;
}
.chat-stream::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
}
.chat-empty {
  margin: auto;
  color: var(--ink-faint);
  text-align: center;
}
.chat-empty__icon {
  font-size: 46px;
  color: var(--ink-faint);
  opacity: 0.7;
}
.chat-empty h2 {
  margin: 12px 0 4px;
  color: var(--ink);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
}
.chat-empty p {
  margin: 0;
  font-size: 13px;
}

.sys-chip {
  align-self: center;
  padding: 6px 16px;
  border: 1px dashed rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  color: var(--ink-faint);
  background: rgba(255, 255, 255, 0.05);
  font-family: var(--font-mono);
  font-size: 11.5px;
  text-align: center;
  animation: message-in 0.22s ease;
}
.chat-divider {
  display: flex;
  gap: 14px;
  align-items: center;
  align-self: center;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11px;
}
.chat-divider::before,
.chat-divider::after {
  content: '';
  width: 64px;
  height: 1px;
  background: rgba(255, 255, 255, 0.1);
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
.mini-avatar.md {
  width: 34px;
  height: 34px;
  font-size: 12.5px;
}

.msg-row {
  display: flex;
  gap: 12px;
  max-width: 84%;
  animation: message-in 0.22s ease;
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
}
.msg-row.me .msg-bubble {
  border-color: rgba(167, 139, 255, 0.35);
  border-radius: 16px;
  border-top-right-radius: 4px;
  color: var(--ink);
  background: linear-gradient(120deg, rgba(167, 139, 255, 0.32), rgba(89, 227, 255, 0.22));
}
.msg-bubble .code {
  padding: 2px 8px;
  border: 1px solid rgba(125, 255, 196, 0.22);
  border-radius: 6px;
  color: var(--mint);
  background: rgba(125, 255, 196, 0.08);
  font-family: var(--font-mono);
  font-size: 11.5px;
}
.msg-time {
  margin-top: 6px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 10.5px;
}
.msg-row.me .msg-time {
  text-align: right;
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
@keyframes message-in {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
}

/* ---------- 输入区 ---------- */
.chat-inputbar {
  flex: none;
  padding: 14px 20px 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
  background: rgba(255, 255, 255, 0.04);
}
.chat-input-row {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 6px 6px 6px 18px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.07);
  transition:
    border-color 0.3s,
    box-shadow 0.3s;
}
.chat-input-row:focus-within {
  border-color: rgba(89, 227, 255, 0.5);
  box-shadow: 0 0 0 3px rgba(89, 227, 255, 0.1);
}
.chat-input-row :deep(.el-textarea__inner) {
  padding: 6px 0;
  color: var(--ink);
  background: transparent;
  box-shadow: none;
  font-size: 13.5px;
  line-height: 1.6;
}
.chat-input-row :deep(.el-textarea__inner::placeholder) {
  color: var(--ink-faint);
}
.chat-input-row .emo {
  flex: none;
  width: 38px;
  height: 38px;
  border: none;
  border-radius: 50%;
  color: var(--ink-dim);
  background: none;
  font-size: 17px;
  cursor: pointer;
  transition: background 0.3s;
}
.chat-input-row .emo:hover {
  background: rgba(255, 255, 255, 0.12);
}
.chat-input-row .send-btn {
  flex: none;
  padding: 10px 24px;
}
.chat-hint {
  margin: 10px 0 0;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11px;
  text-align: center;
}
.chat-hint b {
  color: var(--mint);
  font-weight: 400;
}
.hint-link {
  padding: 0;
  border: 0;
  color: var(--cyan);
  background: transparent;
  font: inherit;
  cursor: pointer;
}
.hint-link:hover {
  text-decoration: underline;
}

/* ---------- 右侧：在线成员 / 公告 ---------- */
.chat-side {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-height: 0;
  overflow-y: auto;
  position: sticky;
  top: 96px;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, 0.18) transparent;
}
.side-card {
  flex: none;
  padding: 24px;
  border-radius: var(--radius-md);
}
.side-card h3 {
  display: flex;
  gap: 9px;
  align-items: center;
  margin-bottom: 16px;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
}
.side-card h3 i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.dot-mint {
  background: var(--mint);
  box-shadow: 0 0 10px var(--mint);
}
.dot-amber {
  background: var(--amber);
  box-shadow: 0 0 10px var(--amber);
}
.member-list {
  display: flex;
  flex-direction: column;
}
.member-row {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 10px 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.3s;
}
.member-row:hover {
  background: rgba(255, 255, 255, 0.07);
}
.member-row.is-self {
  background: rgba(167, 139, 255, 0.14);
}
.member-row .m-meta {
  min-width: 0;
}
.member-row .m-meta b {
  display: block;
  overflow: hidden;
  font-size: 13.5px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.member-row .m-meta small {
  color: var(--ink-faint);
  font-size: 11px;
}
.member-row .st {
  flex: none;
  width: 8px;
  height: 8px;
  margin-left: auto;
  border-radius: 50%;
}
.st-mint {
  background: var(--mint);
  box-shadow: 0 0 8px var(--mint);
}
.side-empty {
  margin: 0;
  color: var(--ink-faint);
  font-size: 12.5px;
}
.announce-card {
  border-color: rgba(255, 196, 107, 0.25);
  background:
    linear-gradient(150deg, rgba(255, 196, 107, 0.12), rgba(255, 122, 217, 0.08)),
    var(--glass);
}
.announce-text {
  margin: 0;
  color: var(--ink-dim);
  font-size: 13px;
  line-height: 1.7;
}

@keyframes pulse {
  50% {
    opacity: 0.4;
  }
}

/* ---------- 窄屏回退（全局 fit 在 ≤1020px 关闭，恢复页面滚动） ---------- */
@media (max-width: 1020px) {
  .chat-layout {
    height: calc(100vh - var(--header-offset) - 88px);
    min-height: 520px;
  }
}
@media (max-width: 768px) {
  .chat-page {
    padding-top: 16px;
    padding-bottom: 16px;
  }
  .chat-layout {
    display: flex;
    flex-direction: column;
    height: auto;
    min-height: 0;
    gap: 16px;
  }
  .chat-main {
    height: calc(100vh - var(--header-offset) - 64px);
    min-height: 460px;
  }
  .chat-side {
    position: static;
    overflow: visible;
  }
  .chat-stream {
    padding: 18px 16px 12px;
  }
  .msg-row {
    max-width: 92%;
  }
  .chat-topbar {
    padding: 12px 16px;
  }
  .chat-inputbar {
    padding: 12px 12px 10px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .msg-row,
  .sys-chip {
    animation: none;
  }
  .conn-chip.on i {
    animation: none;
  }
}
</style>
