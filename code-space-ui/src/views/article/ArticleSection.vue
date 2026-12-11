<template>
  <section class="article-list">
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
      @pointermove="glow"
    >
      <div class="card-top">
        <span class="card-tag" :class="tagTone(index)">{{ categoryName(article.categoryId) }}</span>
      </div>
      <h3>{{ article.title || '未命名文章' }}</h3>
      <p class="excerpt">{{ article.summary || '作者还没有填写摘要，点击查看完整内容。' }}</p>
      <div class="card-meta">
        <span class="mini-avatar" :style="avatarStyle(article.authorName)">{{ avatarChar(article.authorName) }}</span
        ><span>{{ article.authorName || '匿名作者' }}</span>
        <div class="metrics">
          <span>◈ {{ compact(article.viewCount || 0) }}</span
          ><button
            class="like-button"
            :class="{ liked: likedArticles.has(article.id) }"
            type="button"
            title="点赞"
            @click.stop="toggleLike(article)"
          >
            ♡ {{ article.likeCount || 0 }}</button
          ><button
            class="collect-button"
            :class="{ collected: collectedArticles.has(article.id) }"
            type="button"
            title="收藏"
            @click.stop="toggleCollect(article)"
          >
            ☆ {{ article.collectCount || 0 }}</button>
        </div>
      </div>
    </article>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Document, WarningFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getArticleList, toggleLike as toggleLikeApi } from '@/api/article'
import { getCategories } from '@/api/category'
import { toggleCollect as toggleCollectApi } from '@/api/collection'
import { getToken } from '@/utils/request'

const router = useRouter()
const route = useRoute()
const articles = ref([])
const loading = ref(false)
const errorMessage = ref('')
const likedArticles = ref(new Set())
const collectedArticles = ref(new Set())
const categories = ref([])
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
const categoryName = (id) => categories.value.find((category) => category.id === id)?.name || '未分类'
/** 阅读量按原型习惯缩写为 1.2k */
const compact = (number) => (number > 999 ? `${(number / 1000).toFixed(number > 9999 ? 0 : 1)}k` : number)
/** 分类胶囊按原型在青/紫/洋红/琥珀四色间轮换 */
const tagTones = ['', 'v', 'm', 'a']
const tagTone = (index) => tagTones[index % tagTones.length]
/** mini-avatar：姓名首字 + 按姓名散列出的极光渐变底 */
const avatarGradients = [
  'linear-gradient(135deg, var(--cyan), var(--violet))',
  'linear-gradient(135deg, var(--amber), var(--magenta))',
  'linear-gradient(135deg, var(--mint), var(--cyan))',
  'linear-gradient(135deg, var(--violet), var(--magenta))',
  'linear-gradient(135deg, var(--magenta), var(--amber))',
]
const avatarStyle = (name) => {
  const text = String(name || '').trim()
  let hash = 0
  for (const char of text) hash += char.codePointAt(0)
  return { background: avatarGradients[hash % avatarGradients.length] }
}
const avatarChar = (name) => String(name || '').trim()[0] || '匿'
/** 原型卡片光晕：跟随指针写入 --mx/--my，点亮卡片 ::before */
const glow = (event) => {
  const card = event.currentTarget
  const rect = card.getBoundingClientRect()
  card.style.setProperty('--mx', `${event.clientX - rect.left}px`)
  card.style.setProperty('--my', `${event.clientY - rect.top}px`)
}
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
const loadCategories = async () => {
  try {
    const response = await getCategories()
    if (response.data.code !== 200) throw new Error(response.data.msg || '分类加载失败')
    categories.value = response.data.data || []
  } catch (error) {
    ElMessage.error(error.message || '分类加载失败')
  }
}

onMounted(() => {
  getArticle()
  loadCategories()
})
defineExpose({ getArticle })
</script>

<style scoped>
/* ================= 文章卡（原型 310-329 + card-tag 85-89） ================= */
.article-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}
.loading-list,
.state-card {
  grid-column: 1 / -1;
}
.loading-list {
  display: grid;
  gap: 20px;
}
.article-card {
  position: relative;
  overflow: hidden;
  padding: 24px 24px 20px;
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-md);
  background: var(--glass);
  backdrop-filter: blur(var(--blur)) saturate(150%);
  -webkit-backdrop-filter: blur(var(--blur)) saturate(150%);
  box-shadow: var(--shadow-glass), inset 0 1px 0 rgba(255, 255, 255, 0.13);
  cursor: pointer;
  transition:
    transform 0.45s cubic-bezier(0.22, 0.9, 0.3, 1),
    box-shadow 0.45s,
    border-color 0.45s;
}
.article-card::before {
  content: '';
  position: absolute;
  inset: 0;
  opacity: 0;
  background: radial-gradient(420px 200px at var(--mx, 50%) var(--my, 0%), rgba(167, 139, 255, 0.16), transparent 70%);
  pointer-events: none;
  transition: opacity 0.5s;
}
.article-card:hover {
  transform: translateY(-6px);
  border-color: rgba(255, 255, 255, 0.24);
  box-shadow: var(--shadow-lift), inset 0 1px 0 rgba(255, 255, 255, 0.2);
}
.article-card:hover::before {
  opacity: 1;
}
.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.card-tag {
  padding: 5px 13px;
  border: 1px solid rgba(89, 227, 255, 0.3);
  border-radius: 999px;
  background: rgba(89, 227, 255, 0.12);
  color: var(--cyan);
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.14em;
}
.card-tag.v {
  background: rgba(167, 139, 255, 0.13);
  color: var(--violet);
  border-color: rgba(167, 139, 255, 0.32);
}
.card-tag.m {
  background: rgba(255, 122, 217, 0.12);
  color: var(--magenta);
  border-color: rgba(255, 122, 217, 0.3);
}
.card-tag.a {
  background: rgba(255, 196, 107, 0.12);
  color: var(--amber);
  border-color: rgba(255, 196, 107, 0.3);
}
.article-card h3 {
  margin: 0 0 9px;
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  line-height: 1.55;
  overflow-wrap: anywhere;
  transition: color 0.3s;
}
.article-card:hover h3 {
  color: var(--cyan);
}
.article-card p.excerpt {
  display: -webkit-box;
  margin: 0 0 18px;
  overflow: hidden;
  color: var(--ink-dim);
  font-size: 13px;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.card-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ink-faint);
  font-size: 12.5px;
}
.mini-avatar {
  flex: none;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #0b0d1c;
  font-size: 11px;
  font-weight: 700;
}
.card-meta .metrics {
  display: flex;
  gap: 13px;
  margin-left: auto;
  font-family: var(--font-mono);
  font-size: 11.5px;
}
.like-button,
.collect-button {
  padding: 0;
  border: 0;
  color: inherit;
  background: none;
  font-family: inherit;
  font-size: inherit;
  cursor: pointer;
  transition: color 0.3s;
}
.like-button:hover,
.collect-button:hover {
  color: var(--cyan);
}
.like-button.liked {
  color: var(--magenta);
}
.collect-button.collected {
  color: var(--amber);
}
.state-card {
  padding: 60px 24px;
  border: 1px dashed var(--glass-border);
  border-radius: var(--radius-md);
  color: var(--ink-dim);
  text-align: center;
}
.state-card > .el-icon {
  color: var(--cyan);
  font-size: 28px;
}
.state-card h3 {
  margin: 12px 0 4px;
  font-family: var(--font-display);
}
.state-card p {
  margin: 0 0 18px;
  color: var(--ink-faint);
}
@media (max-width: 620px) {
  .article-list {
    grid-template-columns: 1fr;
  }
}
</style>
