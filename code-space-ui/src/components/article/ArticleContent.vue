<template>
  <div class="article-detail">
    <!-- 左侧文章内容 (3:1比例) -->
    <el-card class="article-card">
      <template v-if="loading">
        <el-skeleton :rows="8" animated />
      </template>

      <el-result v-else-if="errorMessage" icon="warning" title="文章加载失败" :sub-title="errorMessage">
        <template #extra>
          <el-button type="primary" @click="loadArticle">重新加载</el-button>
        </template>
      </el-result>

      <el-result
        v-else-if="notFound"
        icon="info"
        title="文章暂不可访问"
        sub-title="它可能已被删除、尚未发布，或你没有查看权限。"
      >
        <template #extra>
          <el-button @click="goHome">返回首页</el-button>
        </template>
      </el-result>

      <template v-else>
        <h1 class="title">{{ article.title }}</h1>
        <div class="meta">
          <span class="date">{{ article.authorName }}</span>
          <el-divider direction="vertical" />
          <span class="category">{{ article.createdAt }}</span>
        </div>

        <!--
          互动数据对所有访客可见（含未登录）：浏览/点赞/收藏计数来自后端实时值，
          只有点赞、收藏按钮需要登录才能操作。
        -->
        <div class="engagement">
          <div class="engagement-metrics">
            <span class="metric"
              ><el-icon><View /></el-icon>{{ article.viewCount }} 次浏览</span
            >
            <span class="metric"
              ><el-icon><StarFilled /></el-icon>{{ article.likeCount }} 点赞</span
            >
            <span class="metric"
              ><el-icon><Collection /></el-icon>{{ article.collectCount }} 收藏</span
            >
          </div>
          <div class="engagement-actions">
            <button
              type="button"
              class="action-button"
              :class="{ active: article.liked }"
              :disabled="acting"
              @click="likeArticle"
            >
              <el-icon><StarFilled /></el-icon>{{ article.liked ? '已点赞' : '点赞' }}
            </button>
            <button
              type="button"
              class="action-button"
              :class="{ active: article.collected }"
              :disabled="acting"
              @click="collectArticle"
            >
              <el-icon><Collection /></el-icon>{{ article.collected ? '已收藏' : '收藏' }}
            </button>
          </div>
        </div>

        <!-- eslint-disable-next-line vue/no-v-html -- 文章正文为作者撰写的富文本，后端已做入库校验 -->
        <div class="content" v-html="article.content"></div>
      </template>
    </el-card>

    <!-- 评论区域 -->
    <div class="comment-section">
      <Comment :article-id="route.params.articleId" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { inject, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Collection, StarFilled, View } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getArticleDetail, toggleLike as toggleLikeApi } from '@/api/article'
import { toggleCollect as toggleCollectApi } from '@/api/collection'
import { getToken } from '@/utils/request'
import { describeRequestError } from '@/utils/errorMessage'
import Comment from '@/components/comment/Comment.vue'

const route = useRoute()
const router = useRouter()
const article = reactive({
  title: '',
  content: '',
  authorName: '',
  createdAt: '',
  viewCount: 0,
  likeCount: 0,
  collectCount: 0,
  liked: false,
  collected: false,
})

const loading = ref(true)
const errorMessage = ref('')
/** 点赞/收藏请求进行中，避免连点发出多次请求 */
const acting = ref(false)
/** 后端对"不存在/无权限"统一返回 data=null，这里据此展示友好提示而不是空白页 */
const notFound = ref(false)

interface ProvidedContent {
  value: string
}
const content = inject<ProvidedContent | null>('content', null)

const loadArticle = async () => {
  const articleId = String(route.params.articleId ?? '')
  if (!articleId) {
    notFound.value = true
    loading.value = false
    return
  }

  loading.value = true
  errorMessage.value = ''
  notFound.value = false
  try {
    const res = await getArticleDetail(articleId)
    const data = res.data?.data
    if (res.data?.code === 200 && data) {
      article.title = data.title ?? ''
      article.content = data.content ?? ''
      article.authorName = data.authorName ?? ''
      article.createdAt = data.createdAt ?? ''
      article.viewCount = data.viewCount ?? 0
      article.likeCount = data.likeCount ?? 0
      article.collectCount = data.collectCount ?? 0
      article.liked = Boolean(data.liked)
      article.collected = Boolean(data.collected)
      // 内容区依赖注入的 content（目录组件使用），这里同步一次
      if (content) content.value = article.content
    } else {
      notFound.value = true
      resetArticle()
    }
  } catch (error) {
    errorMessage.value = describeRequestError(error, '文章加载失败')
    ElMessage.error(errorMessage.value)
    resetArticle()
  } finally {
    loading.value = false
  }
}

const resetArticle = () => {
  article.title = ''
  article.content = ''
  article.authorName = ''
  article.createdAt = ''
  article.viewCount = 0
  article.likeCount = 0
  article.collectCount = 0
  article.liked = false
  article.collected = false
  if (content) content.value = ''
}

/** 互动接口需要登录态，未登录时先登录再回到这篇文章 */
const ensureLogin = () => {
  if (getToken()) return true
  ElMessage.info('登录后才能参与互动')
  router.push({ path: '/userLogin', query: { redirect: route.fullPath } })
  return false
}

const currentArticleId = () => Number(route.params.articleId ?? 0)

/**
 * 点赞 / 收藏的公共流程：计数一律采用后端返回值。
 *
 * 不用前端 ±1 推算，是为了避免并发操作后详情页与列表页显示不同的数字。
 */
const runEngagement = async (kind: 'like' | 'collect') => {
  const articleId = currentArticleId()
  if (!articleId || !ensureLogin()) return
  acting.value = true
  try {
    if (kind === 'like') {
      const res = await toggleLikeApi(articleId)
      if (res.data.code !== 200) throw new Error(res.data.msg || '点赞失败')
      if (res.data.data) {
        article.liked = res.data.data.liked
        article.likeCount = res.data.data.likeCount
      }
    } else {
      const res = await toggleCollectApi(articleId)
      if (res.data.code !== 200) throw new Error(res.data.msg || '收藏失败')
      if (res.data.data) {
        article.collected = res.data.data.collected
        article.collectCount = res.data.data.collectCount
      }
    }
  } catch (error) {
    ElMessage.error(describeRequestError(error, kind === 'like' ? '点赞失败' : '收藏失败'))
  } finally {
    acting.value = false
  }
}

const likeArticle = () => runEngagement('like')
const collectArticle = () => runEngagement('collect')

const goHome = () => router.push('/layout/articleHome')

/*
 * 用 immediate 监听路由参数，而不是只在 onMounted 里取数。
 *
 * 文章详情是同一个路由组件，从 A 文章切到 B 文章（以及浏览器前进/后退）时
 * 组件会被复用而不重新挂载，onMounted 不会再次触发——只在那里取数就会一直显示空白。
 */
watch(() => route.params.articleId, loadArticle, { immediate: true })
</script>

<style scoped>
.article-detail {
  max-width: 1200px;
  margin: 20px auto;
  padding: 0 20px;
}

.article-card {
  margin-bottom: 20px;
}

.article-card .title {
  font-size: 24px;
  margin-bottom: 12px;
}

.article-card .meta {
  color: #666;
  margin-bottom: 20px;
}

.engagement {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  padding: 10px 0;
  border-top: 1px solid #f0f0f0;
  border-bottom: 1px solid #f0f0f0;
}

.engagement-metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: #666;
  font-size: 13px;
}

.metric {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.engagement-actions {
  display: flex;
  gap: 10px;
}

.action-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 14px;
  border: 1px solid var(--line, #dcdfe6);
  border-radius: 999px;
  color: #606266;
  background: #fff;
  font-size: 13px;
  cursor: pointer;
  transition:
    color 0.2s,
    border-color 0.2s,
    background 0.2s;
}

.action-button:hover:not(:disabled) {
  color: var(--brand, #409eff);
  border-color: var(--brand, #409eff);
}

.action-button.active {
  color: #fff;
  border-color: var(--brand, #409eff);
  background: var(--brand, #409eff);
}

.action-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.article-card .content {
  line-height: 1.8;
}

.article-card .content :deep(img) {
  /* 处理内容中的图片 */
  max-width: 100%;
  margin: 10px 0;
}

.comment-section {
  width: 100%;
}

.comment-section :deep(.comment-container) {
  max-width: 100%;
  margin: 20px 0;
  padding: 20px;
}

@media (max-width: 768px) {
  .article-card .title {
    font-size: 20px;
  }

  .comment-section :deep(.comment-container) {
    padding: 15px;
  }
}
</style>
