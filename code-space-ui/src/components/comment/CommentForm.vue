<template>
  <!-- 判断登录后在显示评论表单 -->
  <div class="comment-form-container">
    <div v-if="isLogin" class="login-prompt">
      <div class="login-text">
        请登录后再进行评论
        <span class="login-link" @click="login">登录</span>
      </div>
    </div>
    <div v-else class="comment-form">
      <span class="mini-avatar">我</span>
      <div class="form-main">
        <div v-if="parentId" class="reply-to">回复 @{{ getCurrentParentAuthor() }}</div>
        <textarea
          v-model="value"
          class="g-input comment-input"
          :rows="parentId ? 3 : 4"
          :placeholder="parentId ? '写下你的回复…' : '写下你的评论…'"
        ></textarea>
        <div class="form-footer">
          <button
            type="button"
            class="btn-primary submit-button"
            :disabled="submitting"
            @click="handleSubmit"
          >
            {{ parentId ? '回复' : '评论' }}
          </button>
        </div>
      </div>
    </div>
  </div>
  <LoginDialog v-model:dialog-visible="dialogFormVisible" />
</template>
<script lang="ts" setup>
import { ref, computed } from 'vue'
import LoginDialog from '@/components/login/LoginDialog.vue'
import { useAuthStore } from '@/stores/authStore'
import useUserIdStore from '@/stores/useUserId.js'
import { addComment } from '@/api/comment'
import { ElMessage } from 'element-plus'
const authStore = useAuthStore()
const userIdStore = useUserIdStore()
const dialogFormVisible = ref<boolean>(false)
const submitting = ref<boolean>(false)
const value = ref<string>('')
// const getCommentData = inject<()=>void>("getCommentData");
const emit = defineEmits(['submit-success'])

const isLogin = computed(() => {
  return !authStore.token
})
const props = defineProps<{
  articleId?: string
  parentId?: number // 接收父组件传递的 parentId
}>()

// 获取父评论作者名称的方法
const getCurrentParentAuthor = () => {
  // 这里需要从父组件传递父评论信息或者通过其他方式获取
  // 临时返回一个默认值
  return '用户'
}

const handleSubmit = async () => {
  submitting.value = true
  if (!value.value) {
    ElMessage({
      message: '评论内容不能为空',
      type: 'warning',
    })
    submitting.value = false
    return
  }

  const insertData = await addComment({
    content: value.value,
    userId: userIdStore.userId,
    articleId: props.articleId,
    parentId: props.parentId || null, // 使用父组件传递的 parentId
  })
  if (insertData.data.code === 200) {
    // 提交成功，清空输入框
    value.value = ''
    submitting.value = false
    // 重新获取评论列表
    ElMessage({
      message: '评论成功',
      type: 'success',
    })
    emit('submit-success')
    // 无感刷评论
    // getCommentData();
  } else {
    ElMessage({
      message: '评论失败',
      type: 'error',
    })
    submitting.value = false
    console.error('评论失败:', insertData.data)
  }
}
const login = async () => {
  // 登录逻辑
  dialogFormVisible.value = true
}
</script>

<style scoped>
.comment-form-container {
  margin: 0;
  width: 100%;
}

/* ---------- 登录引导 ---------- */
.login-prompt {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 26px 16px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px dashed var(--glass-border);
  border-radius: var(--radius-sm);
}

.login-text {
  text-align: center;
  color: var(--ink-dim);
  font-size: 13.5px;
}

.login-link {
  color: var(--cyan);
  cursor: pointer;
  font-weight: 600;
  margin-left: 6px;
  transition: color 0.3s;
}

.login-link:hover {
  color: var(--brand-dark);
}

/* ---------- 评论表单（原型 .comment-form：mini-avatar + 输入区 + 提交按钮） ---------- */
.comment-form {
  margin-top: 0;
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.mini-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  flex: none;
  display: grid;
  place-items: center;
  font-size: 14px;
  font-weight: 700;
  color: #0b0d1c;
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  user-select: none;
}

.form-main {
  flex: 1;
  min-width: 0;
}

/* 玻璃输入框（原型 .g-input） */
.g-input {
  width: 100%;
  padding: 12px 16px;
  border-radius: var(--radius-sm);
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(255, 255, 255, 0.13);
  color: var(--ink);
  font-family: var(--font-body);
  font-size: 14px;
  line-height: 1.8;
  outline: none;
  resize: vertical;
  min-height: 72px;
  transition:
    border-color 0.3s,
    box-shadow 0.3s,
    background 0.3s;
}

.g-input::placeholder {
  color: var(--ink-faint);
}

.g-input:focus {
  border-color: rgba(89, 227, 255, 0.5);
  box-shadow:
    0 0 0 3px rgba(89, 227, 255, 0.12),
    0 0 0 1px rgba(89, 227, 255, 0.5) inset;
  background: rgba(255, 255, 255, 0.08);
}

.reply-to {
  display: inline-flex;
  margin-bottom: 10px;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(89, 227, 255, 0.1);
  border: 1px solid rgba(89, 227, 255, 0.3);
  font-size: 12.5px;
  color: var(--cyan);
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* 主按钮：原型渐变胶囊 */
.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 26px;
  border-radius: 999px;
  border: none;
  cursor: pointer;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet) 70%, var(--magenta));
  background-size: 160% 100%;
  box-shadow: 0 6px 24px rgba(120, 160, 255, 0.4);
  transition: all 0.35s;
}

.btn-primary:hover:not(:disabled) {
  background-position: 90% 0;
  transform: translateY(-2px);
  box-shadow: 0 10px 32px rgba(150, 130, 255, 0.55);
}

.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .mini-avatar {
    width: 32px;
    height: 32px;
    font-size: 12px;
  }
}
</style>
