<template>
  <section class="article-feed">
    <div v-if="loading" class="loading-list"><el-skeleton v-for="item in 3" :key="item" :rows="4" animated /></div>
    <div v-else-if="errorMessage" class="state-card">
      <el-icon><WarningFilled /></el-icon>
      <h3>文章暂时加载失败</h3>
      <p>{{ errorMessage }}</p>
      <el-button type="primary" @click="getArticle">重新加载</el-button>
    </div>
    <div v-else-if="filteredArticles.length === 0" class="state-card">
      <el-icon><Document /></el-icon>
      <h3>{{ keyword ? '没有找到相关文章' : '还没有文章' }}</h3>
      <p>{{ keyword ? '换一个关键词试试，或清空搜索条件。' : '成为第一个分享经验的人吧。' }}</p>
      <el-button v-if="!keyword" type="primary" @click="goPublish">开始创作</el-button>
    </div>
    <article
      v-for="(article, index) in visibleArticles"
      :key="article.id || index"
      class="article-card"
      @click="showArticle(article.id)"
    >
      <div class="article-media" :class="`tone-${index % 4}`">
        <img v-if="article.coverImage" :src="article.coverImage" :alt="article.title" />
        <el-icon v-else><component :is="mediaIcons[index % mediaIcons.length]" /></el-icon>
      </div>
      <div class="article-body">
        <div class="article-topline">
          <span class="article-category">{{ categoryName(article.categoryId) }}</span
          ><time>{{ formatDate(article.createdAt) }}</time>
        </div>
        <h3>{{ article.title || '未命名文章' }}</h3>
        <p>{{ article.summary || '作者还没有填写摘要，点击查看完整内容。' }}</p>
        <div class="article-footer">
          <span class="metric"
            ><el-icon><View /></el-icon>{{ article.viewCount || 0 }}</span
          ><button
            class="like-button"
            :class="{ liked: likedArticles.has(article.id) }"
            type="button"
            title="点赞"
            @click.stop="toggleLike(article)"
          >
            <el-icon><StarFilled /></el-icon>{{ article.likeCount || 0 }}</button
          ><button
            class="collect-button"
            :class="{ collected: collectedArticles.has(article.id) }"
            type="button"
            title="收藏"
            @click.stop="toggleCollect(article)"
          >
            <el-icon><Collection /></el-icon>{{ article.collectCount || 0 }}</button
          ><span v-if="article.commentCount" class="metric"
            ><el-icon><ChatDotRound /></el-icon>{{ article.commentCount }}</span
          >
        </div>
      </div>
    </article>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ChatDotRound,
  Collection,
  Document,
  Monitor,
  MostlyCloudy,
  StarFilled,
  View,
  WarningFilled,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getArticleList, toggleLike as toggleLikeApi } from '@/api/article'
import { toggleCollect as toggleCollectApi } from '@/api/collection'
import { getToken } from '@/utils/request'

const router = useRouter()
const route = useRoute()
const articles = ref([])
const loading = ref(false)
const errorMessage = ref('')
const likedArticles = ref(new Set())
const collectedArticles = ref(new Set())
const mediaIcons = [Document, Monitor, MostlyCloudy]
const keyword = computed(() =>
  String(route.query.keyword || '')
    .trim()
    .toLowerCase(),
)
const filteredArticles = computed(() =>
  !keyword.value
    ? articles.value
    : articles.value.filter((article) =>
        `${article.title || ''} ${article.summary || ''} ${article.authorName || ''}`
          .toLowerCase()
          .includes(keyword.value),
      ),
)
/**
 * 首页只铺最新 3 条（接口本身按 created_at desc 返回）。
 * 带 keyword 的标签搜索不截断，否则命中超过 3 条时会被静默吃掉。
 */
const visibleArticles = computed(() => (keyword.value ? filteredArticles.value : filteredArticles.value.slice(0, 3)))
const categories = { 1: '前端工程', 2: 'Python', 3: 'UI 设计', 4: '后端工程', 5: '云开发', 6: '其他' }
const categoryName = (id) => categories[id] || '技术笔记'
const formatDate = (value) =>
  value
    ? new Date(value).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
    : '最近更新'
const showArticle = (id) => id && router.push(`/article/${id}`)
const goPublish = () => router.push('/layout/articlePublish')
const getArticle = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const response = await getArticleList()
    if (response.data.code === 200) {
      articles.value = response.data.data || []
      // 后端只在登录时下发 liked/collected，匿名访问得到空集合（按钮不点亮）
      likedArticles.value = new Set(articles.value.filter((item) => item.liked).map((item) => item.id))
      collectedArticles.value = new Set(articles.value.filter((item) => item.collected).map((item) => item.id))
    } else throw new Error(response.data.msg || '接口返回异常')
  } catch (error) {
    errorMessage.value = error.message || '网络连接异常'
  } finally {
    loading.value = false
  }
}
/** 互动接口需要登录态，未登录时先登录再回来 */
const ensureLogin = () => {
  if (getToken()) return true
  ElMessage.info('登录后才能参与互动')
  router.push({ path: '/userLogin', query: { redirect: route.fullPath } })
  return false
}
const toggleLike = async (article) => {
  if (!article.id || !ensureLogin()) return
  try {
    const response = await toggleLikeApi(article.id)
    if (response.data.code !== 200) throw new Error(response.data.msg || '点赞失败')
    const result = response.data.data
    if (!result) return
    // 计数取后端真实值，避免并发下前端 ±1 推算与库里漂移
    const nextSet = new Set(likedArticles.value)
    if (result.liked) nextSet.add(article.id)
    else nextSet.delete(article.id)
    likedArticles.value = nextSet
    article.likeCount = result.likeCount
  } catch (error) {
    ElMessage.error(error.message || '点赞失败')
  }
}
const toggleCollect = async (article) => {
  if (!article.id || !ensureLogin()) return
  try {
    const response = await toggleCollectApi(article.id)
    if (response.data.code !== 200) throw new Error(response.data.msg || '收藏失败')
    const result = response.data.data
    if (!result) return
    const nextSet = new Set(collectedArticles.value)
    if (result.collected) nextSet.add(article.id)
    else nextSet.delete(article.id)
    collectedArticles.value = nextSet
    article.collectCount = result.collectCount
  } catch (error) {
    ElMessage.error(error.message || '收藏失败')
  }
}
onMounted(getArticle)
defineExpose({ getArticle })
</script>

<style scoped>
.article-feed {
  display: grid;
  gap: 24px;
}
.loading-list {
  display: grid;
  gap: 20px;
  padding: 20px;
}
.article-card {
  display: flex;
  gap: 24px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--paper);
  cursor: pointer;
  transition:
    transform 0.25s,
    box-shadow 0.25s;
}
.article-card:hover {
  box-shadow: var(--shadow-float);
  transform: translateY(-2px);
}
.article-media {
  display: grid;
  flex: 0 0 38%;
  min-height: 170px;
  place-items: center;
  overflow: hidden;
  border-radius: 8px;
  color: var(--brand-dark);
  background: var(--brand-pale);
}
.article-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.article-media :deep(.el-icon) {
  font-size: 42px;
  opacity: 0.62;
}
.tone-1 {
  color: var(--warm-700);
  background: var(--warm-200);
}
.tone-2 {
  color: var(--brand-700);
  background: var(--brand-100);
}
.tone-3 {
  color: var(--warm-700);
  background: var(--warm-300);
}
.article-body {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  justify-content: space-between;
}
.article-topline {
  display: flex;
  align-items: center;
  gap: 10px;
}
.article-category {
  padding: 2px 8px;
  border-radius: 4px;
  color: var(--brand-dark);
  background: var(--brand-soft);
  font-size: 12px;
  font-weight: 600;
}
.article-topline time {
  color: var(--muted);
  font-size: 12px;
}
.article-body h3 {
  margin: 12px 0 8px;
  font: 600 clamp(20px, 2.4vw, 27px)/1.25 var(--font-display);
}
.article-body p {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  color: var(--muted);
  font-size: 15px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.article-footer {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 18px;
  color: var(--muted);
  font-size: 12px;
}
.metric,
.like-button,
.collect-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.like-button,
.collect-button {
  padding: 0;
  border: 0;
  color: inherit;
  background: transparent;
  cursor: pointer;
}
.like-button:hover,
.like-button.liked,
.collect-button:hover,
.collect-button.collected {
  color: var(--brand);
}
.state-card {
  padding: 60px 24px;
  border: 1px dashed var(--line);
  text-align: center;
}
.state-card > .el-icon {
  color: var(--brand);
  font-size: 28px;
}
.state-card h3 {
  margin: 12px 0 4px;
  font-family: var(--font-display);
}
.state-card p {
  margin: 0 0 18px;
  color: var(--muted);
}
@media (max-width: 600px) {
  .article-card {
    flex-direction: column;
    gap: 16px;
  }
  .article-media {
    flex-basis: auto;
    min-height: 150px;
  }
  .article-body h3 {
    font-size: 22px;
  }
}
</style>
