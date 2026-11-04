import { describe, expect, it } from 'vitest'
import { describeRequestError } from '@/utils/errorMessage'

/** 构造一个形如 axios 的错误对象 */
const axiosError = (shape: Record<string, unknown>) => shape as unknown

describe('describeRequestError', () => {
  it('请求未到达服务端时提示后端未启动，并带上 baseURL', () => {
    const msg = describeRequestError(
      axiosError({ request: {}, config: { baseURL: 'http://localhost:9090' } }),
      '文章加载失败',
    )
    expect(msg).toContain('无法连接后端服务')
    expect(msg).toContain('http://localhost:9090')
  })

  it('超时时提示超时，而不是抛出英文原文', () => {
    expect(
      describeRequestError(axiosError({ code: 'ECONNABORTED', message: 'timeout of 15000ms exceeded' })),
    ).toContain('请求超时')
    expect(describeRequestError(axiosError({ code: 'ETIMEDOUT' }))).toContain('请求超时')
  })

  it('优先采用后端返回的 msg', () => {
    const msg = describeRequestError(axiosError({ response: { status: 400, data: { code: 400, msg: '标签名过长' } } }))
    expect(msg).toBe('标签名过长')
  })

  it('按状态码给出对应提示', () => {
    expect(describeRequestError(axiosError({ response: { status: 401 } }))).toContain('登录已过期')
    expect(describeRequestError(axiosError({ response: { status: 403 } }))).toContain('没有访问权限')
    expect(describeRequestError(axiosError({ response: { status: 404 } }))).toContain('接口不存在')
    expect(describeRequestError(axiosError({ response: { status: 503 } }))).toContain('服务端异常')
  })

  it('不把英文 "Network Error" 直接抛给用户', () => {
    expect(describeRequestError(new Error('Network Error'), '文章加载失败')).toBe('文章加载失败')
    expect(describeRequestError(new Error('Network Error'), '评论加载失败')).toBe('评论加载失败')
  })

  it('其它错误保留原始信息，空值回退到默认文案', () => {
    expect(describeRequestError(new Error('服务不可用'), '兜底')).toBe('服务不可用')
    expect(describeRequestError(undefined, '兜底')).toBe('兜底')
    expect(describeRequestError(null)).toBe('操作失败')
  })
})
