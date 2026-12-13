import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

export interface Category {
  id: number
  name: string
  description?: string
  articleCount: number
}

export const getCategories = (): Promise<AxiosResponse<ApiResult<Category[]>>> => request.get('/category/list')
