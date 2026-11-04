/**
 * 文章收藏接口
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'
import type { Article } from '@/api/article'

/**
 * 收藏 / 取消收藏后后端返回的真实状态
 *
 * 计数以数据库为准，前端直接用返回值渲染，不做 ±1 推算。
 */
export interface CollectResult {
  collected: boolean
  collectCount: number
}

/** 收藏 / 取消收藏（同一篇文章按当前状态取反） */
export const toggleCollect = (articleId: number): Promise<AxiosResponse<ApiResult<CollectResult>>> =>
  request.post('/collection/toggle', null, { params: { articleId } })

/** 取消收藏（未收藏时幂等返回） */
export const cancelCollect = (articleId: number): Promise<AxiosResponse<ApiResult<CollectResult>>> =>
  request.delete('/collection', { params: { articleId } })

/** 当前登录用户的收藏列表（按收藏时间倒序，仅已发布文章） */
export const getMyCollections = (): Promise<AxiosResponse<ApiResult<Article[]>>> =>
  request.get('/collection/selectMyCollection')
