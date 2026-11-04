/**
 * 个人资料与账号接口
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/** 个人资料（对应后端 UserInfoVo） */
export interface UserProfile {
  id?: number | null
  userId?: number | null
  username?: string
  authorName?: string
  email?: string
  avatar?: string
  sex?: number | null
  date?: string | null
  location?: string | null
  phone?: string | null
  socialMedia?: string | null
  introduce?: string | null
}

/** 查询当前登录用户的资料 */
export const getProfile = (): Promise<AxiosResponse<ApiResult<UserProfile>>> => request.get('/userInfo/selectUserInfo')

/** 更新当前登录用户的资料 */
export const updateProfile = (payload: Partial<UserProfile>): Promise<AxiosResponse<ApiResult<UserProfile>>> =>
  request.post('/userInfo/updateUserInfo', payload)

/** 清空当前登录用户的资料 */
export const clearProfile = (): Promise<AxiosResponse<ApiResult<null>>> => request.delete('/userInfo/deleteUserInfo')
