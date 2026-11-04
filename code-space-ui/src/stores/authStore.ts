import { defineStore } from 'pinia'
import { clearToken, getToken, setToken as persistToken } from '@/utils/request'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getToken() || null,
  }),
  actions: {
    setToken(token: string | null) {
      this.token = token
      if (token) {
        persistToken(token)
        return
      }
      clearToken()
    },
  },
})
