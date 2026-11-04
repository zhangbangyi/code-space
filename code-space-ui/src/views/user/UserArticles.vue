<template>
  <div class="user-articles">
    <div class="articles-header">
      <div class="header-title">
        <h3>我的文章</h3>
        <p class="header-summary">共 {{ articles.length }} 篇 · 已发布 {{ publishedCount }} · 草稿 {{ draftCount }}</p>
      </div>
      <el-button type="primary" size="small" @click="goToPublish">
        <el-icon><Plus /></el-icon>
        写新文章
      </el-button>
    </div>

    <el-radio-group v-model="statusFilter" size="small" class="status-filter">
      <el-radio-button value="all">全部 ({{ articles.length }})</el-radio-button>
      <el-radio-button value="published">已发布 ({{ publishedCount }})</el-radio-button>
      <el-radio-button value="draft">草稿 ({{ draftCount }})</el-radio-button>
    </el-radio-group>

    <!-- 只有首次加载才用骨架屏：切换筛选是本地过滤，再闪骨架会让页面塌一下 -->
    <div v-if="initialLoading" class="loading-container">
      <el-skeleton :rows="5" animated />
    </div>

    <template v-else>
      <div v-if="visibleArticles.length" class="articles-list">
        <el-card v-for="article in visibleArticles" :key="article.id" class="article-card">
          <template #header>
            <div class="article-header">
              <h4 class="article-title" @click="viewArticle(article.id)">{{ article.title || '未命名文章' }}</h4>
              <div class="article-actions">
                <el-tag size="small" :type="statusTagType(article.status)">{{ article.status || '未知' }}</el-tag>

                <el-button v-if="isDraft(article)" link type="primary" size="small" @click="publish(article)">
                  发布
                </el-button>
                <el-button v-if="isPublished(article)" link size="small" @click="unpublish(article)">
                  撤回发布
                </el-button>
                <el-button link type="danger" size="small" @click="remove(article)">删除</el-button>
              </div>
            </div>
          </template>

          <div class="article-content" @click="viewArticle(article.id)">
            <p class="article-summary">{{ article.summary || '（未填写摘要）' }}</p>
            <div class="article-meta">
              <span class="meta-item"
                ><el-icon><Calendar /></el-icon>{{ formatDate(article.updatedAt) }}</span
              >
              <span class="meta-item"
                ><el-icon><View /></el-icon>{{ article.viewCount || 0 }}</span
              >
              <span v-if="article.likeCount" class="meta-item">
                <el-icon><Star /></el-icon>{{ article.likeCount }}
              </span>
              <span class="meta-item">
                <el-icon><Collection /></el-icon>{{ article.collectCount || 0 }}
              </span>
            </div>
          </div>
        </el-card>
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
import { Calendar, Collection, Plus, Star, View } from '@element-plus/icons-vue'
import {
  getAllPersonalArticles,
  deleteArticles,
  updateArticle,
  type Article,
  type ArticleStatusInput,
} from '@/api/article'
import { filterByStatus, isDraft, isPublished, statusTagType, type ArticleStatusFilter } from '@/utils/articleFilter'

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

.articles-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.header-title h3 {
  margin: 0;
  font: 600 20px var(--font-display);
  color: var(--ink);
}

.header-summary {
  margin: 6px 0 0;
  color: var(--muted);
  font-size: 13px;
}

.status-filter {
  margin-bottom: 18px;
}

.loading-container {
  flex: 1;
}

/*
 * 列表自身滚动（配合 UserCenter 锁定的内容区高度），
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

.article-card {
  transition: box-shadow 0.25s ease;
}

.article-card:hover {
  box-shadow: var(--shadow-float);
}

.article-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.article-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--ink);
  cursor: pointer;
}

.article-title:hover {
  color: var(--brand);
}

.article-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.article-content {
  cursor: pointer;
}

.article-summary {
  margin: 0 0 12px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.6;
}

.article-meta {
  display: flex;
  gap: 16px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--muted);
}

:deep(.el-empty) {
  padding: 40px 0;
}

:deep(.el-card__header) {
  padding: 12px 20px;
}

:deep(.el-card__body) {
  padding: 16px 20px;
}

@media (max-width: 640px) {
  .articles-header {
    flex-direction: column;
  }
  .article-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
