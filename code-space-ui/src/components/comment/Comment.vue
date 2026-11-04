<template>
  <div class="comment-container">
    <div class="comment-header">
      <div class="comment-title">评论</div>
    </div>

    <div class="comment-form-wrapper">
      <CommentForm :article-id="String(route.params.articleId)" :parent-id="null" />
    </div>

    <div v-if="loading" class="comment-loading">
      <el-skeleton :rows="3" animated />
    </div>

    <div v-else-if="loadError" class="comment-error">
      <span>{{ loadError }}</span>
      <el-button link type="primary" @click="getCommentData">重新加载</el-button>
    </div>

    <div v-else-if="data.length > 0" class="comments-list">
      <CommentItem
        v-for="(comment, index) in data"
        :key="comment.id"
        :comment="comment"
        :index="index"
        :article-id="String(route.params.articleId ?? '')"
        :active-index="globalActiveIndex"
        :expanded="isExpanded"
        @reply="replyTo"
        @delete="deleteComment"
        @submit-success="handleSubmitSuccess"
        @update:active-index="(val) => (globalActiveIndex = val)"
      />

      <div class="toggle-comments" @click="toggleExpand">
        {{ isExpanded ? '收起评论' : '查看评论' }}
      </div>
    </div>

    <div v-else class="no-comments">暂无评论，快来抢沙发吧！</div>
  </div>
</template>
<script lang="ts" setup>
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import { getComments } from '@/api/comment'
import { useRoute } from 'vue-router'
import { provide, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { describeRequestError } from '@/utils/errorMessage'
import CommentForm from './CommentForm.vue'
import CommentItem from '@/components/comment/CommentItem.vue'
import type { Comment } from '@/components/comment/types'

dayjs.extend(relativeTime)
const route = useRoute()
const data = reactive<Comment[]>([])
const isExpanded = ref<boolean>(false)
const loading = ref<boolean>(true)
const loadError = ref<string>('')
// 修改响应式状态
const globalActiveIndex = ref<number>(-1) // 用 -1 表示未激活任何评论

const getCommentData = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const articleId = String(route.params.articleId ?? '')
    const response = await getComments(articleId)
    if (response.data.code === 200) {
      // 先清空再写入：这是"刷新"语义，直接 push 会让评论重复叠加
      data.length = 0
      data.push(...(response.data.data ?? []))
    } else {
      loadError.value = response.data.msg || '评论加载失败'
    }
  } catch (error) {
    loadError.value = describeRequestError(error, '评论加载失败')
    ElMessage.error(loadError.value)
  } finally {
    loading.value = false
  }
}

/*
 * 监听路由参数而不是只在 setup 里取一次：
 * 文章详情是同一个路由组件，切换文章或浏览器前进/后退时组件可能被复用，
 * 只在 setup 取数会一直显示上一篇文章的评论。
 */
watch(() => route.params.articleId, getCommentData, { immediate: true })

const getCommentDataRef = ref(getCommentData)
provide('getCommentData', getCommentDataRef.value)
const deleteComment = async (_commentId: number) => {}

const replyTo = (commentId: number, _index: number) => {
  globalActiveIndex.value = globalActiveIndex.value === commentId ? -1 : commentId
  // 这里可以添加逻辑来处理回复操作，比如显示回复表单等
}
// 添加提交成功处理函数
const handleSubmitSuccess = () => {
  globalActiveIndex.value = -1 // 关闭当前激活的评论表单
  getCommentData() // 重新加载评论列表
}
const toggleExpand = () => {
  isExpanded.value = !isExpanded.value
}
</script>
<style scoped>
.comment-container {
  max-width: 1200px;
  margin: 20px auto;
  padding: 20px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 10px;
  border-bottom: 1px solid #f0f0f0;
}

.comment-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.comment-form-wrapper {
  margin-bottom: 20px;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.no-comments {
  text-align: center;
  color: #999;
  padding: 40px 0;
}

.toggle-comments {
  display: inline-block;
  margin: 15px 0;
  padding: 8px 16px;
  background-color: #f0f2f5;
  color: #666;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 14px;
  align-self: center;
}

.toggle-comments:hover {
  background-color: #e1e5eb;
  color: #333;
}

@media (max-width: 768px) {
  .comment-container {
    padding: 15px;
  }
}
</style>
