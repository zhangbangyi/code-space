/**
 * 文件上传接口
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/**
 * 上传图片，返回图片可访问 URL
 *
 * 注意：显式声明 multipart/form-data，boundary 由 axios 自动补齐。
 */
export const uploadImage = (file: File): Promise<AxiosResponse<ApiResult<string>>> => {
  const body = new FormData()
  body.append('file', file)
  return request.post('/upload/uploadFileImg', body, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
