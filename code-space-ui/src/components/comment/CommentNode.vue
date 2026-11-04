<template v-if="comment.children && comment.children.length">
  <div class="comment-node">
    <div class="comment-item">
      <a-comment>
        <template #author>
          <span class="comment-author">{{ props.comment.authorName }}</span>
        </template>
        <template #avatar>
          <a-avatar
            class="avatar"
            :src="props.comment.avatar || 'https://joeschmoe.io/api/v1/random'"
            :alt="props.comment.authorName"
          />
        </template>
        <template #content>
          <p class="comment-content">{{ props.comment.content }}</p>
        </template>
        <template #actions>
          <span class="action-button" @click="replyToChild(props.comment.id)">回复</span>
          <span class="action-button" @click="deleteComment(props.comment.id)">删除</span>
        </template>
      </a-comment>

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
</template>
<script setup lang="ts">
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
</script>
<style scoped>
.comment-node {
  margin-top: 16px;
}

.comment-item {
  padding: 16px;
  border: 1px solid #f0f0f0;
  border-radius: 6px;
  background-color: #fff;
  transition: box-shadow 0.3s ease;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.comment-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  border-color: #e8e8e8;
}

.header {
  cursor: pointer;
}

.comment-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.action-button {
  font-size: 12px;
  color: #666;
  cursor: pointer;
  padding: 3px 6px;
  border-radius: 3px;
  transition: all 0.3s ease;
}

.action-button:hover {
  background-color: #f0f0f0;
  color: #333;
}

.comment-author {
  font-weight: 600;
  color: #1890ff;
  font-size: 14px;
}

.comment-content {
  margin: 8px 0;
  line-height: 1.5;
  color: #333;
  font-size: 14px;
}

.avatar {
  margin-right: 10px;
}

.reply-form-wrapper {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.expand-icon {
  display: inline-block;
  margin-top: 12px;
  padding: 4px 8px;
  background-color: #f0f2f5;
  color: #666;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.3s ease;
}

.expand-icon:hover {
  background-color: #e1e5eb;
  color: #333;
}

.children {
  margin-top: 16px;
  padding-left: 20px;
  border-left: 1px dashed #e8e8e8;
}

/* 确保子评论的层级结构清晰 */
.children .comment-node {
  margin-top: 12px;
}

.children .children {
  margin-top: 12px;
  padding-left: 15px;
}
</style>
