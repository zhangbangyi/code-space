/**
 * 把请求异常翻译成用户能看懂的中文提示
 *
 * 背景：axios 在网络层失败时只给出英文 "Network Error" / "timeout of 15000ms exceeded"，
 * 用户无法判断是后端没启动、请求超时还是接口报错。这里统一转换，避免把英文原文抛到界面上。
 */
import type { AxiosError } from 'axios'

/** 请求超时（与 utils/request 里的 timeout 对应） */
const TIMEOUT_CODES = new Set(['ECONNABORTED', 'ETIMEDOUT'])

export const describeRequestError = (error: unknown, fallback = '操作失败'): string => {
  const axiosError = error as AxiosError | undefined
  const status = axiosError?.response?.status

  // 服务端有明确消息时优先采用（后端 ResultUtil.msg）
  const serverMsg = (axiosError?.response?.data as { msg?: string } | undefined)?.msg
  if (serverMsg) {
    return serverMsg
  }

  // 超时优先于状态码判断：超时报错也可能带 response 字段
  const code = axiosError?.code
  if (code && TIMEOUT_CODES.has(code)) {
    return '请求超时，请确认后端服务是否正常'
  }

  if (status === 401) return '登录已过期，请重新登录'
  if (status === 403) return '没有访问权限'
  if (status === 404) return '接口不存在（请确认后端版本已更新）'
  if (status && status >= 500) return `服务端异常（HTTP ${status}）`

  // 没有 response 说明请求根本没到达服务端：后端未启动、端口不对或网络不通
  if (axiosError?.request && !axiosError?.response) {
    const baseURL = (axiosError.config?.baseURL as string | undefined) ?? ''
    return `无法连接后端服务${baseURL ? `（${baseURL}）` : ''}，请确认它已启动`
  }

  const message = (error as Error | undefined)?.message
  return message && message !== 'Network Error' ? message : fallback
}
