<template>
  <header class="header-container">
    <div class="header-inner page-container">
      <button class="brand" type="button" @click="go('/layout/articleHome')">
        <span class="brand-mark">C</span><span>CodeSpace</span>
      </button>

      <nav class="desktop-nav" aria-label="主导航">
        <button
          v-for="item in visibleNavItems"
          :key="item.path"
          type="button"
          :class="{ active: route.path === item.path }"
          @click="go(item.path)"
        >
          {{ item.label }}
        </button>
      </nav>

      <div class="header-actions">
        <div class="search-wrap">
          <el-icon><Search /></el-icon>
          <input v-model="keyword" placeholder="搜索文章" @keyup.enter="search" />
          <kbd>↵</kbd>
        </div>
        <el-button class="create-button" type="primary" @click="go('/layout/articlePublish')">
          <el-icon><Plus /></el-icon><span>新建文章</span>
        </el-button>
        <el-button v-if="!isLogin" link class="login-button" @click="go('/userLogin')">登录</el-button>
        <el-dropdown v-else trigger="click" @command="handleCommand">
          <button class="avatar-button" type="button">
            <el-avatar :size="34" :src="userAvatar">{{ avatarText }}</el-avatar>
            <span class="avatar-name">{{ userName || '我的账号' }}</span>
            <el-icon><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人资料</el-dropdown-item>
              <el-dropdown-item command="center">创作中心</el-dropdown-item>
              <el-dropdown-item command="monitor">数据监控</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <button class="mobile-menu" type="button" aria-label="打开菜单" @click="mobileOpen = !mobileOpen">
          <el-icon><Menu /></el-icon>
        </button>
      </div>
    </div>
    <div v-if="mobileOpen" class="mobile-panel">
      <button v-for="item in visibleNavItems" :key="item.path" type="button" @click="go(item.path)">
        {{ item.label }}
      </button>
      <button type="button" @click="go('/userCenter')">我的创作中心</button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, Menu, Plus, Search } from '@element-plus/icons-vue'
import { getProfile } from '@/api/user'
import { useAuthStore } from '@/stores/authStore'
import useUserIdStore from '@/stores/useUserId.js'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const userStore = useUserIdStore()
/** query 参数可能是数组（如 ?keyword=a&keyword=b），统一归一为字符串 */
const toKeyword = (value: unknown): string => (Array.isArray(value) ? String(value[0] ?? '') : String(value ?? ''))

const keyword = ref(toKeyword(route.query.keyword))
const mobileOpen = ref(false)
const userName = ref('')
const userEmail = ref('')
const userAvatar = ref('')
const isLogin = computed(() => Boolean(authStore.token && authStore.token !== 'undefined'))
const avatarText = computed(() => (userName.value || userEmail.value || 'U').slice(0, 1).toUpperCase())
interface NavItem {
  label: string
  path: string
  requiresAuth?: boolean
}

const navItems: NavItem[] = [
  { label: '首页', path: '/layout/articleHome' },
  { label: '全部文章', path: '/layout/articles' },
  { label: '创作中心', path: '/userCenter' },
  { label: 'AI 助手', path: '/layout/customerService' },
  { label: '聊天室', path: '/layout/message', requiresAuth: true },
  { label: '个人资料', path: '/user/userInfoDetaile' },
]

/** 聊天室等需登录入口在未登录时隐藏，点击不会撞上路由守卫 */
const visibleNavItems = computed(() => navItems.filter((item) => !item.requiresAuth || isLogin.value))

const go = (path) => {
  mobileOpen.value = false
  router.push(path)
}
const search = () => {
  const value = keyword.value.trim()
  router.push({ path: '/layout/articleHome', query: value ? { keyword: value } : {} })
}

const syncUserProfile = async () => {
  if (!isLogin.value) {
    userName.value = ''
    userEmail.value = ''
    userAvatar.value = ''
    return
  }
  try {
    const res = await getProfile()
    if (res.data.code === 200 && res.data.data) {
      const profile = res.data.data
      userStore.setUserId(profile.userId)
      userName.value = profile.authorName || profile.username || ''
      userEmail.value = profile.email || ''
      userAvatar.value = profile.avatar || ''
    }
  } catch {
    /* 页面内容仍可浏览，避免导航栏阻塞 */
  }
}

const handleProfileUpdated = (event) => {
  const profile = event.detail || {}
  userStore.setUserId(profile.userId)
  userName.value = profile.authorName || profile.username || ''
  userEmail.value = profile.email || ''
  userAvatar.value = profile.avatar || ''
}

const handleCommand = (command) => {
  if (command === 'logout') {
    authStore.setToken(null)
    userStore.clearUserId()
    go('/layout/articleHome')
    return
  }
  if (command === 'profile') go('/user/userInfoDetaile')
  if (command === 'center') go('/userCenter')
  if (command === 'monitor') go('/layout/monitor/cache')
}

watch(() => authStore.token, syncUserProfile, { immediate: true })
watch(
  () => route.query.keyword,
  (value) => {
    keyword.value = toKeyword(value)
  },
)
onMounted(() => window.addEventListener('profile-updated', handleProfileUpdated))
onBeforeUnmount(() => window.removeEventListener('profile-updated', handleProfileUpdated))
</script>

<style scoped>
.header-container {
  position: fixed;
  inset: 0 0 auto;
  z-index: 1000;
  height: 72px;
  border-bottom: 1px solid var(--glass-border);
  background: var(--glass-strong);
  -webkit-backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  box-shadow: 0 10px 30px -24px rgba(28, 25, 23, 0.45);
}
.header-inner {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
}
.brand {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 0;
  border: 0;
  color: var(--ink);
  background: transparent;
  font: 600 18px var(--font-display);
  cursor: pointer;
  white-space: nowrap;
}
.brand-mark {
  display: inline-grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 6px;
  color: #fff;
  background: var(--brand);
  font: 700 18px var(--font-display);
}
.desktop-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}
.desktop-nav button,
.mobile-panel button {
  border: 0;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
}
.desktop-nav button {
  padding: 8px 0;
  border-radius: 0;
  font-size: 14px;
}
.desktop-nav button + button {
  margin-left: 27px;
}
.desktop-nav button:hover,
.desktop-nav button.active {
  color: var(--brand);
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.search-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 206px;
  padding: 8px 10px;
  border: 1px solid var(--glass-border);
  border-radius: 6px;
  background: var(--glass-soft);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
  color: var(--muted);
}
.search-wrap input {
  width: 100%;
  border: 0;
  outline: 0;
  color: var(--ink);
  background: transparent;
  font-size: 13px;
}
kbd {
  padding: 1px 5px;
  border: 1px solid var(--line);
  border-radius: 5px;
  color: var(--warm-500);
  font-size: 11px;
}
.create-button {
  border-radius: 10px;
}
.login-button {
  color: var(--navy);
}
.avatar-button {
  display: flex;
  align-items: center;
  gap: 7px;
  border: 0;
  background: transparent;
  color: var(--ink);
  cursor: pointer;
}
.avatar-name {
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}
.mobile-menu,
.mobile-panel {
  display: none;
}
@media (max-width: 900px) {
  .desktop-nav {
    display: none;
  }
  .header-inner {
    justify-content: space-between;
  }
  .mobile-menu {
    display: inline-flex;
    padding: 6px;
    border: 0;
    color: var(--ink);
    background: transparent;
    cursor: pointer;
  }
  .mobile-panel {
    display: grid;
    gap: 4px;
    padding: 12px;
    border-bottom: 1px solid var(--glass-border);
    background: var(--glass-strong);
    -webkit-backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
    backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
    box-shadow: var(--glass-shadow);
  }
  .mobile-panel button {
    padding: 10px;
    text-align: left;
  }
}
@media (max-width: 640px) {
  .page-container {
    width: calc(100% - 24px);
  }
  .search-wrap {
    width: 38px;
    padding: 8px;
  }
  .search-wrap input,
  .search-wrap kbd,
  .create-button span,
  .avatar-name {
    display: none;
  }
  .create-button {
    padding: 9px;
  }
  .header-inner {
    gap: 10px;
  }
}
</style>
