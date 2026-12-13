<template>
  <!-- 文章详情：原型 #p-article · detail-grid 双栏（正文与侧栏各自内部滚动） -->
  <main class="article-page page-container">
    <div class="detail-grid">
      <article class="article-body glass">
        <ArticleContent />
      </article>
      <aside class="detail-aside">
        <ArticleAuthor />
        <CommentGuide />
      </aside>
    </div>
  </main>
</template>
<script setup lang="ts">
import ArticleContent from '@/components/article/ArticleContent.vue'
import ArticleAuthor from '@/components/article/ArticleAuthor.vue'
import CommentGuide from '@/components/comment/CommentGuide.vue'
import { provide } from 'vue'
import { ref } from 'vue'

const articleContent = ref('') // 定义一个响应式变量来存储文章内容
provide('content', articleContent) // 提供一个空的 content 变量
</script>
<style scoped>
/* ---------- 详情页骨架：容器 flex column，detail-grid 拉伸对齐，内部滚动 ---------- */
.article-page {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  /* 导航由 .app-with-header 让位（--header-offset），顶部留白按原型协调减到 24px */
  padding-top: 24px;
  padding-bottom: 24px;
}

.detail-grid {
  flex: 1;
  min-height: 0;
  width: 100%;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 34px;
  /* fit 规则：格子高度受布局约束，两栏拉伸对齐后内部滚动才生效 */
  align-items: stretch;
}

.article-body {
  min-height: 0;
  overflow-y: auto;
  padding: 42px 46px;
  border-radius: var(--radius-lg);
}

.detail-aside {
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 22px;
}

@media (max-width: 1020px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .article-body,
  .detail-aside {
    overflow-y: visible;
  }
}

@media (max-width: 768px) {
  .article-body {
    padding: 28px 22px;
  }
}
</style>
<style>
.left-section {
  display: flex;
  align-items: center;
  gap: 20px;
}

.logo {
  font-size: 18px;
  font-weight: bold;
  color: var(--ink);
}

.el-menu {
  border-bottom: none;
}

.el-menu--horizontal .el-menu-item {
  font-size: 14px;
  color: var(--ink-dim);
}

.right-section {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-input {
  width: 200px;
  margin-right: 10px;
}

.main-container {
  width: 92%; /* 基础宽度 */
  max-width: 1600px; /* 最大限制 */
  min-width: 300px; /* 最小限制 */
  /* 导航占位 --header-offset + 页脚约 84px；短文章时也撑满一屏，页脚贴底且不出滚动条 */
  min-height: calc(100vh - var(--header-offset) - 84px);
  margin: 20px auto;
  padding: 0 2%; /* 改用百分比内边距 */
}

/* 响应式适配 */
@media (max-width: 768px) {
  .main-container {
    width: 96%;
    padding: 0 3%;
  }

  .article-title {
    font-size: 16px;
  }
}
</style>
