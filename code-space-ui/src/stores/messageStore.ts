import { defineStore } from 'pinia'
import { getUnreadCount } from '@/api/message'

/**
 * 未读消息数：导航红点的唯一来源
 *
 * 拉取失败时保留上一次的数字——把"取不到"显示成"没有未读"会让人漏看消息。
 */
export const useMessageStore = defineStore('message', {
  state: () => ({
    unread: 0,
  }),
  actions: {
    async refresh() {
      try {
        const response = await getUnreadCount()
        this.unread = response.data?.data ?? 0
      } catch {
        /* 保留旧值 */
      }
    },
    set(value) {
      this.unread = Math.max(0, value)
    },
    decrease(by = 1) {
      this.unread = Math.max(0, this.unread - by)
    },
    clear() {
      this.unread = 0
    },
  },
})
