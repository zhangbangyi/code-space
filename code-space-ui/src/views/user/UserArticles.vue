<template>
  <div class="user-articles">
    <div class="panel-head">
      <h2>我的文章</h2>
      <p class="p-sub">共 {{ articles.length }} 篇 · 已发布 {{ publishedCount }} · 草稿 {{ draftCount }}</p>
    </div>

    <div class="panel-toolbar">
      <el-radio-group v-model="statusFilter" size="small" class="status-filter">
        <el-radio-button value="all">全部 ({{ articles.length }})</el-radio-button>
        <el-radio-button value="published">已发布 ({{ publishedCount }})</el-radio-button>
        <el-radio-button value="draft">草稿 ({{ draftCount }})</el-radio-button>
      </el-radio-group>
      <el-button type="primary" size="small" @click="goToPublish">
        <el-icon><Plus /></el-icon>
        写新文章
      </el-button>
    </div>

    <!-- 只有首次加载才用骨架屏：切换筛选是本地过滤，再闪骨架会让页面塌一下 -->
    <div v-if="initialLoading" class="loading-container">
      <el-skeleton :rows="5" animated />
    </div>

    <template v-else>
      <div v-if="visibleArticles.length" class="articles-list">
        <div v-for="article in visibleArticles" :key="article.id" class="tl-card article-card">
          <div class="tl-head">
            <span class="badge" :class="badgeClass(article.status)">{{ article.status || '未知' }}</span>
            <b class="article-title" @click="viewArticle(article.id)">{{ article.title || '未命名文章' }}</b>
            <time>{{ formatDate(article.updatedAt) }}</time>
          </div>
          <p class="article-summary" @click="viewArticle(article.id)">{{ article.summary || '（未填写摘要）' }}</p>
          <div class="tl-metrics">
            <span>◈ {{ article.viewCount || 0 }} 阅读</span>
            <span v-if="article.likeCount">♡ {{ article.likeCount }}</span>
            <span>☆ {{ article.collectCount || 0 }}</span>
            <span class="tl-actions">
              <el-button v-if="isDraft(article)" link type="primary" size="small" @click="publish(article)">
                发布
              </el-button>
              <el-button v-if="isPublished(article)" link size="small" @click="unpublish(article)">
                撤回发布
              </el-button>
              <el-button link type="danger" size="small" @click="remove(article)">删除</el-button>
            </span>
          </div>
        </div>
      </div>

      <el-empty v-else :description="emptyDescription">
        <el-button v-if="statusFilter === 'draft'" type="primary" @click="goToPublish">去写草稿</el-button>
        <el-button v-else type="primary" @click="goToPublish">去发布文章</el-button>
      </el-empty>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  getAllPersonalArticles,
  deleteArticles,
  updateArticle,
  type Article,
  type ArticleStatusInput,
} from '@/api/article'
import { filterByStatus, isDraft, isPublished, type ArticleStatusFilter } from '@/utils/articleFilter'

const router = useRouter()
const articles = ref<Article[]>([])
/** 首次加载标记：只有它才渲染骨架屏，切换筛选不再闪骨架 */
const initialLoading = ref(true)
const statusFilter = ref<ArticleStatusFilter>('all')
const acting = ref(false)

const publishedCount = computed(() => filterByStatus(articles.value, 'published').length)
const draftCount = computed(() => filterByStatus(articles.value, 'draft').length)
const visibleArticles = computed(() => filterByStatus(articles.value, statusFilter.value))
const emptyDescription = computed(() => {
  if (statusFilter.value === 'draft') return '还没有草稿'
  if (statusFilter.value === 'published') return '还没有已发布的文章'
  return '还没有文章'
})

/** 拉取本人全部文章（含草稿） */
const fetchArticles = async () => {
  try {
    const response = await getAllPersonalArticles()
    if (response.data.code === 200) {
      articles.value = response.data.data || []
    } else {
      ElMessage.error(response.data.msg || '获取文章列表失败')
    }
  } catch (error) {
    ElMessage.error('获取文章列表失败：' + (error?.message || '网络异常'))
  } finally {
    initialLoading.value = false
  }
}

/** 显示状态（后端 @JsonValue 序列化为中文名） */
const STATUS_LABEL: Record<ArticleStatusInput, Article['status']> = {
  0: '草稿',
  1: '已发布',
  2: '已删除',
  3: '未审核',
  4: '已审核',
}

/** 状态徽标（对应原型 .badge.ok / .badge.draft / .badge.del） */
const badgeClass = (status?: string) => {
  switch (status) {
    case '已发布':
    case '已审核':
      return 'ok'
    case '草稿':
      return 'draft'
    case '已删除':
      return 'del'
    default:
      return 'plain'
  }
}

/** 更新状态并就地刷新该条，避免整页重新加载 */
const changeStatus = async (article: Article, status: ArticleStatusInput, successText: string) => {
  if (acting.value) return
  acting.value = true
  try {
    const response = await updateArticle({ id: article.id, status })
    if (response.data.code !== 200) throw new Error(response.data.msg || '操作失败')
    article.status = STATUS_LABEL[status]
    ElMessage.success(successText)
  } catch (error) {
    ElMessage.error((error as Error)?.message || '操作失败')
  } finally {
    acting.value = false
  }
}

const publish = async (article: Article) => {
  try {
    await ElMessageBox.confirm(`发布后《${article.title}》将对所有访客可见，确定发布吗？`, '发布文章', {
      type: 'info',
      confirmButtonText: '发布',
    })
  } catch {
    return
  }
  await changeStatus(article, 1, '已发布')
}

const unpublish = async (article: Article) => {
  try {
    await ElMessageBox.confirm(`撤回后《${article.title}》将回到草稿状态，访客不再可见。`, '撤回发布', {
      type: 'warning',
      confirmButtonText: '撤回',
    })
  } catch {
    return
  }
  await changeStatus(article, 0, '已撤回为草稿')
}

const remove = async (article: Article) => {
  try {
    await ElMessageBox.confirm(`确定删除《${article.title}》吗？该操作不可撤销。`, '删除文章', {
      type: 'warning',
      confirmButtonText: '删除',
      confirmButtonClass: 'el-button--danger',
    })
  } catch {
    return
  }
  try {
    const response = await deleteArticles([article.id as number])
    if (response.data.code !== 200) throw new Error(response.data.msg || '删除失败')
    articles.value = articles.value.filter((item) => item.id !== article.id)
    ElMessage.success('已删除')
  } catch (error) {
    ElMessage.error((error as Error)?.message || '删除失败')
  }
}

const goToPublish = () => router.push('/layout/articlePublish')
const viewArticle = (articleId?: number) => {
  if (articleId) router.push(`/article/${articleId}`)
}

const formatDate = (dateString?: string) => {
  if (!dateString) return '—'
  return new Date(dateString).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
}

onMounted(fetchArticles)
</script>

<style scoped>
.user-articles {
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
  margin: 0 0 18px;
  font-size: 13px;
  color: var(--ink-faint);
}

.panel-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.loading-container {
  flex: 1;
}

.badge {
  font-size: 11px;
  padding: 4px 11px;
  border-radius: 999px;
  font-weight: 600;
  flex: none;
}
.badge.ok {
  background: rgba(125, 255, 196, 0.14);
  color: var(--mint);
  border: 1px solid rgba(125, 255, 196, 0.3);
}
.badge.draft {
  background: rgba(255, 196, 107, 0.14);
  color: var(--amber);
  border: 1px solid rgba(255, 196, 107, 0.3);
}
.badge.del {
  background: rgba(255, 138, 138, 0.12);
  color: var(--danger, #ff8a8a);
  border: 1px solid rgba(255, 138, 138, 0.35);
}
.badge.plain {
  background: rgba(255, 255, 255, 0.08);
  color: var(--ink-dim);
  border: 1px solid var(--glass-border);
}

/*
 * 列表自身滚动（配合 panel-card 锁定的内容区高度），
 * 让"我的文章"标题与筛选按钮始终固定在卡片顶部。
 */
.articles-list {
  /*
   * 纵向 flex + 子项禁止收缩：列表在固定高度滚动容器里（见 UserCenter），
   * 若用 grid（原实现），auto 行会被均分容器高度把卡片压扁；
   * flex 子项默认也会按比例压缩，所以显式 flex-shrink: 0，
   * 让内容保持自然高度、超出部分交给 overflow-y 滚动。
   */
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding-bottom: 4px;
}

.articles-list > * {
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
.article-title {
  cursor: pointer;
  overflow-wrap: anywhere;
}
.article-title:hover {
  color: var(--cyan);
}
.article-summary {
  font-size: 13px;
  color: var(--ink-dim);
  margin: 0 0 10px;
  line-height: 1.7;
  cursor: pointer;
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

@media (max-width: 640px) {
  .tl-head time {
    margin-left: 0;
    width: 100%;
  }
  .tl-actions {
    width: 100%;
    margin-left: 0;
    justify-content: flex-end;
  }
}
</style>
