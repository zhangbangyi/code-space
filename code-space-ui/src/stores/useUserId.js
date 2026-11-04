// src/stores/userIdStore.js
import { defineStore } from 'pinia'

const useUserIdStore = defineStore('userId', {
  state: () => ({
    userId: null,
  }),
  actions: {
    setUserId(id) {
      this.userId = id
    },
    clearUserId() {
      this.userId = null
    },
  },
})
export default useUserIdStore
