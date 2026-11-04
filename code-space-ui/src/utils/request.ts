import axios from 'axios'
import type { AxiosError, AxiosResponse, InternalAxiosRequestConfig } from 'axios'

/**
 * 统一 HTTP 客户端
 *
 * 职责：
 * - 注入 Authorization（token 持久化在 localStorage）
 * - 401 时自动用长期令牌换新令牌，并重放挂起的请求
 * - 同步后端通过响应头下发的新 token
 *
 * 业务接口请一律走 @/api/* 领域模块，不要在组件里直接调用本模块。
 */
const TOKEN_KEY = 'authorization'
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:9090'

/**
 * 无需携带 token 的接口
 *
 * 注意：/user/refresh 不在此列——它需要带上（已过期的）token 作为 Authorization，
 * 且必须保留 text/plain，否则后端解析不出旧 token（见 api/auth.ts）。
 *
 * /article/selectArticle 也不在此列：后端要凭 token 回填"当前用户是否已点赞/已收藏"。
 * 该接口对匿名与失效 token 都按匿名放行，带上 token 不会引发 401 重试。
 */
const PUBLIC_PREFIXES = ['/user/login', '/user/register']

/** 刷新令牌本身的接口路径，用于避免 401 时的无限重试 */
const REFRESH_PATH = '/user/refresh'

const request = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
})

/** 标记重放过的请求，防止刷新失败后无限递归 */
type RetriableConfig = InternalAxiosRequestConfig & { _retry?: boolean }

interface QueueEntry {
  // 参数名仅用于说明回调契约，函数类型本身不需要它们
  /* eslint-disable-next-line no-unused-vars */
  resolve: (token: string) => void
  /* eslint-disable-next-line no-unused-vars */
  reject: (error: unknown) => void
}

let isRefreshing = false
let failedQueue: QueueEntry[] = []

const getToken = (): string | null => {
  if (typeof window === 'undefined') {
    return null
  }
  return localStorage.getItem(TOKEN_KEY)
}

const setToken = (token: string | null): void => {
  if (typeof window === 'undefined') {
    return
  }
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
}

const clearToken = (): void => setToken(null)

const isPublicRequest = (url = ''): boolean => PUBLIC_PREFIXES.some((prefix) => url.startsWith(prefix))

const processQueue = (error: unknown, token: string | null = null): void => {
  failedQueue.forEach(({ resolve, reject }) => {
    if (error) {
      reject(error)
      return
    }
    resolve(token as string)
  })
  failedQueue = []
}

const redirectToLogin = (): void => {
  if (typeof window === 'undefined' || !window.location) {
    return
  }
  window.location.hash = '#/userLogin'
}

/**
 * 用当前（可能已过期的）token 换取长期令牌
 *
 * 动态 import 以打破 request.ts ←→ api/auth.ts 的循环依赖。
 */
async function refreshToken(): Promise<string> {
  const token = getToken()
  if (!token) {
    throw new Error('Missing auth token')
  }

  const { refreshToken: exchange } = await import('@/api/auth')
  const res = await exchange(token)

  if (!res.data?.data) {
    throw new Error('Refresh token response is empty')
  }

  return res.data.data
}

request.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const url = config.url || ''
    if (!isPublicRequest(url)) {
      const token = getToken()
      if (token) {
        config.headers.Authorization = token
      }
    }
    return config
  },
  (error: AxiosError) => Promise.reject(error),
)

request.interceptors.response.use(
  (res: AxiosResponse) => {
    const headers = res.headers as Record<string, string | undefined>
    const nextToken = headers?.authorization || headers?.Authorization
    if (nextToken) {
      setToken(nextToken)
    }
    return res
  },
  async (error: AxiosError) => {
    const originalRequest = (error.config || {}) as RetriableConfig

    if (error.response?.status !== 401) {
      return Promise.reject(error)
    }

    // 刷新接口自身返回 401 说明长期令牌也失效了
    if (originalRequest.url?.startsWith(REFRESH_PATH)) {
      clearToken()
      redirectToLogin()
      return Promise.reject(error)
    }

    if (originalRequest._retry) {
      return Promise.reject(error)
    }

    originalRequest._retry = true

    // 已有刷新在飞行中，排队等待新 token 后重放
    if (isRefreshing) {
      return new Promise<string>((resolve, reject) => {
        failedQueue.push({ resolve, reject })
      }).then((token) => {
        originalRequest.headers.Authorization = token
        return request(originalRequest)
      })
    }

    isRefreshing = true

    try {
      const newToken = await refreshToken()
      setToken(newToken)
      processQueue(null, newToken)
      originalRequest.headers.Authorization = newToken
      return request(originalRequest)
    } catch (refreshError) {
      processQueue(refreshError, null)
      clearToken()
      redirectToLogin()
      return Promise.reject(refreshError)
    } finally {
      isRefreshing = false
    }
  },
)

export { request, getToken, setToken, clearToken, TOKEN_KEY, API_BASE_URL }
