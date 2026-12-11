<template>
  <div class="comment-item">
    <span class="mini-avatar">{{ comment.authorName?.charAt(0) || '码' }}</span>
    <div class="item-main">
      <div class="c-head">
        <b>{{ comment.authorName }}</b>
        <time>{{ formatTime(comment.createdAt) }}</time>
      </div>
      <p class="comment-content">{{ comment.content }}</p>
      <div class="c-actions">
        <span @click="emit('reply', comment.id, index)">回复</span>
        <span @click="emit('delete', comment.id)">删除</span>
      </div>

      <div v-if="activeIndex === comment.id" class="reply-form-wrapper">
        <CommentForm
          :key="comment.id"
          :article-id="articleId"
          :parent-id="comment.id"
          placeholder="写下你的回复..."
          @submit-success="emit('submit-success')"
        />
      </div>

      <div v-show="expanded" class="children-comments">
        <CommentNode
          v-for="child in comment.children"
          :key="child.id"
          :comment="child"
          :active-index="activeIndex"
          @update:active-index="(val) => emit('update:activeIndex', val)"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import dayjs from 'dayjs'
import type { PropType } from 'vue'
import CommentForm from '@/components/comment/CommentForm.vue'
import CommentNode from '@/components/comment/CommentNode.vue'
import type { Comment } from '@/components/comment/types'

defineProps({
  comment: {
    type: Object as PropType<Comment>,
    required: true,
  },
  articleId: {
    type: String,
    default: '',
  },
  index: {
    type: Number,
    default: 0,
  },
  activeIndex: {
    type: Number,
    default: -1,
  },
  expanded: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits<{
  reply: [commentId: number, index: number]
  delete: [commentId: number]
  'submit-success': []
  'update:activeIndex': [value: number]
}>()

/** 时间统一为「YYYY-MM-DD HH:mm」（原型 c-head time 格式） */
const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '')
</script>

<style scoped>
/* ---------- 评论条目（原型 .comment-item / .c-head / .c-actions） ---------- */
.comment-item {
  display: flex;
  gap: 14px;
  padding: 20px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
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

.item-main {
  flex: 1;
  min-width: 0;
}

.c-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 6px;
}

.c-head b {
  font-size: 14px;
  color: var(--ink);
}

.c-head time {
  font-size: 11.5px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
}

.comment-content {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--ink-dim);
  word-break: break-word;
}

.c-actions {
  display: flex;
  gap: 16px;
  margin-top: 8px;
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
  margin-top: 14px;
}

.children-comments {
  margin-top: 6px;
  padding-left: 24px;
  border-left: 2px solid rgba(255, 255, 255, 0.08);
}

@media (max-width: 768px) {
  .children-comments {
    padding-left: 14px;
  }
}
</style>
