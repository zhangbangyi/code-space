<template>
  <div class="user-comments">
    <div class="comments-header">
      <h3>我的评论</h3>
    </div>

    <div class="comments-list">
      <el-card v-for="(comment, index) in comments" :key="index" class="comment-card">
        <div class="comment-content">
          <div class="comment-header">
            <span class="comment-article">评论文章：{{ comment.articleTitle }}</span>
            <span class="comment-time">{{ comment.time }}</span>
          </div>
          <p class="comment-text">{{ comment.content }}</p>
          <div class="comment-footer">
            <div class="comment-stats">
              <span class="stat-item">
                <el-icon><ChatLineSquare /></el-icon>
                {{ comment.replyCount }} 回复
              </span>
            </div>
            <el-button link type="danger" @click="deleteComment(index)"> 删除 </el-button>
          </div>
        </div>
      </el-card>

      <!-- 空状态 -->
      <el-empty v-if="comments.length === 0" description="暂无评论">
        <p>您还没有发表任何评论，快来参与讨论吧！</p>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatLineSquare } from '@element-plus/icons-vue'

const comments = ref([
  {
    articleTitle: 'Vue 3 实战教程',
    content: '这篇文章写得真好，学到了很多新知识，感谢分享！',
    time: '2025-05-22 15:30',
    replyCount: 3,
  },
  {
    articleTitle: '前端性能优化技巧',
    content: '实用的优化建议，特别是关于图片懒加载的部分，很有帮助。',
    time: '2025-05-21 10:15',
    replyCount: 1,
  },
  {
    articleTitle: 'Element Plus 使用指南',
    content: '组件库的使用示例很详细，对初学者非常友好。',
    time: '2025-05-20 14:20',
    replyCount: 0,
  },
])

// 删除评论
const deleteComment = (index) => {
  ElMessageBox.confirm('确定要删除这条评论吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  })
    .then(() => {
      comments.value.splice(index, 1)
      ElMessage.success('已删除评论')
    })
    .catch(() => {
      // 用户取消操作
    })
}
</script>

<style scoped>
.user-comments {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.comments-header {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.comments-header h3 {
  margin: 0;
  font-size: 20px;
  color: #333;
  font-weight: 600;
}

/*
 * 列表自身滚动（配合 UserCenter 锁定的内容区高度），
 * 让"我的评论"标题始终固定在卡片顶部。
 */
.comments-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
}

.comment-card {
  margin-bottom: 16px;
}

.comment-content {
  padding: 16px;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}

.comment-article {
  font-size: 14px;
  color: #1890ff;
  font-weight: 500;
}

.comment-time {
  font-size: 12px;
  color: #999;
}

.comment-text {
  margin: 0 0 16px 0;
  color: #333;
  line-height: 1.6;
  font-size: 14px;
}

.comment-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.comment-stats {
  display: flex;
  gap: 16px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
}

:deep(.el-empty) {
  padding: 40px 0;
}
</style>
