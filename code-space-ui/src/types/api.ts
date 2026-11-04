/**
 * 全局通用类型
 */

/** 后端统一响应信封：{ code, msg, data } */
export interface ApiResult<T = unknown> {
  code: number
  msg?: string
  data: T
}

/** 登录 / 注册入参 */
export interface LoginPayload {
  username: string
  password: string
}

export interface RegisterPayload extends LoginPayload {
  email: string
  authorName: string
}
