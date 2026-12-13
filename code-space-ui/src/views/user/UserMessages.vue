<template>
  <div class="user-messages">
    <div class="panel-head">
      <h2>我的消息</h2>
      <div class="panel-toolbar">
        <span v-if="!loading && !errorMessage" class="messages-count">
          共 {{ messages.length }} 条<template v-if="unreadCount">，{{ unreadCount }} 条未读</template>
        </span>
        <el-button link type="primary" :disabled="unreadCount === 0" @click="readAll"> 全部已读 </el-button>
        <el-button link type="primary" :disabled="messages.length === 0" @click="clearAll"> 清空所有 </el-button>
      </div>
    </div>

    <div class="messages-list">
      <div v-if="loading" class="loading-list">
        <el-skeleton v-for="item in 3" :key="item" :rows="3" animated />
      </div>

      <div v-else-if="errorMessage" class="state-card">
        <el-icon><WarningFilled /></el-icon>
        <h4>消息加载失败</h4>
        <p>{{ errorMessage }}</p>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>

      <template v-else-if="messages.length > 0">
        <div
          v-for="message in messages"
          :key="message.id"
          class="tl-card message-card"
          :class="{ unread: !message.isRead }"
        >
          <div class="tl-head">
            <span class="badge" :class="message.type === '系统' ? 'sys' : 'new'">{{ message.type }}</span>
            <b class="row-title">
              {{ message.title }}
              <i v-if="!message.isRead" class="unread-dot" title="未读"></i>
            </b>
            <time>{{ formatTime(message.createdAt) }}</time>
          </div>
          <p class="row-summary">{{ message.content }}</p>
          <div class="tl-metrics">
            <span v-if="message.articleId" class="tl-link" @click="viewArticle(message)">查看相关文章 →</span>
            <span class="tl-actions">
              <el-dropdown @command="(command) => handleCommand(command, message)">
                <el-button link>
                  <el-icon><More /></el-icon>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item :command="{ action: 'mark' }">
                      {{ message.isRead ? '标记为未读' : '标记为已读' }}
                    </el-dropdown-item>
                    <el-dropdown-item :command="{ action: 'delete' }" divided> 删除 </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </span>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-else description="暂无消息">
        <p>您还没有收到任何消息，有新消息时会显示在这里。</p>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { More, WarningFilled } from '@element-plus/icons-vue'
import { clearMessages, deleteMessage, getMyMessages, markAllMessagesRead, markMessageRead } from '@/api/message'
import { useMessageStore } from '@/stores/messageStore'
import { describeRequestError } from '@/utils/errorMessage'

const router = useRouter()
const messageStore = useMessageStore()
const messages = ref([])
const loading = ref(true)
const errorMessage = ref('')

const unreadCount = computed(() => messages.value.filter((message) => !message.isRead).length)

const formatTime = (value) =>
  value
    ? new Date(value).toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
      })
    : '未知时间'

const load = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const response = await getMyMessages()
    if (response.data.code !== 200) throw new Error(response.data.msg || '接口返回异常')
    messages.value = response.data.data ?? []
    messageStore.set(unreadCount.value)
  } catch (error) {
    errorMessage.value = describeRequestError(error, '消息加载失败')
  } finally {
    loading.value = false
  }
}

/**
 * 只在后端确认后才改本地状态，红点与列表必须说同一件事，
 * 所以失败时不做乐观更新，直接提示用户重试。
 */
const applyRead = async (message, read, { silent = false } = {}) => {
  if (message.isRead === read) {
    return false
  }
  try {
    const response = await markMessageRead(message.id, read)
    if (response.data.code !== 200) throw new Error(response.data.msg || '操作失败')
    message.isRead = read
    if (read) {
      messageStore.decrease()
    } else {
      messageStore.set(messageStore.unread + 1)
    }
    if (!silent) {
      ElMessage.success(read ? '已标记为已读' : '已标记为未读')
    }
    return true
  } catch (error) {
    ElMessage.error(describeRequestError(error, '操作失败'))
    return false
  }
}

const handleCommand = (command, message) => {
  if (command.action === 'mark') {
    applyRead(message, !message.isRead)
    return
  }
  ElMessageBox.confirm('确定要删除这条消息吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  })
    .then(async () => {
      try {
        const response = await deleteMessage(message.id)
        if (response.data.code !== 200) throw new Error(response.data.msg || '删除失败')
        messages.value = messages.value.filter((item) => item.id !== message.id)
        if (!message.isRead) {
          messageStore.decrease()
        }
        ElMessage.success('已删除消息')
      } catch (error) {
        ElMessage.error(describeRequestError(error, '删除失败'))
      }
    })
    .catch(() => {
      /* 用户取消操作 */
    })
}

const readAll = async () => {
  try {
    const response = await markAllMessagesRead()
    if (response.data.code !== 200) throw new Error(response.data.msg || '操作失败')
    messages.value.forEach((message) => {
      message.isRead = true
    })
    messageStore.clear()
    ElMessage.success('已全部标记为已读')
  } catch (error) {
    ElMessage.error(describeRequestError(error, '操作失败'))
  }
}

const clearAll = () => {
  ElMessageBox.confirm('确定要清空所有消息吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  })
    .then(async () => {
      try {
        const response = await clearMessages()
        if (response.data.code !== 200) throw new Error(response.data.msg || '清空失败')
        messages.value = []
        messageStore.clear()
        ElMessage.success('已清空所有消息')
      } catch (error) {
        ElMessage.error(describeRequestError(error, '清空失败'))
      }
    })
    .catch(() => {
      /* 用户取消操作 */
    })
}

// 查看相关文章：顺手把这条消息标成已读，跳过去看完回来不该还是未读
const viewArticle = async (message) => {
  await applyRead(message, true, { silent: true })
  router.push(`/article/${message.articleId}`)
}

onMounted(load)
</script>

<style scoped>
.user-messages {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.panel-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.panel-head h2 {
  margin: 0 0 6px;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 900;
}
.panel-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 22px;
}
.messages-count {
  font-size: 12px;
  color: var(--ink-faint);
}

.badge {
  font-size: 11px;
  padding: 4px 11px;
  border-radius: 999px;
  font-weight: 600;
  flex: none;
}
.badge.new {
  background: rgba(125, 255, 196, 0.14);
  color: var(--mint);
  border: 1px solid rgba(125, 255, 196, 0.3);
}
.badge.sys {
  background: rgba(255, 255, 255, 0.08);
  color: var(--ink-dim);
  border: 1px solid var(--glass-border);
}

.loading-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.state-card {
  display: grid;
  gap: 10px;
  justify-items: center;
  padding: 40px 24px;
  border: 1px dashed rgba(255, 138, 138, 0.35);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.04);
  text-align: center;
}

.state-card .el-icon {
  font-size: 28px;
  color: var(--amber);
}

.state-card h4 {
  margin: 0;
  font-size: 16px;
  color: var(--ink);
}

.state-card p {
  margin: 0;
  font-size: 13px;
  color: var(--ink-faint);
}

/*
 * 列表自身滚动（配合 panel-card 锁定的内容区高度），
 * 让"我的消息"标题与"清空所有"按钮始终固定在卡片顶部。
 */
.messages-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-bottom: 4px;
}

.messages-list > * {
  flex-shrink: 0;
}

/* ---------- 玻璃行卡（拷自原型 .tl-card） ---------- */
.tl-card {
  padding: 20px 22px;
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.11);
  transition: all 0.3s;
}
.tl-card:hover {
  transform: translateX(4px);
  border-color: rgba(255, 255, 255, 0.22);
}
.tl-card.unread {
  background: rgba(89, 227, 255, 0.06);
  border-color: rgba(89, 227, 255, 0.32);
}
.tl-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}
.tl-head b {
  font-family: var(--font-display);
  font-size: 15.5px;
}
.tl-head time {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
}
.row-title {
  overflow-wrap: anywhere;
}
.unread-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--cyan);
  box-shadow: 0 0 8px rgba(89, 227, 255, 0.8);
  vertical-align: 2px;
}
.row-summary {
  font-size: 13px;
  color: var(--ink-dim);
  margin: 0 0 10px;
  line-height: 1.7;
}
.tl-metrics {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-faint);
}
.tl-link {
  color: var(--cyan);
  cursor: pointer;
}
.tl-link:hover {
  color: var(--ink);
}
.tl-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
}

:deep(.el-empty) {
  padding: 40px 0;
}

:deep(.el-dropdown) {
  outline: none;
}
</style>
