/**
 * 标签接口
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/** 标签（对应后端 TagVo） */
export interface Tag {
  id: number
  name: string
  articleCount: number
}

/** 热门标签（按已发布文章数倒序，公开） */
export const getHotTags = (limit = 12): Promise<AxiosResponse<ApiResult<Tag[]>>> =>
  request.get('/tag/hot', { params: { limit } })

/** 全部标签（公开） */
export const getAllTags = (): Promise<AxiosResponse<ApiResult<Tag[]>>> => request.get('/tag/list')
