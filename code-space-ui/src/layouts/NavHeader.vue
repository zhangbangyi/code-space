<template>
  <header class="header-container">
    <div class="header-inner">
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
/* 胶囊导航：容器只负责定位，胶囊本体接收指针事件，两侧空隙不挡内容 */
.header-container {
  position: fixed;
  inset: 0 0 auto;
  z-index: 1000;
  padding-top: 14px;
  pointer-events: none;
}
.header-inner {
  pointer-events: auto;
  height: 62px;
  width: min(1200px, 92vw);
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 0 22px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--glass-border);
  -webkit-backdrop-filter: blur(24px) saturate(170%);
  backdrop-filter: blur(24px) saturate(170%);
  box-shadow:
    0 18px 50px rgba(4, 6, 20, 0.45),
    inset 0 1px 0 rgba(255, 255, 255, 0.15);
}
.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 0;
  border: 0;
  color: var(--ink);
  background: transparent;
  cursor: pointer;
  white-space: nowrap;
}
.brand-mark {
  display: inline-grid;
  width: 36px;
  height: 36px;
  place-items: center;
  border-radius: 12px;
  color: #0b0d1c;
  background: conic-gradient(from 210deg, var(--cyan), var(--violet), var(--magenta), var(--amber), var(--cyan));
  box-shadow:
    0 4px 18px rgba(167, 139, 255, 0.5),
    inset 0 0 0 1.5px rgba(255, 255, 255, 0.35);
  font:
    800 15px var(--font-latin);
}
.brand > span:last-child {
  font:
    700 19px var(--font-latin);
  letter-spacing: 0.02em;
}
.desktop-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  flex-wrap: wrap;
}
.desktop-nav button,
.mobile-panel button {
  border: 0;
  background: transparent;
  color: var(--ink-dim);
  cursor: pointer;
}
.desktop-nav button {
  padding: 8px 15px;
  border-radius: 999px;
  font-size: 14px;
  transition: all 0.3s;
}
.desktop-nav button:hover {
  color: var(--ink);
  background: rgba(255, 255, 255, 0.08);
}
.desktop-nav button.active {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  font-weight: 600;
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
  min-width: 160px;
  width: 206px;
  padding: 8px 16px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink-faint);
  transition: all 0.3s;
}
.search-wrap:focus-within {
  border-color: rgba(89, 227, 255, 0.5);
  color: var(--ink-dim);
}
.search-wrap input {
  width: 100%;
  border: 0;
  outline: 0;
  color: var(--ink);
  background: transparent;
  font-size: 13px;
}
.search-wrap input::placeholder {
  color: var(--ink-faint);
}
kbd {
  padding: 2px 7px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.1);
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 10px;
}
.create-button {
  border-radius: 999px;
}
.login-button {
  color: var(--cyan);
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
.avatar-button :deep(.el-avatar) {
  border: 2px solid rgba(255, 255, 255, 0.35);
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  color: #0b0d1c;
  font-weight: 700;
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
  .mobile-menu {
    display: inline-flex;
    padding: 6px;
    border: 0;
    color: var(--ink);
    background: transparent;
    cursor: pointer;
  }
  .mobile-panel {
    pointer-events: auto;
    display: grid;
    gap: 4px;
    width: min(1200px, 92vw);
    margin: 10px auto 0;
    padding: 12px;
    border: 1px solid var(--glass-border);
    border-radius: 18px;
    background: rgba(16, 19, 38, 0.9);
    -webkit-backdrop-filter: blur(24px) saturate(170%);
    backdrop-filter: blur(24px) saturate(170%);
    box-shadow: 0 18px 50px rgba(4, 6, 20, 0.45);
  }
  .mobile-panel button {
    padding: 10px;
    border-radius: 12px;
    text-align: left;
  }
  .mobile-panel button:hover {
    background: rgba(255, 255, 255, 0.08);
    color: var(--ink);
  }
}
@media (max-width: 640px) {
  .header-inner {
    gap: 10px;
    padding: 0 14px;
  }
  .search-wrap {
    width: 38px;
    min-width: 38px;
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
}
</style>
