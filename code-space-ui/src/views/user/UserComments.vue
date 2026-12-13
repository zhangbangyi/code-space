<template>
  <div class="user-comments">
    <div class="panel-head">
      <h2>我的评论</h2>
      <p class="p-sub">你参与过的讨论都在这里，删除后不可恢复。</p>
    </div>

    <div class="comments-list">
      <div v-for="(comment, index) in comments" :key="index" class="tl-card comment-card">
        <div class="tl-head">
          <b class="row-title">评论文章：{{ comment.articleTitle }}</b>
          <time>{{ comment.time }}</time>
        </div>
        <p class="row-summary">{{ comment.content }}</p>
        <div class="tl-metrics">
          <span>💬 {{ comment.replyCount }} 回复</span>
          <span class="tl-actions">
            <el-button link type="danger" @click="deleteComment(index)"> 删除 </el-button>
          </span>
        </div>
      </div>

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

.panel-head h2 {
  margin: 0 0 6px;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 900;
}
.p-sub {
  margin: 0 0 22px;
  font-size: 13px;
  color: var(--ink-faint);
}

/*
 * 列表自身滚动（配合 panel-card 锁定的内容区高度），
 * 让"我的评论"标题始终固定在卡片顶部。
 */
.comments-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-bottom: 4px;
}

.comments-list > * {
  flex-shrink: 0;
}

/* ---------- 玻璃行卡（拷自原型 .tl-card） ---------- */
.tl-card {
  padding: 20px 22px;
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.11);
  transition: all 0.3s;
}
.tl-card:hover {
  transform: translateX(4px);
  border-color: rgba(255, 255, 255, 0.22);
}
.tl-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}
.tl-head b {
  font-family: var(--font-display);
  font-size: 15.5px;
}
.tl-head time {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
}
.row-title {
  color: var(--cyan);
  overflow-wrap: anywhere;
}
.row-summary {
  font-size: 13px;
  color: var(--ink-dim);
  margin: 0 0 10px;
  line-height: 1.7;
}
.tl-metrics {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-faint);
}
.tl-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
}

:deep(.el-empty) {
  padding: 40px 0;
}
</style>
