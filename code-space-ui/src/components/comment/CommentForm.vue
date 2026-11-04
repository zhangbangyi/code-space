<template>
  <!-- 判断登录后在显示评论表单 -->
  <div class="comment-form-container">
    <div v-if="isLogin" class="login-prompt">
      <div class="login-text">
        请登录后再进行评论
        <span class="login-link" @click="login">登录</span>
      </div>
    </div>
    <div v-else>
      <div v-if="parentId" class="reply-to">回复 @{{ getCurrentParentAuthor() }}</div>
      <a-comment class="comment-editor">
        <template #avatar>
          <a-avatar
            class="user-avatar"
            src="https://p26-passport.byteacctimg.com/img/user-avatar/349270a573badebe73096ca0c5d88661~150x150.awebp"
            alt="默认头像"
          />
        </template>
        <template #content>
          <a-form-item>
            <a-textarea
              v-model:value="value"
              :rows="4"
              :placeholder="parentId ? '写下你的回复...' : '写下你的评论...'"
              style="border-radius: 6px"
            />
          </a-form-item>
          <div class="form-footer">
            <a-button
              class="submit-button"
              html-type="submit"
              :loading="submitting"
              type="primary"
              @click="handleSubmit"
            >
              {{ parentId ? '回复' : '评论' }}
            </a-button>
          </div>
        </template>
      </a-comment>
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

.login-prompt {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100px;
  background-color: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e9ecef;
}

.login-text {
  text-align: center;
  color: #495057;
}

.login-link {
  color: #1890ff;
  cursor: pointer;
  font-weight: 500;
  margin-left: 5px;
  transition: color 0.3s;
}

.login-link:hover {
  color: #40a9ff;
}

.comment-editor {
  background-color: #fff;
  border: 1px solid #e9ecef;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.05);
  transition: box-shadow 0.3s ease;
}

.comment-editor:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.user-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  margin-right: 12px;
  object-fit: cover;
}

.submit-button {
  background-color: #1890ff;
  border-color: #1890ff;
  transition: all 0.3s;
}

.submit-button:hover {
  background-color: #40a9ff;
  border-color: #40a9ff;
}

.reply-to {
  background-color: #e6f7ff;
  border: 1px solid #91d5ff;
  border-radius: 4px;
  padding: 8px 12px;
  margin-bottom: 15px;
  font-size: 14px;
  color: #1890ff;
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 15px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .comment-editor {
    padding: 15px;
  }

  .user-avatar {
    width: 32px;
    height: 32px;
  }
}
</style>
