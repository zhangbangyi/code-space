/**
 * 文章状态相关的筛选逻辑
 *
 * 抽成纯函数便于单测：这里承载几条改动风险高的业务约束——
 *   1. 只有"已发布"才算公开，不能把草稿暴露给访客
 *   2. 关键词需要同时匹配标题、摘要、作者与标签
 *   3. 状态中文名映射到标签样式，避免各页面各写一套 switch
 */
import type { Article, ArticleStatus } from '@/api/article'

/** 公开状态（与后端 StatusEnum 的 @JsonValue 序列化结果一致） */
const PUBLISHED: Article['status'] = '已发布'
const DRAFT: Article['status'] = '草稿'

/** 创作中心的状态筛选档位 */
export type ArticleStatusFilter = 'all' | 'draft' | 'published'

export const isPublished = (article: Article): boolean => article.status === PUBLISHED
export const isDraft = (article: Article): boolean => article.status === DRAFT

/** 按状态档位筛选个人文章列表 */
export const filterByStatus = (articles: Article[], filter: ArticleStatusFilter = 'all'): Article[] => {
  if (filter === 'published') return articles.filter(isPublished)
  if (filter === 'draft') return articles.filter(isDraft)
  return articles
}

/** 状态中文名 → Element Plus 标签样式 */
export const statusTagType = (status?: ArticleStatus): 'success' | 'warning' | 'danger' | 'info' => {
  if (status === PUBLISHED) return 'success'
  if (status === DRAFT) return 'warning'
  if (status === '已删除') return 'danger'
  return 'info'
}

/** 关键词是否命中该文章（大小写不敏感，覆盖标题/摘要/作者/标签） */
export const matchesKeyword = (article: Article, keyword: string): boolean => {
  const kw = keyword.trim().toLowerCase()
  if (!kw) return true
  const haystack = [article.title, article.summary, article.authorName, ...(article.tags ?? [])]
    .filter(Boolean)
    .join(' ')
    .toLowerCase()
  return haystack.includes(kw)
}

/** 全部文章页的可见列表：先过滤非公开，再按关键词筛选 */
export const selectVisibleArticles = (articles: Article[], keyword = ''): Article[] =>
  articles.filter((article) => isPublished(article) && matchesKeyword(article, keyword))

/**
 * 当前用户自己的未公开文章数量
 *
 * 用于在"全部文章"页给出提示，而不是静默丢弃——否则作者会以为文章丢了。
 */
export const countOwnUnpublished = (articles: Article[], currentUserId?: number | null): number => {
  if (!currentUserId) return 0
  return articles.filter((article) => !isPublished(article) && article.userId === currentUserId).length
}
