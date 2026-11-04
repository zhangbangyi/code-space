/**
 * 认证相关接口
 *
 * token 的持久化与刷新由 utils/request 统一负责，这里只暴露业务动作。
 */
import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult, LoginPayload, RegisterPayload } from '@/types/api'

/** 登录，返回 token 字符串 */
export const login = (payload: LoginPayload): Promise<AxiosResponse<ApiResult<string>>> =>
  request.post('/user/login', payload)

/** 注册 */
export const register = (payload: RegisterPayload): Promise<AxiosResponse<ApiResult<null>>> =>
  request.post('/user/register', payload)

/**
 * 换取长期令牌
 *
 * 后端契约：body 为纯文本 token，Content-Type 必须是 text/plain；
 * 且解析失败时返回的是业务码 1401（HTTP 仍为 200），不是 401。
 */
export const refreshToken = (token: string): Promise<AxiosResponse<ApiResult<string>>> =>
  request.post('/user/refresh', token, {
    headers: { 'Content-Type': 'text/plain;charset=UTF-8' },
  })
