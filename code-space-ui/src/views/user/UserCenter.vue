<template>
  <div class="user-center page-container">
    <div class="uc-head">
      <div>
        <span class="eyebrow">Creator Workspace</span>
        <h1>创作中心<em>workspace</em></h1>
      </div>
      <button class="btn-primary" type="button" @click="router.push('/layout/articlePublish')">＋ 发布新文章</button>
    </div>

    <div class="summary-grid">
      <div class="sum-card glass">
        <div class="sum-icon">✍️</div>
        <div><b class="num">{{ articleCount }}</b><small>我的文章 · {{ draftCount }} 篇草稿</small></div>
      </div>
      <div class="sum-card glass">
        <div class="sum-icon">👀</div>
        <div><b class="num">{{ formatCount(totalViews) }}</b><small>总阅读</small></div>
      </div>
      <div class="sum-card glass">
        <div class="sum-icon">❤️</div>
        <div><b class="num">{{ formatCount(totalLikes) }}</b><small>获赞</small></div>
      </div>
      <div class="sum-card glass">
        <div class="sum-icon">⭐</div>
        <div><b class="num">{{ formatCount(totalCollects) }}</b><small>被收藏</small></div>
      </div>
    </div>

    <div class="workspace-grid">
      <nav class="workspace-nav glass">
        <a
          v-for="item in menuItems"
          :key="item.name"
          :class="{ active: route.name === item.name }"
          @click="router.push(item.path)"
        >
          <i><el-icon><component :is="item.icon" /></el-icon></i>
          <span>{{ item.label }}</span>
          <small v-if="item.name === 'UserMessages' && messageStore.unread" class="nav-badge">{{
            messageStore.unread > 99 ? '99+' : messageStore.unread
          }}</small>
        </a>
        <a @click="router.push('/user/userInfoDetaile')">
          <i><el-icon><Setting /></el-icon></i>
          <span>个人资料</span>
        </a>
      </nav>

      <div class="panel-card glass">
        <router-view v-slot="{ Component }">
          <!-- 同 DefaultLayout：out-in 会把子视图渲染卡在离场动画上，这里用换 key + CSS animation -->
          <div :key="route.path" class="workspace-view">
            <component :is="Component" />
          </div>
        </router-view>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bell, ChatLineSquare, Document, Setting, Star, User } from '@element-plus/icons-vue'
import { getPersonalArticles } from '@/api/article'
import { useMessageStore } from '@/stores/messageStore'

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()
const articleCount = ref(0)
const draftCount = ref(0)
const totalViews = ref(0)
const totalLikes = ref(0)
const totalCollects = ref(0)
const menuItems = [
  { name: 'UserActivities', label: '动态概览', path: '/userCenter/activities', icon: User },
  { name: 'UserArticles', label: '我的文章', path: '/userCenter/articles', icon: Document },
  { name: 'UserCollections', label: '我的收藏', path: '/userCenter/collections', icon: Star },
  { name: 'UserComments', label: '我的评论', path: '/userCenter/comments', icon: ChatLineSquare },
  { name: 'UserMessages', label: '我的消息', path: '/userCenter/messages', icon: Bell },
]
// 概览四张卡都取自本人文章列表（含草稿）的真实统计，替换原型里的假数据
const loadSummary = async () => {
  try {
    const articles = await getPersonalArticles()
    const list = articles.data?.data || []
    articleCount.value = list.length
    draftCount.value = list.filter((item) => item.status === '草稿').length
    totalViews.value = list.reduce((sum, item) => sum + (item.viewCount || 0), 0)
    totalLikes.value = list.reduce((sum, item) => sum + (item.likeCount || 0), 0)
    totalCollects.value = list.reduce((sum, item) => sum + (item.collectCount || 0), 0)
  } catch {
    /* child views own their error states */
  }
}
// 大数缩写：1.9k / 2.3w，同原型 .num 风格
const formatCount = (value) => {
  const num = Number(value) || 0
  if (num >= 10000) return `${(num / 10000).toFixed(1)}w`
  if (num >= 1000) return `${(num / 1000).toFixed(1)}k`
  return String(num)
}
/*
 * 概览会被子视图改动（例如在"我的文章"里发布/删除文章），
 * 而子视图切换不会重新挂载本页，所以在"动态概览"（含 /userCenter 默认落点）
 * 每次进入时补一次请求，否则卡片数字一直停在首次进入时的值。
 *
 * 未读数是导航红点用的，任何子视图改动它（读完消息、删掉消息）都要跟着刷，
 * 所以放在分支外面、每次路由切换都取一次。
 */
watch(
  () => route.name,
  (name) => {
    messageStore.refresh()
    return name === 'UserCenter' || name === 'UserActivities' ? loadSummary() : Promise.resolve()
  },
  { immediate: true },
)
</script>

<style scoped>
/* 容器：flex column + gap 18px（原型 body.fit #p-userCenter > .container），
   顶部 padding 减到 24px（.app-with-header 已有 88px 让位） */
.user-center {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding-top: 24px;
  padding-bottom: 28px;
}

/* ---------- 通用按钮 / 数字（拷自原型全局段，颜色走令牌） ---------- */
.num {
  font-family: var(--font-latin);
  font-weight: 600;
}
.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 24px;
  border-radius: 999px;
  border: none;
  cursor: pointer;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet) 70%, var(--magenta));
  background-size: 160% 100%;
  box-shadow: 0 6px 24px rgba(120, 160, 255, 0.4);
  transition: all 0.35s;
}
.btn-primary:hover {
  background-position: 90% 0;
  transform: translateY(-2px);
  box-shadow: 0 10px 32px rgba(150, 130, 255, 0.55);
}

/* ---------- 页头 ---------- */
.uc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.uc-head h1 {
  margin: 10px 0 0;
  font-family: var(--font-display);
  font-size: clamp(28px, 3.4vw, 42px);
  font-weight: 900;
}
.uc-head h1 em {
  font-family: var(--font-latin);
  font-style: italic;
  font-size: 0.6em;
  color: var(--ink-faint);
  margin-left: 10px;
}

/* ---------- 概览卡 ---------- */
.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}
.sum-card {
  padding: 22px 24px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  gap: 16px;
}
.sum-icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  font-size: 20px;
  flex: none;
}
.sum-card:nth-child(1) .sum-icon {
  background: rgba(89, 227, 255, 0.14);
  border: 1px solid rgba(89, 227, 255, 0.3);
}
.sum-card:nth-child(2) .sum-icon {
  background: rgba(167, 139, 255, 0.14);
  border: 1px solid rgba(167, 139, 255, 0.3);
}
.sum-card:nth-child(3) .sum-icon {
  background: rgba(255, 196, 107, 0.14);
  border: 1px solid rgba(255, 196, 107, 0.3);
}
.sum-card:nth-child(4) .sum-icon {
  background: rgba(255, 122, 217, 0.14);
  border: 1px solid rgba(255, 122, 217, 0.3);
}
.sum-card b {
  font-family: var(--font-latin);
  font-size: 26px;
  line-height: 1.1;
  display: block;
}
.sum-card small {
  font-size: 12px;
  color: var(--ink-faint);
  display: block;
  margin-top: 4px;
}

/* ---------- 工作区 ---------- */
.workspace-grid {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  grid-template-rows: minmax(0, 1fr);
  gap: 24px;
  flex: 1;
  min-height: 0;
  align-items: stretch;
}
.workspace-nav {
  padding: 16px;
  border-radius: var(--radius-md);
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.workspace-nav a {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  text-decoration: none;
  color: var(--ink-dim);
  font-size: 14px;
  transition: all 0.3s;
  cursor: pointer;
}
.workspace-nav a:hover {
  background: rgba(255, 255, 255, 0.07);
  color: var(--ink);
}
.workspace-nav a.active {
  background: linear-gradient(120deg, rgba(167, 139, 255, 0.3), rgba(89, 227, 255, 0.18));
  color: var(--ink);
  font-weight: 600;
  border: 1px solid rgba(167, 139, 255, 0.35);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.15);
}
.workspace-nav a i {
  font-style: normal;
  font-size: 16px;
  display: grid;
  place-items: center;
}
.nav-badge {
  margin-left: auto;
  padding: 1px 8px;
  border-radius: 999px;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--magenta), var(--amber));
  font-size: 11px;
  font-weight: 700;
  line-height: 16px;
}
.panel-card {
  padding: 30px 32px;
  border-radius: var(--radius-lg);
  overflow-y: auto;
  min-height: 0;
}
.panel-card h2 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 900;
  margin: 0 0 6px;
}
.panel-card .p-sub {
  font-size: 13px;
  color: var(--ink-faint);
  margin: 0 0 26px;
}
/* 切换子视图时淡入，避免硬切造成的视觉突兀 */
.workspace-view {
  /* 子视图根节点用 height: 100% 撑开自己的滚动区，这层 wrapper 必须把高度传下去 */
  height: 100%;
  /* 同 DefaultLayout：只位移不淡入，避免动画被冻结在第 0 帧时内容不可见 */
  animation: workspace-in 0.18s ease;
}
@keyframes workspace-in {
  from {
    transform: translateY(6px);
  }
}
@media (prefers-reduced-motion: reduce) {
  .workspace-view {
    animation: none;
  }
}

@media (max-width: 1020px) {
  .user-center {
    padding-top: 16px;
  }
  .workspace-grid {
    grid-template-columns: 1fr;
    grid-template-rows: none;
  }
  .summary-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 620px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
