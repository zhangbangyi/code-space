<template v-if="comment.children && comment.children.length">
  <div class="comment-node">
    <div class="comment-item">
      <span class="mini-avatar">{{ props.comment.authorName?.charAt(0) || '码' }}</span>
      <div class="item-main">
        <div class="c-head">
          <b>{{ props.comment.authorName }}</b>
          <time>{{ formatTime(props.comment.createdAt) }}</time>
        </div>
        <p class="comment-content">{{ props.comment.content }}</p>
        <div class="c-actions">
          <span @click="replyToChild(props.comment.id)">回复</span>
          <span @click="deleteComment(props.comment.id)">删除</span>
        </div>

        <div v-if="props.activeIndex === props.comment.id" class="reply-form-wrapper">
          <CommentForm
            :key="props.comment.id"
            :article-id="String(route.params.articleId)"
            :parent-id="props.comment.id"
            placeholder="写下你的回复..."
            @submit-success="handleChildSubmit"
          />
        </div>

        <div v-if="hasChildren" class="expand-icon" @click.stop="toggleExpand">
          {{ isExpanded ? '收起回复' : '查看回复(' + props.comment.children.length + ')' }}
        </div>

        <div v-show="isExpanded" class="children">
          <CommentNode
            v-for="child in props.comment.children"
            :key="child.id"
            :comment="child"
            :active-index="props.activeIndex"
            @update:active-index="replyToChild"
          />
        </div>
      </div>
    </div>
  </div>
</template>
<script setup lang="ts">
import dayjs from 'dayjs'
import { ref, computed, inject, type PropType } from 'vue'

import { useRoute } from 'vue-router'
import CommentForm from '@/components/comment/CommentForm.vue'
import { Comment } from '@/components/comment/types'
const route = useRoute()

// 在组件顶部注入方法
const getCommentData = inject<() => Promise<void>>('getCommentData', () => Promise.resolve())

// 计算属性
const props = defineProps({
  comment: {
    type: Object as PropType<Comment>,
    required: true,
  },
  activeIndex: {
    type: Number,
    default: -1,
  },
})

// 修改后代码（主要改动部分）
const emit = defineEmits(['update:activeIndex'])

const replyToChild = (commentId: number) => {
  const newValue = props.activeIndex === commentId ? -1 : commentId
  emit('update:activeIndex', newValue)
}
const deleteComment = (_commentId: number) => {
  // 这里可以添加逻辑来处理删除评论的操作
}
const handleChildSubmit = async () => {
  emit('update:activeIndex', -1) // 通过 emit 修改 activeIndex
  // 调用注入的方法来刷新评论数据
  try {
    await getCommentData() // 调用注入的方法
  } catch (error) {
    console.error('刷新数据失败:', error)
  }
}

// 新增展开状态
const isExpanded = ref(false)
const hasChildren = computed(() => props.comment.children?.length > 0)

const toggleExpand = () => {
  if (hasChildren.value) {
    isExpanded.value = !isExpanded.value
  }
}

/** 时间统一为「YYYY-MM-DD HH:mm」（原型 c-head time 格式） */
const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '')
</script>
<style scoped>
/* ---------- 楼中楼回复（原型 .comment-item 缩进层级版） ---------- */
.comment-node {
  margin-top: 2px;
}

.comment-item {
  display: flex;
  gap: 12px;
  padding: 12px 0 4px;
}

.mini-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  flex: none;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 700;
  color: #0b0d1c;
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  user-select: none;
}

.item-main {
  flex: 1;
  min-width: 0;
}

.c-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 4px;
}

.c-head b {
  font-size: 13.5px;
  color: var(--ink);
}

.c-head time {
  font-size: 11px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
}

.comment-content {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink-dim);
  word-break: break-word;
}

.c-actions {
  display: flex;
  gap: 16px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--ink-faint);
}

.c-actions span {
  cursor: pointer;
  transition: color 0.3s;
}

.c-actions span:hover {
  color: var(--cyan);
}

.reply-form-wrapper {
  margin-top: 12px;
}

.expand-icon {
  display: inline-flex;
  margin-top: 6px;
  padding: 0;
  background: none;
  border: none;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-faint);
  cursor: pointer;
  transition: color 0.3s ease;
}

.expand-icon:hover {
  color: var(--cyan);
}

.children {
  margin-top: 8px;
  padding-left: 20px;
  border-left: 1px dashed rgba(255, 255, 255, 0.14);
}

/* 确保子评论的层级结构清晰 */
.children .comment-node {
  margin-top: 0;
}

.children .children {
  margin-top: 8px;
  padding-left: 15px;
}

@media (max-width: 768px) {
  .children {
    padding-left: 12px;
  }
}
</style>
