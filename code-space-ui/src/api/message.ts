/**
 * 站内消息接口
 *
 * 后端只认登录身份，入参里没有 userId。
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/** 后端 MessageTypeEnum 的 @JsonValue 出参 */
export type MessageType = '评论' | '回复' | '点赞' | '收藏' | '系统'

export interface Message {
  id: number
  receiverId: number
  senderId?: number | null
  senderName?: string
  type: MessageType
  title: string
  content?: string
  /** 关联文章，用于"查看相关文章"跳转；系统通知为空 */
  articleId?: number | null
  /** 后端字段就叫 isRead：read 是 MySQL 保留字，属性名不能省这个前缀 */
  isRead: boolean
  createdAt?: string
}

/** 我的消息，按时间倒序 */
export const getMyMessages = (
  options: { onlyUnread?: boolean; limit?: number } = {},
): Promise<AxiosResponse<ApiResult<Message[]>>> =>
  request.get('/message/list', { params: { onlyUnread: options.onlyUnread ?? false, limit: options.limit ?? 50 } })

/** 未读数，供导航红点使用 */
export const getUnreadCount = (): Promise<AxiosResponse<ApiResult<number>>> => request.get('/message/unreadCount')

/** 标记已读 / 未读 */
export const markMessageRead = (id: number, read = true): Promise<AxiosResponse<ApiResult<number>>> =>
  request.put(`/message/read/${id}`, null, { params: { read } })

export const markAllMessagesRead = (): Promise<AxiosResponse<ApiResult<number>>> => request.put('/message/readAll')

export const deleteMessage = (id: number): Promise<AxiosResponse<ApiResult<number>>> => request.delete(`/message/${id}`)

/** 清空我的全部消息 */
export const clearMessages = (): Promise<AxiosResponse<ApiResult<number>>> => request.delete('/message')
