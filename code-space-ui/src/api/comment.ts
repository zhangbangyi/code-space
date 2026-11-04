/**
 * 评论接口
 */

import { request } from '@/utils/request'
import type { Comment } from '@/components/comment/types'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/** 发表评论 / 回复的入参 */
export interface CommentPayload {
  content: string
  userId?: number | null
  articleId?: string | number
  parentId?: number | null
}

/** 某篇文章的评论列表（公开） */
export const getComments = (articleId: string | number): Promise<AxiosResponse<ApiResult<Comment[]>>> =>
  request.get('/comment/selectComment', { params: { id: articleId } })

/** 发表评论或回复 */
export const addComment = (payload: CommentPayload): Promise<AxiosResponse<ApiResult<unknown>>> =>
  request.post('/comment/insertComment', payload)
