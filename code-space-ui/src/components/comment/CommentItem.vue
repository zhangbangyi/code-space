<template>
  <div class="comment-item">
    <a-comment>
      <template #author>
        <span class="comment-author">{{ comment.authorName }}</span>
      </template>
      <template #avatar>
        <a-avatar
          class="avatar"
          :src="comment.avatar || 'https://joeschmoe.io/api/v1/random'"
          :alt="comment.authorName"
        />
      </template>
      <template #content>
        <p class="comment-content">{{ comment.content }}</p>
        <div class="comment-meta">
          <!-- 这里可以添加时间显示 -->
        </div>
      </template>
      <template #actions>
        <span class="action-button" @click="emit('reply', comment.id, index)">回复</span>
        <span class="action-button" @click="emit('delete', comment.id)">删除</span>
      </template>
    </a-comment>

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
</template>

<script setup lang="ts">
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
</script>

<style scoped>
.comment-item {
  padding: 16px;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  transition: box-shadow 0.3s ease;
  background-color: #fafafa;
}

.comment-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  border-color: #e8e8e8;
}

.action-button {
  font-size: 13px;
  color: #666;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.action-button:hover {
  background-color: #f0f0f0;
  color: #333;
}

.comment-author {
  font-weight: 600;
  color: #1890ff;
}

.comment-content {
  margin: 10px 0;
  line-height: 1.6;
  color: #333;
}

.comment-meta {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}

.avatar {
  margin-right: 12px;
}

.reply-form-wrapper {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.children-comments {
  margin-top: 16px;
  padding-left: 30px;
  border-left: 2px dashed #e8e8e8;
}

@media (max-width: 768px) {
  .children-comments {
    padding-left: 15px;
  }
}
</style>
