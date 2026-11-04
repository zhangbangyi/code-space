<template>
  <div class="chatroom-page">
    <section class="chatroom">
      <div class="chatroom-body">
        <div class="room-column">
          <!-- 消息流 -->
          <div ref="listRef" class="message-list">
            <div v-if="messages.length === 0" class="room-empty">
              <el-icon class="room-empty__icon"><ChatLineSquare /></el-icon>
              <h2>聊天室是空的</h2>
              <p class="muted">{{ isConnected ? '发送第一条消息，让大家看到你' : emptyHint }}</p>
            </div>

            <div
              v-for="message in messages"
              :key="message.id"
              class="message-row"
              :class="{ 'is-system': message.type === 'system', 'is-mine': message.isSelf }"
            >
              <span v-if="message.type === 'system'" class="system-line">{{ message.content }}</span>

              <template v-else>
                <span v-if="!message.isSelf" class="bubble-avatar">{{ initialOf(message.senderName) }}</span>
                <div class="bubble-column">
                  <div class="bubble-meta">
                    <span v-if="!message.isSelf" class="bubble-sender">{{ message.senderName }}</span>
                    <span class="bubble-time">{{ message.time }}</span>
                    <span v-if="message.isSelf" class="bubble-sender">我</span>
                  </div>
                  <div class="bubble">{{ message.content }}</div>
                </div>
                <span v-if="message.isSelf" class="bubble-avatar mine">我</span>
              </template>
            </div>
          </div>

          <!-- 输入区 -->
          <footer class="composer">
            <div class="composer-field">
              <el-input
                v-model="messageInput"
                type="textarea"
                :autosize="{ minRows: 1, maxRows: 4 }"
                :placeholder="isConnected ? '输入消息，Enter 发送 / Shift+Enter 换行' : '连接后可发送消息'"
                :disabled="!isConnected"
                resize="none"
                @keydown.enter.exact.prevent="sendMessage"
              />
              <button
                type="button"
                class="send-btn"
                :disabled="!isConnected || !messageInput.trim()"
                aria-label="发送"
                @click="sendMessage"
              >
                <el-icon><Promotion /></el-icon>
              </button>
            </div>
            <p class="composer-tip">
              <template v-if="isConnected">按 Enter 发送，Shift + Enter 换行</template>
              <template v-else>
                {{ connectionStatusText }}，
                <button type="button" class="tip-link" @click="connect">重新连接</button>
              </template>
            </p>
          </footer>
        </div>

        <!-- 在线成员 -->
        <aside class="online-panel">
          <div class="panel-head">
            <h2 class="panel-title">在线成员 · {{ onlineCount }}</h2>
            <div class="panel-actions">
              <button
                type="button"
                class="panel-btn"
                title="清空消息"
                :disabled="messages.length === 0"
                @click="clearMessages"
              >
                <el-icon><Delete /></el-icon>
              </button>
              <button
                type="button"
                class="panel-btn"
                title="断开连接"
                :disabled="!isConnected"
                @click="closeConnection"
              >
                <el-icon><SwitchButton /></el-icon>
              </button>
            </div>
          </div>

          <div v-if="onlineUsers.length" class="online-list">
            <div
              v-for="user in onlineUsers"
              :key="user.id"
              class="user-item"
              :class="{ 'is-self': user.id === currentUserId }"
            >
              <span class="user-avatar">{{ user.id === currentUserId ? '我' : initialOf(user.name) }}</span>
              <div class="user-meta">
                <p class="user-name">{{ user.name }}</p>
                <p class="user-state">在线</p>
              </div>
              <span class="presence"></span>
            </div>
          </div>
          <p v-else class="online-empty muted">还没有人在聊天室</p>

          <div class="panel-note">
            <div class="note-card">
              <h3>聊天室公告</h3>
              <p>请文明交流，禁止发布违规内容。技术讨论欢迎随时发起。</p>
            </div>
          </div>
        </aside>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { ChatLineSquare, Delete, Promotion, SwitchButton } from '@element-plus/icons-vue'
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
.chatroom-page {
  padding: 24px;
}

/* 实底卡片：与文章列表/创作中心同一套配方（不用玻璃层） */
.chatroom {
  max-width: 1152px;
  min-height: 560px;
  height: calc(100vh - var(--header-offset) - 124px);
  margin: 0 auto;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  box-shadow: var(--shadow-static);
}

.chatroom-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 240px;
  height: 100%;
}
.room-column {
  display: flex;
  flex-direction: column;
  min-width: 0;
  border-right: 1px solid var(--line);
}

/* ---------- 消息流 ---------- */
.message-list {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  gap: 20px;
  padding: 20px;
  overflow-y: auto;
  overscroll-behavior: contain;
  background: var(--soft);
}
.room-empty {
  margin: auto;
  text-align: center;
  color: var(--muted);
}
.room-empty__icon {
  font-size: 46px;
  color: var(--brand-pale);
}
.room-empty h2 {
  margin: 12px 0 4px;
  font: 600 18px var(--font-display);
  color: var(--ink);
}
.room-empty p {
  margin: 0;
  font-size: 13px;
}

.message-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  animation: message-in 0.22s ease;
}
@keyframes message-in {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
}
.message-row.is-system {
  justify-content: center;
}
.system-line {
  padding: 4px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--muted);
  background: var(--surface);
  font-size: 12px;
}
.message-row.is-mine {
  flex-direction: row-reverse;
}

.bubble-avatar {
  display: grid;
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  place-items: center;
  border-radius: 999px;
  color: var(--ink);
  background: var(--warm-200);
  font-size: 12px;
  font-weight: 500;
}
.bubble-avatar.mine {
  color: var(--surface);
  background: var(--brand);
}

.bubble-column {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
  max-width: min(85%, 560px);
}
.message-row.is-mine .bubble-column {
  align-items: flex-end;
}

.bubble-meta {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 0 4px;
}
.bubble-sender {
  color: var(--ink);
  font-size: 13px;
  font-weight: 500;
}
.bubble-time {
  color: var(--muted);
  font-size: 12px;
}

.bubble {
  padding: 10px 16px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  border-top-left-radius: 6px;
  color: var(--ink);
  background: var(--surface);
  font-size: 14px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}
.message-row.is-mine .bubble {
  border-color: var(--brand);
  border-top-left-radius: var(--radius-lg);
  border-top-right-radius: 6px;
  color: var(--surface);
  background: var(--brand);
}

/* ---------- 在线成员 ---------- */
.online-panel {
  display: flex;
  min-height: 0;
  flex-direction: column;
  background: var(--surface);
}
.panel-head {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--line);
}
.panel-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}
.panel-actions {
  display: flex;
  gap: 4px;
}
.panel-btn {
  display: inline-grid;
  width: 30px;
  height: 30px;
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
.panel-btn:hover:not(:disabled) {
  color: var(--ink);
  background: var(--soft);
}
.panel-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.online-list {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  overflow-y: auto;
  overscroll-behavior: contain;
}
.user-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: var(--radius-md);
}
.user-item:not(.is-self):hover {
  background: var(--soft);
}
.user-item.is-self {
  background: var(--brand-soft);
}
.user-avatar {
  display: grid;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 999px;
  color: var(--ink);
  background: var(--warm-200);
  font-size: 12px;
  font-weight: 500;
}
.user-item.is-self .user-avatar {
  color: var(--surface);
  background: var(--brand);
}
.user-meta {
  min-width: 0;
  flex: 1;
}
.user-name {
  margin: 0;
  overflow: hidden;
  color: var(--ink);
  font-size: 13px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.user-state {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
}
.presence {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: var(--brand-400);
}
.online-empty {
  margin: 0;
  padding: 16px 20px;
  font-size: 13px;
}

.panel-note {
  flex-shrink: 0;
  padding: 16px;
  border-top: 1px solid var(--line);
}
.note-card {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--brand-soft);
}
.note-card h3 {
  margin: 0 0 4px;
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 600;
}
.note-card p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
}

/* ---------- 输入区 ---------- */
.composer {
  flex-shrink: 0;
  padding: 16px;
  border-top: 1px solid var(--line);
  background: var(--surface);
}
.composer-field {
  display: flex;
  align-items: flex-end;
  gap: 12px;
  padding: 8px 8px 8px 16px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--soft);
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.composer-field:focus-within {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}
.composer-field :deep(.el-textarea__inner) {
  padding: 6px 0;
  background: transparent;
  box-shadow: none;
  color: var(--ink);
  font-size: 14px;
  line-height: 1.6;
}
.composer-field :deep(.el-textarea__inner::placeholder) {
  color: var(--muted);
}
.send-btn {
  display: inline-grid;
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  place-items: center;
  border: 0;
  border-radius: 12px;
  color: var(--surface);
  background: var(--brand);
  font-size: 18px;
  cursor: pointer;
  transition: background 0.2s;
}
.send-btn:hover:not(:disabled) {
  background: var(--brand-dark);
}
.send-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
.composer-tip {
  margin: 8px 0 0;
  color: var(--muted);
  font-size: 12px;
  text-align: center;
}
.tip-link {
  padding: 0;
  border: 0;
  color: var(--brand);
  background: transparent;
  font: inherit;
  cursor: pointer;
}
.tip-link:hover {
  text-decoration: underline;
}

/* ---------- 响应式 ---------- */
@media (max-width: 768px) {
  .chatroom-page {
    padding: 16px;
  }
  .chatroom {
    height: calc(100vh - var(--header-offset) - 32px);
    border-radius: var(--radius-md);
  }
  .chatroom-body {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: minmax(0, 1fr) auto;
  }
  .room-column {
    border-right: 0;
  }
  .message-list {
    padding: 16px;
    gap: 14px;
  }
  .online-panel {
    border-top: 1px solid var(--line);
  }
  .online-list {
    max-height: 132px;
  }
  .panel-note {
    display: none;
  }
  .bubble-column {
    max-width: 82%;
  }
  .composer {
    padding: 12px 16px 14px;
  }
}

.message-list::-webkit-scrollbar,
.online-list::-webkit-scrollbar {
  width: 6px;
}
.message-list::-webkit-scrollbar-track,
.online-list::-webkit-scrollbar-track {
  background: transparent;
}
.message-list::-webkit-scrollbar-thumb,
.online-list::-webkit-scrollbar-thumb {
  background: var(--warm-300);
  border-radius: 999px;
}
.message-list::-webkit-scrollbar-thumb:hover,
.online-list::-webkit-scrollbar-thumb:hover {
  background: var(--warm-500);
}

@media (prefers-reduced-motion: reduce) {
  .message-row {
    animation: none;
  }
}
</style>
