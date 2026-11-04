import { beforeEach, describe, expect, it } from 'vitest'
import type { InternalAxiosRequestConfig } from 'axios'
import { clearToken, request, setToken } from '@/utils/request'

/**
 * 直接取出请求拦截器的回调来断言 header 注入规则。
 *
 * 收藏/点赞的「已点亮」状态依赖 /article/selectArticle 带上 token，
 * 这条规则一旦被改回「公开接口一律不带 token」，界面就会静默退回匿名态，
 * 所以在这里钉住。
 */
type Send = (_url: string) => InternalAxiosRequestConfig

const send: Send = (url) => {
  const manager = request.interceptors.request as unknown as {
    handlers: { fulfilled: (_config: InternalAxiosRequestConfig) => InternalAxiosRequestConfig }[]
  }
  return manager.handlers[0].fulfilled({ url, headers: {} } as unknown as InternalAxiosRequestConfig)
}

describe('request 请求拦截器的 token 注入', () => {
  beforeEach(() => {
    clearToken()
  })

  it('登录与注册不带 token', () => {
    setToken('TEST-TOKEN')
    expect(send('/user/login').headers.Authorization).toBeUndefined()
    expect(send('/user/register').headers.Authorization).toBeUndefined()
  })

  it('文章列表带上 token，后端才能回填点赞/收藏状态', () => {
    setToken('TEST-TOKEN')
    expect(send('/article/selectArticle').headers.Authorization).toBe('TEST-TOKEN')
  })

  it('匿名访问时不写入空的 Authorization', () => {
    expect(send('/article/selectArticle').headers.Authorization).toBeUndefined()
    expect(send('/collection/selectMyCollection').headers.Authorization).toBeUndefined()
  })

  it('其余业务接口一律带上 token', () => {
    setToken('TEST-TOKEN')
    expect(send('/collection/toggle').headers.Authorization).toBe('TEST-TOKEN')
    expect(send('/article/selectContent/9').headers.Authorization).toBe('TEST-TOKEN')
  })
})
