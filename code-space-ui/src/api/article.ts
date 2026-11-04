/**
 * 文章接口
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/**
 * 文章状态
 *
 * 后端 StatusEnum 用 @JsonValue 标注在 name 上，因此接口出参是**中文字符串**而非数字码。
 * 注意 /article/selectArticle 不过滤状态，会连他人草稿一起返回。
 */
export type ArticleStatus = '草稿' | '已发布' | '已删除' | '未审核' | '已审核'

/** 文章（对应后端 ArticleVo） */
export interface Article {
  id?: number
  title?: string
  /** 仅详情与个人列表返回；公开列表不下发正文 */
  content?: string
  summary?: string
  coverImage?: string
  authorName?: string
  userId?: number
  categoryId?: number
  status?: ArticleStatus
  viewCount?: number
  likeCount?: number
  collectCount?: number
  /**
   * 当前登录用户的互动状态（仅登录时后端才下发，匿名为 undefined）
   *
   * 用于进页面即点亮已点赞/已收藏的按钮，不需要前端自己推断。
   */
  liked?: boolean
  collected?: boolean
  createdAt?: string
  updatedAt?: string
  tags?: string[]
}

/** 发布 / 更新文章的入参；tagNames 由后端同步到标签关联表 */
export interface ArticlePayload {
  title: string
  summary?: string
  content: string
  categoryId?: number
  /** 入参仍按数字码传（后端 @EnumValue 取 code）：0 = 草稿，1 = 已发布 */
  status?: ArticleStatusInput
  tagNames?: string[]
}

/** 提交给后端的状态码（后端 Article.status 用 @EnumValue 取 code） */
export type ArticleStatusInput = 0 | 1 | 2 | 3 | 4

/**
 * 更新文章的入参
 *
 * 注意 status 与 Article.status 不同：出参是中文名（@JsonValue），
 * 入参必须是数字码（@EnumValue），两者不能混用。
 */
export interface ArticleUpdatePayload extends Omit<Partial<Article>, 'status'> {
  id: number
  status?: ArticleStatusInput
}

/** 文章列表（公开） */
export const getArticleList = (): Promise<AxiosResponse<ApiResult<Article[]>>> => request.get('/article/selectArticle')

/**
 * 本周精选：近 7 天互动热度榜第一名（后端按 view + like*3 + collect*5 排序）
 *
 * 公开接口，服务端带缓存，因此不会下发 liked/collected。
 */
export const getWeeklyFeatured = (limit = 1): Promise<AxiosResponse<ApiResult<Article[]>>> =>
  request.get('/article/weeklyFeatured', { params: { limit } })

/** 推荐阅读：全站互动热度榜 */
export const getHotArticles = (limit = 3): Promise<AxiosResponse<ApiResult<Article[]>>> =>
  request.get('/article/hotArticles', { params: { limit } })

/** 文章详情（公开） */
export const getArticleDetail = (articleId: string | number): Promise<AxiosResponse<ApiResult<Article>>> =>
  request.get(`/article/selectContent/${articleId}`)

/** 当前登录用户的文章（仅已发布，供概览统计） */
export const getPersonalArticles = (): Promise<AxiosResponse<ApiResult<Article[]>>> =>
  request.get('/article/getPersonalArticle')

/** 当前登录用户的全部文章（含草稿），供创作中心管理 */
export const getAllPersonalArticles = (): Promise<AxiosResponse<ApiResult<Article[]>>> =>
  request.get('/article/getAllPersonalArticle')

/** 发布文章 */
export const publishArticle = (payload: ArticlePayload): Promise<AxiosResponse<ApiResult<null>>> =>
  request.post('/article/addArticle', payload)

/** 更新文章（状态流转、局部字段更新） */
export const updateArticle = (payload: ArticleUpdatePayload): Promise<AxiosResponse<ApiResult<number>>> =>
  request.put('/article/updateArticle', payload)

/** 删除文章 */
export const deleteArticles = (ids: number[]): Promise<AxiosResponse<ApiResult<null>>> =>
  request.delete('/article', { data: ids })

/** 点赞 / 取消点赞：后端返回操作后的真实状态与总数 */
export interface LikeResult {
  liked: boolean
  likeCount: number
}

export const toggleLike = (articleId: number): Promise<AxiosResponse<ApiResult<LikeResult>>> =>
  request.post('/likes/toggle', null, { params: { articleId } })
