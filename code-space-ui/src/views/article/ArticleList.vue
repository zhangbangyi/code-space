<template>
  <main class="all-articles page-container">
    <!-- 按作者筛选时的上下文提示：自己的草稿不展示，避免作者以为文章丢了 -->
    <p v-if="hiddenOwnCount > 0" class="draft-note">
      另有 {{ hiddenOwnCount }} 篇你的草稿未在此显示，可在
      <button type="button" class="link-button" @click="goMyArticles">创作中心</button> 查看。
    </p>

    <!-- 筛选块：搜索框 + 分类 chips + 标签 pills（原型 .filter-block） -->
    <div class="filter-block glass">
      <div class="cat-row">
        <button type="button" class="search-go" title="搜索" @click="applySearch">🔍</button>
        <input
          v-model="keywordInput"
          class="g-input search-input"
          placeholder="搜索文章标题或关键词…"
          @keyup.enter="applySearch"
        />
        <span class="cat-sep" aria-hidden="true"></span>
        <button
          v-for="option in categoryOptions"
          :key="option.id"
          type="button"
          class="sel-chip"
          :class="{ on: categoryFilter === option.id }"
          @click="selectCategory(option.id)"
        >
          {{ option.name }}<small>{{ option.count }}</small>
        </button>
        <span class="flex-spacer" aria-hidden="true"></span>
        <span class="count-chip">
          <template v-if="authorFilter">正在查看 {{ authorFilter }} 的文章 · </template>
          <template v-else-if="keyword">关键词「{{ keyword }}」命中 {{ filtered.length }} 篇 · </template>
          共 {{ filtered.length }} 篇
        </span>
        <button v-if="hasFilter" type="button" class="sel-chip" @click="clearSearch">
          {{ authorFilter ? '查看全部' : '✕ 清空筛选' }}
        </button>
      </div>
      <div class="cat-row cat-row--tags">
        <span class="row-label">🏷 标签</span>
        <el-skeleton v-if="tagsLoading" :rows="1" animated class="tag-skeleton" />
        <span v-else-if="tagsError" class="row-note">
          标签加载失败，
          <button type="button" class="link-button" @click="loadTags">重试</button>
        </span>
        <template v-else-if="hotTags.length">
          <button
            v-for="tag in hotTags"
            :key="tag.id"
            type="button"
            class="tag-pill"
            :class="{ on: keyword === tag.name }"
            @click="filterByTag(tag.name)"
          >
            {{ tag.name }}<small>{{ tag.articleCount }}</small>
          </button>
        </template>
        <span v-else class="row-note">暂无标签</span>
      </div>
    </div>

    <!-- 卡片列表：fit 下内部滚动，grid 顶对齐 -->
    <div class="article-list">
      <template v-if="loading">
        <div v-for="item in 6" :key="item" class="article-card glass skeleton-card">
          <el-skeleton :rows="4" animated />
        </div>
      </template>

      <div v-else-if="errorMessage" class="state-card glass">
        <el-icon><WarningFilled /></el-icon>
        <h3>文章加载失败</h3>
        <p>{{ errorMessage }}</p>
        <button type="button" class="btn-primary" @click="load">重新加载</button>
      </div>

      <div v-else-if="filtered.length === 0" class="state-card glass">
        <el-icon><Document /></el-icon>
        <h3>{{ keyword ? '没有找到相关文章' : '还没有公开文章' }}</h3>
        <p>{{ keyword ? '换一个关键词或作者试试。' : '成为第一个分享经验的人吧。' }}</p>
        <button v-if="hasFilter" type="button" class="btn-primary" @click="clearSearch">清除筛选</button>
        <button v-else type="button" class="btn-primary" @click="goPublish">开始创作</button>
      </div>

      <template v-else>
        <article
          v-for="(article, index) in pagedArticles"
          :key="article.id || index"
          class="article-card glass"
          @click="openArticle(article.id)"
        >
          <div class="card-top">
            <span class="card-tag" :class="cardTone(index)">{{ categoryName(article.categoryId) }}</span>
            <time class="card-time">{{ formatDate(article.createdAt) }}</time>
          </div>
          <h3>{{ article.title || '未命名文章' }}</h3>
          <p class="excerpt">{{ article.summary || '作者还没有填写摘要，点击查看完整内容。' }}</p>
          <div class="card-meta">
            <span class="mini-avatar" :style="avatarStyle(index)">{{ avatarChar(article) }}</span>
            <button type="button" class="meta-author" @click.stop="filterByAuthor(article.authorName)">
              {{ article.authorName || '匿名作者' }}
            </button>
            <div class="metrics">
              <span>◈ {{ article.viewCount || 0 }}</span>
              <button
                type="button"
                class="metric-btn"
                :class="{ liked: likedIds.has(article.id) }"
                title="点赞"
                @click.stop="like(article)"
              >
                ♡ {{ article.likeCount || 0 }}
              </button>
              <button
                type="button"
                class="metric-btn"
                :class="{ collected: collectedIds.has(article.id) }"
                title="收藏"
                @click.stop="collect(article)"
              >
                ☆ {{ article.collectCount || 0 }}
              </button>
            </div>
          </div>
        </article>
      </template>
    </div>

    <!-- 分页：原型 .pager 玻璃按钮 -->
    <nav
      v-if="!loading && !errorMessage && filtered.length > 0 && totalPages > 1"
      class="pager"
      aria-label="分页"
    >
      <button type="button" :disabled="page <= 1" title="上一页" @click="goPage(page - 1)">‹</button>
      <template v-for="(slot, index) in pageSlots">
        <button v-if="slot === 'gap'" :key="`gap-${index}`" type="button" disabled>…</button>
        <button
          v-else
          :key="`num-${slot}`"
          type="button"
          :class="{ on: page === slot }"
          @click="goPage(slot)"
        >
          {{ slot }}
        </button>
      </template>
      <button type="button" :disabled="page >= totalPages" title="下一页" @click="goPage(page + 1)">›</button>
    </nav>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Document, WarningFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getArticleList, toggleLike as toggleLikeApi, type Article } from '@/api/article'
import { getCategories, type Category } from '@/api/category'
import { toggleCollect as toggleCollectApi } from '@/api/collection'
import { getHotTags, type Tag } from '@/api/tag'
import { getToken } from '@/utils/request'
import { describeRequestError } from '@/utils/errorMessage'
import { countOwnUnpublished, isPublished, selectVisibleArticles } from '@/utils/articleFilter'
import useUserIdStore from '@/stores/useUserId'

const route = useRoute()
const router = useRouter()
// 当前登录用户 ID，由 NavHeader 拉取资料后回填
const userStore = useUserIdStore()

/** 分页每页篇数 */
const PAGE_SIZE = 6

const articles = ref<Article[]>([])
const loading = ref(true)
const errorMessage = ref('')
const keywordInput = ref('')
const likedIds = ref(new Set<number>())
const collectedIds = ref(new Set<number>())
const categories = ref<Category[]>([])
const hotTags = ref<Tag[]>([])
const tagsLoading = ref(true)
const tagsError = ref('')
/** 0 表示"全部分类" */
const categoryFilter = ref(0)
const page = ref(1)

const categoryName = (id?: number) => categories.value.find((category) => category.id === id)?.name || '未分类'
const formatDate = (value?: string) =>
  value
    ? new Date(value).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
    : '最近更新'

/** 卡片装饰：头像渐变与分类标签配色按卡片顺序轮换，模拟原型的手工配色 */
const AVATAR_GRADIENTS = [
  'linear-gradient(135deg, #ffc46b, #ff7ad9)',
  'linear-gradient(135deg, #59e3ff, #7dffc4)',
  'linear-gradient(135deg, #7dffc4, #59e3ff)',
  'linear-gradient(135deg, #a78bff, #ff7ad9)',
  'linear-gradient(135deg, #ff7ad9, #a78bff)',
  'linear-gradient(135deg, #ffc46b, #59e3ff)',
]
const CARD_TONES = ['', 'v', 'm', 'a']
const avatarStyle = (index: number) => ({ background: AVATAR_GRADIENTS[index % AVATAR_GRADIENTS.length] })
const avatarChar = (article: Article) => (article.authorName || '匿').slice(0, 1)
const cardTone = (index: number) => CARD_TONES[index % CARD_TONES.length]

/** 路由上的关键词（来自导航栏搜索或站内筛选） */
const keyword = computed(() => String(route.query.keyword ?? '').trim())

/**
 * 只展示公开文章。
 *
 * 后端 /article/selectArticle 会返回全部状态（含他人草稿）；
 * 过滤规则集中在 utils/articleFilter（含单测），这里不重复实现。
 */
const published = computed(() => articles.value.filter(isPublished))

/** 若关键词恰好等于某位作者名，视为"按作者筛选"，给用户一个可清除的上下文 */
const authorFilter = computed(() => {
  if (!keyword.value) return ''
  return published.value.some((a) => a.authorName === keyword.value) ? keyword.value : ''
})

/** 当前登录用户自己的未公开文章数量，用于给出提示而不是静默丢弃 */
const hiddenOwnCount = computed(() => countOwnUnpublished(articles.value, userStore.userId))

/** 关键词命中的公开文章，分类计数与列表都基于它 */
const baseList = computed(() => selectVisibleArticles(articles.value, keyword.value))

/** 分类档位：全部 + 每个分类在当前结果集内的真实篇数 */
const categoryOptions = computed(() => {
  const options = [{ id: 0, name: '全部', count: baseList.value.length }]
  for (const category of categories.value) {
    options.push({
      id: category.id,
      name: category.name,
      count: baseList.value.filter((article) => article.categoryId === category.id).length,
    })
  }
  return options
})

const filtered = computed(() =>
  categoryFilter.value === 0
    ? baseList.value
    : baseList.value.filter((article) => article.categoryId === categoryFilter.value),
)

const totalPages = computed(() => Math.max(1, Math.ceil(filtered.value.length / PAGE_SIZE)))

const pagedArticles = computed(() => {
  const start = (page.value - 1) * PAGE_SIZE
  return filtered.value.slice(start, start + PAGE_SIZE)
})

/** 页码超过 7 个时收拢成 1 … 当前页邻居 … 末页，避免长列表把分页撑爆 */
const pageSlots = computed<(number | 'gap')[]>(() => {
  const total = totalPages.value
  if (total <= 7) return Array.from({ length: total }, (_, index) => index + 1)
  const slots: (number | 'gap')[] = [1]
  if (page.value > 3) slots.push('gap')
  for (let i = Math.max(2, page.value - 1); i <= Math.min(total - 1, page.value + 1); i++) slots.push(i)
  if (page.value < total - 2) slots.push('gap')
  slots.push(total)
  return slots
})

/** 是否处于筛选态（关键词或分类），决定"清空 / 清除筛选"入口 */
const hasFilter = computed(() => Boolean(keyword.value) || categoryFilter.value !== 0)

const load = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getArticleList()
    if (res.data.code !== 200) throw new Error(res.data.msg || '接口返回异常')
    articles.value = res.data.data ?? []
    syncInteractionState(articles.value)
  } catch (error) {
    errorMessage.value = describeRequestError(error, '文章加载失败')
  } finally {
    loading.value = false
  }
}

/** 热门标签：加载失败只降级成一行提示，不影响文章列表 */
const loadTags = async () => {
  tagsLoading.value = true
  tagsError.value = ''
  try {
    const res = await getHotTags(12)
    if (res.data.code !== 200) throw new Error(res.data.msg || '接口返回异常')
    hotTags.value = res.data.data ?? []
  } catch (error) {
    tagsError.value = describeRequestError(error, '标签加载失败')
  } finally {
    tagsLoading.value = false
  }
}

const loadCategories = async () => {
  try {
    const response = await getCategories()
    if (response.data.code !== 200) throw new Error(response.data.msg || '接口返回异常')
    categories.value = response.data.data ?? []
  } catch (error) {
    ElMessage.error(describeRequestError(error, '分类加载失败'))
  }
}

/**
 * 用后端下发的 liked/collected 初始化按钮状态。
 *
 * 这两个字段只在登录时返回，匿名访问时为空集合（不点亮）。
 */
const syncInteractionState = (list: Article[]) => {
  likedIds.value = new Set(list.filter((item) => item.liked && item.id).map((item) => item.id as number))
  collectedIds.value = new Set(list.filter((item) => item.collected && item.id).map((item) => item.id as number))
}

/** 互动接口需要登录态，未登录时引导登录后再回来 */
const ensureLogin = () => {
  if (getToken()) return true
  ElMessage.info('登录后才能参与互动')
  router.push({ path: '/userLogin', query: { redirect: route.fullPath } })
  return false
}

const applySearch = () => {
  const value = keywordInput.value.trim()
  router.push({ path: '/layout/articles', query: value ? { keyword: value } : {} })
}

const clearSearch = () => {
  keywordInput.value = ''
  categoryFilter.value = 0
  page.value = 1
  router.push({ path: '/layout/articles' })
}

const selectCategory = (id: number) => {
  categoryFilter.value = id
}

const goPage = (target: number) => {
  page.value = Math.min(Math.max(1, target), totalPages.value)
}

const filterByAuthor = (authorName?: string) => {
  if (!authorName) return
  keywordInput.value = authorName
  router.push({ path: '/layout/articles', query: { keyword: authorName } })
}

const filterByTag = (tag: string) => {
  keywordInput.value = tag
  router.push({ path: '/layout/articles', query: { keyword: tag } })
}

const openArticle = (id?: number) => {
  if (id) router.push(`/article/${id}`)
}

const like = async (article: Article) => {
  if (!article.id || !ensureLogin()) return
  try {
    const res = await toggleLikeApi(article.id)
    if (res.data.code !== 200) throw new Error(res.data.msg || '点赞失败')
    const result = res.data.data
    if (!result) return
    const next = new Set(likedIds.value)
    if (result.liked) next.add(article.id)
    else next.delete(article.id)
    likedIds.value = next
    article.likeCount = result.likeCount
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '点赞失败')
  }
}

const collect = async (article: Article) => {
  if (!article.id || !ensureLogin()) return
  try {
    const res = await toggleCollectApi(article.id)
    if (res.data.code !== 200) throw new Error(res.data.msg || '收藏失败')
    const result = res.data.data
    if (!result) return
    const next = new Set(collectedIds.value)
    if (result.collected) next.add(article.id)
    else next.delete(article.id)
    collectedIds.value = next
    article.collectCount = result.collectCount
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '收藏失败')
  }
}

const goPublish = () => router.push('/layout/articlePublish')
const goMyArticles = () => router.push('/userCenter/articles')

// 切换筛选条件后回到第一页，否则会停在越界或旧关键词的页码上
watch([keyword, categoryFilter], () => {
  page.value = 1
})

// 结果变少导致当前页越界时，拉回最后一页
watch(totalPages, (count) => {
  if (page.value > count) page.value = count
})

// 路由关键词变化时同步输入框（例如从导航栏搜索直接跳过来）
watch(
  keyword,
  (value) => {
    keywordInput.value = value
  },
  { immediate: true },
)

onMounted(() => {
  load()
  loadTags()
  loadCategories()
})
</script>

<style scoped>
/* ---------- 页面骨架：fit 下 flex column，筛选/分页固定、列表内部滚动 ---------- */
.all-articles {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 24px 0 40px;
}

.draft-note {
  flex: none;
  margin: 0;
  color: var(--ink-faint);
  font-size: 13px;
}
.link-button {
  padding: 0;
  border: 0;
  background: none;
  color: var(--cyan);
  font: inherit;
  cursor: pointer;
}
.link-button:hover {
  text-decoration: underline;
}

/* ---------- 玻璃表单控件（原型 .g-input） ---------- */
.g-input {
  width: 100%;
  padding: 12px 16px;
  border-radius: var(--radius-sm);
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(255, 255, 255, 0.13);
  color: var(--ink);
  font-family: var(--font-body);
  font-size: 14px;
  outline: none;
  transition:
    border-color 0.3s,
    box-shadow 0.3s,
    background 0.3s;
}
.g-input::placeholder {
  color: var(--ink-faint);
}
.g-input:focus {
  border-color: rgba(89, 227, 255, 0.5);
  box-shadow: 0 0 0 3px rgba(89, 227, 255, 0.12);
  background: rgba(255, 255, 255, 0.08);
}

/* ---------- 筛选块（原型 .filter-block / .cat-row / .sel-chip / .tag-pill） ---------- */
.filter-block {
  flex: none;
  padding: 22px 24px;
  border-radius: var(--radius-md);
}
.cat-row {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
  align-items: center;
}
.cat-row--tags {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed rgba(255, 255, 255, 0.1);
}
.search-go {
  border: 0;
  padding: 2px;
  background: none;
  font-size: 13px;
  cursor: pointer;
}
.search-input {
  width: min(320px, 100%);
  padding: 9px 16px;
  font-size: 13px;
}
.cat-sep {
  width: 14px;
}
.flex-spacer {
  flex: 1;
}
.row-label {
  margin-right: 4px;
  font-size: 13px;
  color: var(--ink-faint);
}
.row-note {
  font-size: 13px;
  color: var(--ink-faint);
}
.tag-skeleton {
  width: 220px;
}

.sel-chip {
  padding: 7px 15px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink-dim);
  font-family: var(--font-body);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.3s;
}
.sel-chip:hover {
  color: var(--ink);
  background: rgba(255, 255, 255, 0.11);
}
.sel-chip.on {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  border-color: transparent;
  font-weight: 600;
}
.sel-chip small {
  margin-left: 4px;
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 400;
  opacity: 0.65;
}

.count-chip {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-faint);
}

.tag-pill {
  padding: 7px 15px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink-dim);
  font-family: var(--font-body);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.3s;
}
.tag-pill:hover {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  border-color: transparent;
  transform: translateY(-2px);
}
.tag-pill.on {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--violet), var(--magenta));
  border-color: transparent;
}
.tag-pill small {
  margin-left: 4px;
  font-family: var(--font-mono);
  font-size: 10px;
  opacity: 0.65;
}

/* ---------- 卡片列表（原型 .article-list / .article-card） ---------- */
.article-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
  align-content: start;
  grid-auto-rows: min-content;
  padding: 2px 6px 14px 2px;
}

.article-card {
  position: relative;
  padding: 24px 24px 20px;
  border-radius: var(--radius-md);
  cursor: pointer;
  overflow: hidden;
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
  transition: opacity 0.5s;
  background: radial-gradient(420px 200px at var(--mx, 50%) var(--my, 0%), rgba(167, 139, 255, 0.16), transparent 70%);
  pointer-events: none;
}
.article-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lift), inset 0 1px 0 rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.24);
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
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.14em;
  padding: 5px 13px;
  border-radius: 999px;
  background: rgba(89, 227, 255, 0.12);
  color: var(--cyan);
  border: 1px solid rgba(89, 227, 255, 0.3);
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
.card-time {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--ink-faint);
}

.article-card h3 {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  line-height: 1.55;
  margin: 0 0 9px;
  transition: color 0.3s;
}
.article-card:hover h3 {
  color: var(--cyan);
}
.article-card p.excerpt {
  font-size: 13px;
  color: var(--ink-dim);
  margin: 0 0 18px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12.5px;
  color: var(--ink-faint);
}
.mini-avatar {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  flex: none;
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 700;
  color: #0b0d1c;
}
.meta-author {
  padding: 0;
  border: 0;
  background: none;
  color: var(--ink-dim);
  font: inherit;
  cursor: pointer;
  transition: color 0.3s;
}
.meta-author:hover {
  color: var(--cyan);
}
.card-meta .metrics {
  margin-left: auto;
  display: flex;
  gap: 13px;
  font-family: var(--font-mono);
  font-size: 11.5px;
}
.metric-btn {
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font: inherit;
  cursor: pointer;
  transition: color 0.3s;
}
.metric-btn:hover {
  color: var(--ink);
}
.metric-btn.liked {
  color: var(--magenta);
}
.metric-btn.collected {
  color: var(--amber);
}

/* ---------- 加载 / 空 / 错误状态 ---------- */
.skeleton-card {
  min-height: 168px;
  cursor: default;
}
.state-card {
  grid-column: 1 / -1;
  display: grid;
  gap: 10px;
  justify-items: center;
  align-content: center;
  padding: 56px 24px;
  border-radius: var(--radius-lg);
  text-align: center;
}
.state-card h3 {
  margin: 0;
  font-family: var(--font-display);
  font-size: 20px;
}
.state-card p {
  margin: 0;
  color: var(--ink-dim);
  font-size: 13px;
}
.state-card > .el-icon {
  font-size: 34px;
  color: var(--cyan);
}

/* ---------- 原型按钮 ---------- */
.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 24px;
  border-radius: 999px;
  border: none;
  cursor: pointer;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet) 70%, var(--magenta));
  background-size: 160% 100%;
  box-shadow: 0 6px 24px rgba(120, 160, 255, 0.4);
  transition: all 0.35s;
}
.btn-primary:hover {
  background-position: 90% 0;
  transform: translateY(-2px);
  box-shadow: 0 10px 32px rgba(150, 130, 255, 0.55);
}

/* ---------- 分页（原型 .pager） ---------- */
.pager {
  flex: none;
  display: flex;
  gap: 8px;
  justify-content: center;
  margin-top: 6px;
}
.pager button {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink-dim);
  font-family: var(--font-latin);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s;
}
.pager button:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.12);
  color: var(--ink);
}
.pager button.on {
  background: linear-gradient(120deg, var(--cyan), var(--violet));
  color: #0b0d1c;
  border-color: transparent;
  font-weight: 700;
}
.pager button:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

/* ---------- 响应式：窄屏回退为普通滚动 + 少列网格 ---------- */
@media (max-width: 1024px) {
  .article-list {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 700px) {
  .article-list {
    grid-template-columns: minmax(0, 1fr);
  }
  .search-input {
    width: 100%;
  }
}
</style>
