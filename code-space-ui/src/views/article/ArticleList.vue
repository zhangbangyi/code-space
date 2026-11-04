<template>
  <main class="all-articles page-container">
    <!-- 按作者筛选时的上下文提示 -->
    <div v-if="authorFilter" class="filter-bar glass">
      <span
        >正在查看 <strong>{{ authorFilter }}</strong> 的文章（{{ filtered.length }} 篇）</span
      >
      <el-button link type="primary" @click="clearSearch">查看全部</el-button>
    </div>

    <p v-if="hiddenOwnCount > 0" class="draft-note">
      另有 {{ hiddenOwnCount }} 篇你的草稿未在此显示，可在
      <button type="button" class="link-button" @click="goMyArticles">创作中心</button> 查看。
    </p>

    <div class="archive-layout">
      <aside class="archive-side">
        <div class="side-card">
          <el-input
            v-model="keywordInput"
            placeholder="搜索文章..."
            clearable
            class="search-input"
            @keyup.enter="applySearch"
          >
            <template #prefix
              ><el-icon><Search /></el-icon
            ></template>
          </el-input>
          <div class="search-actions">
            <el-button type="primary" @click="applySearch">搜索</el-button>
            <el-button v-if="hasFilter" @click="clearSearch">清空</el-button>
          </div>
        </div>

        <div class="side-card">
          <h3 class="side-title">分类</h3>
          <div class="cat-list">
            <button
              v-for="option in categoryOptions"
              :key="option.id"
              type="button"
              class="cat-item"
              :class="{ 'is-active': categoryFilter === option.id }"
              @click="selectCategory(option.id)"
            >
              <span>{{ option.name }}</span>
              <span class="cat-count">{{ option.count }}</span>
            </button>
          </div>
        </div>

        <div class="side-card">
          <h3 class="side-title">热门标签</h3>
          <div v-if="tagsLoading" class="tag-cloud">
            <el-skeleton :rows="2" animated />
          </div>
          <p v-else-if="tagsError" class="tag-empty">
            标签加载失败，
            <button type="button" class="link-button" @click="loadTags">重试</button>
          </p>
          <div v-else-if="hotTags.length" class="tag-cloud">
            <button v-for="tag in hotTags" :key="tag.id" type="button" class="tag-pill" @click="filterByTag(tag.name)">
              {{ tag.name }}
            </button>
          </div>
          <p v-else class="tag-empty">暂无标签</p>
        </div>
      </aside>

      <section class="archive-main">
        <div v-if="loading" class="loading-list">
          <el-skeleton v-for="item in 4" :key="item" :rows="4" animated />
        </div>

        <div v-else-if="errorMessage" class="state-card glass">
          <el-icon><WarningFilled /></el-icon>
          <h3>文章加载失败</h3>
          <p>{{ errorMessage }}</p>
          <el-button type="primary" @click="load">重新加载</el-button>
        </div>

        <template v-else>
          <div class="archive-toolbar">
            <p class="toolbar-count">共 {{ filtered.length }} 篇文章</p>
            <div class="view-toggle">
              <button
                type="button"
                class="view-btn"
                :class="{ 'is-active': viewMode === 'grid' }"
                title="网格视图"
                @click="viewMode = 'grid'"
              >
                <el-icon><Grid /></el-icon>
              </button>
              <button
                type="button"
                class="view-btn"
                :class="{ 'is-active': viewMode === 'list' }"
                title="列表视图"
                @click="viewMode = 'list'"
              >
                <el-icon><List /></el-icon>
              </button>
            </div>
          </div>

          <div v-if="filtered.length === 0" class="state-card glass">
            <el-icon><Document /></el-icon>
            <h3>{{ keyword ? '没有找到相关文章' : '还没有公开文章' }}</h3>
            <p>{{ keyword ? '换一个关键词或作者试试。' : '成为第一个分享经验的人吧。' }}</p>
            <el-button v-if="hasFilter" type="primary" @click="clearSearch">清除筛选</el-button>
            <el-button v-else type="primary" @click="goPublish">开始创作</el-button>
          </div>

          <template v-else>
            <div class="card-grid" :class="`card-grid--${viewMode}`">
              <article
                v-for="(article, index) in pagedArticles"
                :key="article.id || index"
                class="article-card glass"
                @click="openArticle(article.id)"
              >
                <div class="article-media" :class="`tone-${((page - 1) * PAGE_SIZE + index) % 4}`">
                  <img v-if="article.coverImage" :src="article.coverImage" :alt="article.title" />
                  <el-icon v-else
                    ><component :is="mediaIcons[((page - 1) * PAGE_SIZE + index) % mediaIcons.length]"
                  /></el-icon>
                </div>

                <div class="article-body">
                  <div class="article-topline">
                    <button type="button" class="article-author" @click.stop="filterByAuthor(article.authorName)">
                      <el-icon><User /></el-icon>{{ article.authorName || '匿名作者' }}
                    </button>
                    <span class="article-category">{{ categoryName(article.categoryId) }}</span>
                    <time>{{ formatDate(article.createdAt) }}</time>
                  </div>

                  <h2 class="article-title">{{ article.title || '未命名文章' }}</h2>
                  <p class="article-summary">
                    {{ article.summary || '作者还没有填写摘要，点击查看完整内容。' }}
                  </p>

                  <div v-if="article.tags?.length" class="article-tags">
                    <button v-for="tag in article.tags" :key="tag" type="button" @click.stop="filterByTag(tag)">
                      #{{ tag }}
                    </button>
                  </div>

                  <div class="article-footer">
                    <span class="metric"
                      ><el-icon><View /></el-icon>{{ article.viewCount || 0 }}</span
                    >
                    <button
                      class="like-button"
                      :class="{ liked: likedIds.has(article.id) }"
                      type="button"
                      title="点赞"
                      @click.stop="like(article)"
                    >
                      <el-icon><StarFilled /></el-icon>{{ article.likeCount || 0 }}
                    </button>
                    <button
                      class="collect-button"
                      :class="{ collected: collectedIds.has(article.id) }"
                      type="button"
                      title="收藏"
                      @click.stop="collect(article)"
                    >
                      <el-icon><Collection /></el-icon>{{ article.collectCount || 0 }}
                    </button>
                    <span class="metric"
                      ><el-icon><ChatDotRound /></el-icon>查看讨论</span
                    >
                  </div>
                </div>
              </article>
            </div>

            <nav v-if="totalPages > 1" class="pager" aria-label="分页">
              <button type="button" class="pager-btn" :disabled="page <= 1" title="上一页" @click="goPage(page - 1)">
                <el-icon><ArrowLeft /></el-icon>
              </button>
              <template v-for="(slot, index) in pageSlots">
                <span v-if="slot === 'gap'" :key="`gap-${index}`" class="pager-gap">…</span>
                <button
                  v-else
                  :key="`num-${slot}`"
                  type="button"
                  class="pager-num"
                  :class="{ 'is-active': page === slot }"
                  @click="goPage(slot)"
                >
                  {{ slot }}
                </button>
              </template>
              <button
                type="button"
                class="pager-btn"
                :disabled="page >= totalPages"
                title="下一页"
                @click="goPage(page + 1)"
              >
                <el-icon><ArrowRight /></el-icon>
              </button>
            </nav>
          </template>
        </template>
      </section>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft,
  ArrowRight,
  ChatDotRound,
  Collection,
  Document,
  Grid,
  List,
  Monitor,
  MostlyCloudy,
  Search,
  StarFilled,
  User,
  View,
  WarningFilled,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getArticleList, toggleLike as toggleLikeApi, type Article } from '@/api/article'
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
const hotTags = ref<Tag[]>([])
const tagsLoading = ref(true)
const tagsError = ref('')
/** 0 表示"全部分类" */
const categoryFilter = ref(0)
const viewMode = ref<'grid' | 'list'>('grid')
const page = ref(1)

const mediaIcons = [Document, Monitor, MostlyCloudy]

const categories: Record<number, string> = {
  1: '前端工程',
  2: 'Python',
  3: 'UI 设计',
  4: '后端工程',
  5: '云开发',
  6: '其他',
}
const categoryName = (id?: number) => (id ? categories[id] || '技术笔记' : '技术笔记')
const formatDate = (value?: string) =>
  value
    ? new Date(value).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
    : '最近更新'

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

/** 侧栏分类档位：全部 + 每个分类在当前结果集内的真实篇数 */
const categoryOptions = computed(() => {
  const options = [{ id: 0, name: '全部', count: baseList.value.length }]
  for (const [id, name] of Object.entries(categories)) {
    const categoryId = Number(id)
    options.push({ id: categoryId, name, count: baseList.value.filter((a) => a.categoryId === categoryId).length })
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

/** 侧栏热门标签：加载失败只降级成一行提示，不影响文章列表 */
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
})
</script>

<style scoped>
.all-articles {
  padding: 24px 0 48px;
}

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
  padding: 12px 18px;
  border-radius: var(--radius-md);
  font-size: 13px;
}
.draft-note {
  margin: 0 0 16px;
  color: var(--muted);
  font-size: 13px;
}
.link-button {
  padding: 0;
  border: 0;
  color: var(--brand);
  background: transparent;
  font: inherit;
  cursor: pointer;
}
.link-button:hover {
  text-decoration: underline;
}

/* ---------- 侧栏 + 主区 ---------- */
.archive-layout {
  display: grid;
  grid-template-columns: 256px minmax(0, 1fr);
  gap: 32px;
  align-items: start;
}
.archive-side {
  position: sticky;
  top: calc(var(--header-offset) + 20px);
  display: grid;
  gap: 20px;
}
.side-card {
  display: grid;
  gap: 14px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  box-shadow: var(--shadow-static);
}
.side-title {
  margin: 0;
  font: 600 17px/1.3 var(--font-display);
}
.search-input {
  width: 100%;
}
.search-actions {
  display: flex;
  gap: 10px;
}

.cat-list {
  display: grid;
  gap: 6px;
}
.cat-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 12px;
  border: 0;
  border-radius: var(--radius-md);
  color: var(--muted);
  background: transparent;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s;
}
.cat-item:hover {
  color: var(--ink);
  background: var(--soft);
}
.cat-item.is-active {
  color: var(--brand-700);
  background: var(--brand-50);
  font-weight: 600;
}
.cat-count {
  font-size: 12px;
  opacity: 0.8;
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.tag-pill {
  padding: 5px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--muted);
  background: transparent;
  font-size: 12px;
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s,
    border-color 0.2s;
}
.tag-pill:hover {
  color: var(--brand);
  border-color: var(--brand-pale);
  background: var(--brand-soft);
}
.tag-empty {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}

/* ---------- 主区 ---------- */
.archive-main {
  min-width: 0;
}
.loading-list {
  display: grid;
  gap: 20px;
}
.state-card {
  display: grid;
  gap: 10px;
  justify-items: center;
  padding: 64px 24px;
  border-radius: var(--radius-lg);
  text-align: center;
}
.state-card h3 {
  margin: 0;
  font: 600 20px var(--font-display);
}
.state-card p {
  margin: 0;
  color: var(--muted);
}
.state-card > .el-icon {
  font-size: 34px;
  color: var(--brand);
}

.archive-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}
.toolbar-count {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}
.view-toggle {
  display: flex;
  gap: 6px;
}
.view-btn {
  display: inline-grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border: 1px solid transparent;
  border-radius: var(--radius-md);
  color: var(--muted);
  background: transparent;
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s;
}
.view-btn:hover {
  background: var(--soft);
}
.view-btn.is-active {
  color: var(--brand-700);
  border-color: var(--brand-pale);
  background: var(--brand-50);
}

.card-grid {
  display: grid;
  gap: 24px;
}
.card-grid--grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}
.card-grid--list {
  grid-template-columns: minmax(0, 1fr);
}

.article-card {
  display: flex;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  box-shadow: var(--shadow-static);
  cursor: pointer;
  transition:
    transform 0.25s,
    box-shadow 0.25s;
}
.article-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-float);
}
.card-grid--grid .article-card {
  flex-direction: column;
}
.card-grid--list .article-card {
  gap: 20px;
  padding: 16px;
}

.article-media {
  display: grid;
  flex: 0 0 auto;
  place-items: center;
  overflow: hidden;
  color: var(--brand-dark);
  background: var(--brand-pale);
}
.card-grid--grid .article-media {
  width: 100%;
  aspect-ratio: 16 / 10;
}
.card-grid--list .article-media {
  min-width: 200px;
  border-radius: 10px;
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
}
.card-grid--grid .article-body {
  padding: 20px;
}

.article-topline {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.article-author {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 10px;
  border: 0;
  border-radius: 999px;
  color: var(--brand-700);
  background: var(--brand-tint);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
.article-author:hover {
  background: var(--brand-tint-strong);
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

.article-title {
  margin: 12px 0 8px;
  font: 600 clamp(19px, 2.2vw, 24px) / 1.3 var(--font-display);
}
.article-summary {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  color: var(--muted);
  font-size: 15px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.article-tags button {
  padding: 3px 10px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--muted);
  background: transparent;
  font-size: 12px;
  cursor: pointer;
}
.article-tags button:hover {
  color: var(--brand);
  border-color: var(--brand-pale);
  background: var(--brand-soft);
}

.article-footer {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: auto;
  padding-top: 16px;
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
.collect-button:hover,
.like-button.liked,
.collect-button.collected {
  color: var(--brand);
}

/* ---------- 分页 ---------- */
.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 40px;
}
.pager-btn,
.pager-num {
  display: inline-grid;
  width: 36px;
  height: 36px;
  place-items: center;
  border: 0;
  border-radius: var(--radius-md);
  color: var(--ink);
  background: transparent;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition:
    color 0.2s,
    background 0.2s;
}
.pager-btn:hover:not(:disabled),
.pager-num:hover:not(.is-active) {
  background: var(--soft);
}
.pager-btn:disabled {
  color: var(--muted);
  opacity: 0.4;
  cursor: not-allowed;
}
.pager-num.is-active {
  color: var(--surface);
  background: var(--brand);
}
.pager-gap {
  color: var(--muted);
  font-size: 14px;
}

@media (max-width: 1024px) {
  .archive-layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .archive-side {
    position: static;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 760px) {
  .archive-side {
    grid-template-columns: minmax(0, 1fr);
  }
  .card-grid--grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 640px) {
  .card-grid--list .article-card {
    flex-direction: column;
  }
  .card-grid--list .article-media {
    width: 100%;
    min-width: 0;
    aspect-ratio: 16 / 10;
  }
}
</style>
