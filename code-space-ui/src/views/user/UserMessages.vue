<template>
  <div class="user-messages">
    <div class="messages-header">
      <h3>我的消息</h3>
      <div class="messages-tools">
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
        <el-card
          v-for="message in messages"
          :key="message.id"
          class="message-card"
          :class="{ unread: !message.isRead }"
        >
          <div class="message-content">
            <div class="message-header">
              <div class="message-title">
                <el-badge is-dot :hidden="message.isRead" class="message-badge">
                  <h4>{{ message.title }}</h4>
                </el-badge>
                <el-tag size="small" :type="message.type === '系统' ? 'info' : 'primary'">{{ message.type }}</el-tag>
              </div>
              <div class="message-actions">
                <span class="message-time">{{ formatTime(message.createdAt) }}</span>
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
              </div>
            </div>
            <p class="message-text">{{ message.content }}</p>
            <div v-if="message.articleId" class="message-footer">
              <el-button link type="primary" @click="viewArticle(message)"> 查看相关文章 </el-button>
            </div>
          </div>
        </el-card>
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

.messages-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.messages-header h3 {
  margin: 0;
  font-size: 20px;
  color: #333;
  font-weight: 600;
}

.messages-tools {
  display: flex;
  align-items: center;
  gap: 12px;
}

.messages-count {
  font-size: 12px;
  color: #999;
}

.loading-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.state-card {
  padding: 32px 20px;
  text-align: center;
  color: #909399;
}

.state-card .el-icon {
  font-size: 28px;
  color: #e6a23c;
}

.state-card h4 {
  margin: 10px 0 6px;
  font-size: 16px;
  color: #606266;
}

.state-card p {
  margin: 0 0 16px;
  font-size: 13px;
}

/*
 * 列表自身滚动（配合 UserCenter 锁定的内容区高度），
 * 让"我的消息"标题与"清空所有"按钮始终固定在卡片顶部。
 */
.messages-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
}

.message-card {
  margin-bottom: 16px;
  transition: all 0.3s ease;
}

.message-card:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.message-card.unread {
  border-left: 4px solid #1890ff;
}

.message-content {
  padding: 16px;
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.message-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.message-title h4 {
  margin: 0;
  font-size: 16px;
  color: #333;
  font-weight: 500;
}

.message-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.message-time {
  font-size: 12px;
  color: #999;
}

.message-text {
  margin: 0 0 16px 0;
  color: #666;
  line-height: 1.6;
  font-size: 14px;
}

.message-footer {
  text-align: right;
}

.message-badge :deep(.el-badge__content) {
  top: 5px;
}

:deep(.el-empty) {
  padding: 40px 0;
}

:deep(.el-dropdown) {
  outline: none;
}
</style>
