<template>
  <div class="comment-section">
    <h2>评论 · {{ data.length }}</h2>

    <div v-if="loading" class="comment-loading">
      <el-skeleton :rows="3" animated />
    </div>

    <div v-else-if="loadError" class="comment-error">
      <span>{{ loadError }}</span>
      <el-button link type="primary" @click="getCommentData">重新加载</el-button>
    </div>

    <template v-else-if="data.length > 0">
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
        {{ isExpanded ? '收起评论' : '展开全部回复' }}
      </div>
    </template>

    <div v-else class="no-comments">暂无评论，快来抢沙发吧！</div>

    <div class="comment-form-row">
      <CommentForm :article-id="String(route.params.articleId)" :parent-id="null" />
    </div>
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
/* ---------- 评论区（原型 .comment-section） ---------- */
.comment-section {
  margin-top: 34px;
}

.comment-section h2 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 22px;
  color: var(--ink);
}

.comment-loading {
  padding: 8px 0;
}

.comment-error {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0 20px;
  color: var(--danger);
  font-size: 13.5px;
}

.no-comments {
  text-align: center;
  color: var(--ink-faint);
  padding: 36px 0 8px;
  font-size: 13.5px;
}

.toggle-comments {
  align-self: center;
  display: inline-block;
  margin: 4px 0 6px;
  padding: 8px 20px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--glass-border);
  color: var(--ink-dim);
  cursor: pointer;
  font-size: 13px;
  transition: all 0.3s ease;
}

.toggle-comments:hover {
  color: var(--cyan);
  border-color: rgba(89, 227, 255, 0.4);
}

.comment-form-row {
  margin-top: 22px;
}

@media (max-width: 768px) {
  .comment-section h2 {
    font-size: 19px;
  }
}
</style>
