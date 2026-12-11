<template>
  <div class="article-detail">
    <el-skeleton v-if="loading" :rows="8" animated />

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
      <p class="crumb"><a @click="goArticles">全部文章</a> / 正文</p>

      <h1 class="title">{{ article.title }}</h1>

      <div class="article-byline">
        <span class="mini-avatar">{{ avatarChar }}</span>
        <span class="byline-id">
          <b>{{ article.authorName }}</b>
          <small>{{ article.createdAt }}</small>
        </span>
        <!--
          互动数据对所有访客可见（含未登录）：浏览/点赞/收藏计数来自后端实时值，
          只有点赞、收藏按钮需要登录才能操作。
        -->
        <div class="byline-metrics">
          <span>◈ {{ article.viewCount }} 阅读</span>
          <span>♡ {{ article.likeCount }}</span>
          <span>☆ {{ article.collectCount }}</span>
        </div>
      </div>

      <!-- eslint-disable-next-line vue/no-v-html -- 文章正文为作者撰写的富文本，后端已做入库校验 -->
      <div class="article-content" v-html="article.content"></div>

      <div class="interact-bar">
        <button
          type="button"
          class="btn-ghost"
          :class="{ liked: article.liked }"
          :disabled="acting"
          @click="likeArticle"
        >
          {{ article.liked ? '♡ 已赞' : '♡ 点赞' }} {{ article.likeCount }}
        </button>
        <button
          type="button"
          class="btn-ghost"
          :class="{ marked: article.collected }"
          :disabled="acting"
          @click="collectArticle"
        >
          {{ article.collected ? '☆ 已收藏' : '☆ 收藏' }} {{ article.collectCount }}
        </button>
        <button type="button" class="btn-ghost" @click="scrollToComments">💬 评论</button>
        <button type="button" class="btn-ghost" @click="goAskAi">✦ 问 AI 这篇文章</button>
      </div>

      <!-- 评论区域 -->
      <Comment :article-id="route.params.articleId" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, inject, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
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

/** mini-avatar：取作者名首字符 */
const avatarChar = computed(() => article.authorName?.charAt(0) || '码')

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
const goArticles = () => router.push('/layout/articles')
const goAskAi = () => router.push('/layout/customerService')

const scrollToComments = () => {
  document.querySelector('.comment-section')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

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
  color: var(--ink);
}

/* ---------- 面包屑 / 标题（原型 .crumb / .article-body h1.title） ---------- */
.crumb {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-faint);
  margin: 0 0 20px;
}

.crumb a {
  color: var(--cyan);
  cursor: pointer;
  transition: color 0.3s;
}

.crumb a:hover {
  color: var(--mint);
}

.title {
  font-family: var(--font-display);
  font-size: clamp(26px, 3.2vw, 40px);
  font-weight: 900;
  line-height: 1.4;
  margin: 0 0 18px;
  color: var(--ink);
}

/* ---------- 署名行（原型 .article-byline / .byline-metrics） ---------- */
.article-byline {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 0 22px;
  margin-bottom: 26px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.09);
}

.article-byline .mini-avatar {
  width: 40px;
  height: 40px;
  font-size: 15px;
}

.article-byline b {
  font-size: 14.5px;
}

.article-byline small {
  display: block;
  color: var(--ink-faint);
  font-size: 12px;
}

.byline-metrics {
  margin-left: auto;
  display: flex;
  gap: 16px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-faint);
  white-space: nowrap;
}

/* ---------- mini-avatar 统一规范：圆形、首字母、琥珀-品红渐变底、深色文字 ---------- */
.mini-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  flex: none;
  display: grid;
  place-items: center;
  font-size: 15px;
  font-weight: 700;
  color: #0b0d1c;
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  user-select: none;
}

/* ---------- 正文排版（原型 .article-content，v-html 深度选择器） ---------- */
.article-content {
  word-break: break-word;
}

.article-content :deep(p) {
  color: var(--ink-dim);
  font-size: 15px;
  line-height: 1.85;
  margin: 0 0 18px;
}

.article-content :deep(h2) {
  font-family: var(--font-display);
  font-size: 23px;
  font-weight: 700;
  margin: 34px 0 16px;
  color: var(--ink);
}

.article-content :deep(h2)::before {
  content: '§ ';
  color: var(--violet);
  font-family: var(--font-latin);
}

.article-content :deep(h3) {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  margin: 26px 0 12px;
  color: var(--ink);
}

.article-content :deep(h4),
.article-content :deep(h5),
.article-content :deep(h6) {
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
  margin: 22px 0 10px;
  color: var(--ink);
}

.article-content :deep(blockquote) {
  padding: 16px 22px;
  border-left: 3px solid var(--violet);
  border-radius: 0 14px 14px 0;
  background: rgba(167, 139, 255, 0.08);
  color: var(--ink-dim);
  font-size: 14px;
  margin: 0 0 18px;
}

/* 代码块：对齐原型 .code-block（暗底、圆角、等宽字体） */
.article-content :deep(pre) {
  border-radius: 14px;
  overflow-x: auto;
  margin: 0 0 18px;
  padding: 18px 20px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(10, 12, 26, 0.6);
  font-family: var(--font-mono);
  font-size: 12.5px;
  line-height: 1.95;
  color: var(--ink-dim);
}

.article-content :deep(pre code) {
  background: none;
  border: none;
  padding: 0;
  border-radius: 0;
  color: inherit;
  font-size: inherit;
}

.article-content :deep(code) {
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--cyan);
  background: rgba(89, 227, 255, 0.1);
  padding: 2px 7px;
  border-radius: 6px;
}

.article-content :deep(img) {
  max-width: 100%;
  border-radius: 12px;
  margin: 10px 0;
}

.article-content :deep(a) {
  color: var(--cyan);
}

.article-content :deep(a:hover) {
  color: var(--mint);
}

.article-content :deep(ul),
.article-content :deep(ol) {
  padding-left: 24px;
  margin: 0 0 18px;
  color: var(--ink-dim);
  font-size: 15px;
}

.article-content :deep(li) {
  margin-bottom: 6px;
}

.article-content :deep(strong) {
  color: var(--ink);
}

.article-content :deep(hr) {
  border: none;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  margin: 26px 0;
}

.article-content :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 0 0 18px;
  font-size: 13.5px;
}

.article-content :deep(th),
.article-content :deep(td) {
  border: 1px solid rgba(255, 255, 255, 0.12);
  padding: 8px 12px;
  color: var(--ink-dim);
}

.article-content :deep(th) {
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink);
}

/* ---------- 互动条（原型 .interact-bar / .btn-ghost / .liked） ---------- */
.interact-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 22px;
}

.btn-ghost {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 22px;
  border-radius: 999px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--glass-border);
  color: var(--ink);
  font-size: 13.5px;
  font-family: var(--font-body);
  transition: all 0.3s;
}

.btn-ghost:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.11);
  transform: translateY(-2px);
}

.btn-ghost.liked {
  color: var(--magenta);
  border-color: rgba(255, 122, 217, 0.4);
  background: rgba(255, 122, 217, 0.1);
}

.btn-ghost.marked {
  color: var(--amber);
  border-color: rgba(255, 196, 107, 0.4);
  background: rgba(255, 196, 107, 0.1);
}

.btn-ghost:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (max-width: 768px) {
  .byline-metrics {
    margin-left: 0;
    width: 100%;
  }
}
</style>
