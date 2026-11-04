<template>
  <div class="workspace page-container">
    <section class="workspace-head">
      <el-button type="primary" @click="router.push('/layout/articlePublish')"
        ><el-icon><EditPen /></el-icon>发布新文章</el-button
      >
    </section>
    <section class="summary-grid">
      <div class="summary-card accent">
        <span>我的文章</span><strong>{{ articleCount }}</strong
        ><small>持续积累，持续分享</small>
      </div>
      <div class="summary-card">
        <span>内容互动</span><strong>{{ collectCount }}</strong
        ><small>已收藏的文章</small>
      </div>
      <div class="summary-card">
        <span>个人资料</span><strong>{{ profileReady ? '已完善' : '待完善' }}</strong
        ><small>让读者更了解你</small>
      </div>
    </section>
    <section class="workspace-layout">
      <aside class="workspace-nav">
        <div class="nav-label">管理内容</div>
        <button
          v-for="item in menuItems"
          :key="item.name"
          type="button"
          :class="{ active: route.name === item.name }"
          @click="router.push(item.path)"
        >
          <el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span
          ><small v-if="item.name === 'UserMessages' && messageStore.unread" class="nav-badge">{{
            messageStore.unread > 99 ? '99+' : messageStore.unread
          }}</small
          ><el-icon class="nav-arrow"><ArrowRight /></el-icon>
        </button>
        <div class="nav-label secondary">账号设置</div>
        <button type="button" @click="router.push('/user/userInfoDetaile')">
          <el-icon><Setting /></el-icon><span>个人资料</span><el-icon class="nav-arrow"><ArrowRight /></el-icon>
        </button>
      </aside>
      <main class="workspace-content">
        <router-view v-slot="{ Component }">
          <!-- 同 DefaultLayout：out-in 会把子视图渲染卡在离场动画上，这里用换 key + CSS animation -->
          <div :key="route.path" class="workspace-view">
            <component :is="Component" />
          </div>
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRight, Bell, ChatLineSquare, Document, EditPen, Setting, Star, User } from '@element-plus/icons-vue'
import { getPersonalArticles } from '@/api/article'
import { getMyCollections } from '@/api/collection'
import { getProfile } from '@/api/user'
import { useMessageStore } from '@/stores/messageStore'

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()
const articleCount = ref(0)
const collectCount = ref(0)
const profileReady = ref(false)
const menuItems = [
  { name: 'UserActivities', label: '动态概览', path: '/userCenter/activities', icon: User },
  { name: 'UserArticles', label: '我的文章', path: '/userCenter/articles', icon: Document },
  { name: 'UserCollections', label: '我的收藏', path: '/userCenter/collections', icon: Star },
  { name: 'UserComments', label: '我的评论', path: '/userCenter/comments', icon: ChatLineSquare },
  { name: 'UserMessages', label: '我的消息', path: '/userCenter/messages', icon: Bell },
]
const loadSummary = async () => {
  try {
    const [articles, profile] = await Promise.all([getPersonalArticles(), getProfile()])
    articleCount.value = articles.data?.data?.length || 0
    profileReady.value = Boolean(profile.data?.data?.authorName || profile.data?.data?.email)
  } catch {
    /* child views own their error states */
  }
  // 收藏数单独取：接口异常只影响这一张卡片，不连带文章与资料统计
  try {
    const collections = await getMyCollections()
    collectCount.value = collections.data?.data?.length || 0
  } catch {
    collectCount.value = 0
  }
}
/*
 * 概览会被子视图改动（例如在"我的收藏"里取消收藏），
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
/* 与其他导航页一致：顶部留白写在页面根节点的 padding 上，
   不用子元素 margin —— 那会穿出 .workspace 把 .app-main 整体顶下去。 */
.workspace {
  padding-top: 24px;
  padding-bottom: 28px;
}
.workspace-head {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 28px;
}
.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-bottom: 20px;
}
.summary-card {
  display: grid;
  gap: 4px;
  min-height: 125px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: #fff;
}
.summary-card.accent {
  color: #fff;
  border-color: var(--navy);
  background: var(--navy);
}
.summary-card span {
  font-size: 13px;
  opacity: 0.76;
}
.summary-card strong {
  font:
    700 30px 'Space Grotesk',
    sans-serif;
}
.summary-card small {
  color: var(--muted);
  font-size: 12px;
}
.summary-card.accent small {
  color: var(--warm-300);
}
.workspace-layout {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}
.workspace-nav {
  padding: 14px;
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-md);
  background: var(--glass-soft);
  -webkit-backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  box-shadow: var(--glass-shadow);
}
.nav-label {
  padding: 8px 12px;
  color: var(--warm-500);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}
.nav-label.secondary {
  margin-top: 18px;
}
.workspace-nav button {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 12px;
  border: 0;
  border-radius: 10px;
  color: var(--muted);
  background: transparent;
  text-align: left;
  cursor: pointer;
}
.workspace-nav button:hover,
.workspace-nav button.active {
  color: var(--brand-700);
  background: var(--brand-50);
}
.workspace-nav button.active {
  font-weight: 700;
}
.nav-arrow {
  margin-left: auto;
  opacity: 0.45;
}
.nav-badge {
  padding: 1px 7px;
  border-radius: 999px;
  color: #fff;
  background: var(--brand);
  font-size: 11px;
  font-weight: 700;
  line-height: 16px;
}
.workspace-content {
  min-width: 0;
  /*
   * 默认不固定高度：窄屏或矮屏下若强行锁定，会出现"页面 + 内容区"双层滚动。
   * 稳定高度在下面的 @media (min-width: 761px) 里开启。
   */
  padding: 25px;
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-md);
  background: var(--glass-soft);
  -webkit-backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  box-shadow: var(--glass-shadow);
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
/*
 * 锁定内容区高度；实际滚动下放到各子视图自己的列表容器（见各 User*.vue），
 * 模块标题固定在卡片顶部，各子视图的高度差异也不会顶动页脚与滚动位置。
 *
 * 428px 来自 1440×900 实测：内容区顶边距视口顶 324px，其下再留 104px
 * （.workspace 的 padding-bottom 28 + .app-main 最低高度补出的 76）。
 * 324 + 104 = 428，即内容区底边正好落在视口底线上。
 * 本页现在与其他导航页共用 DefaultLayout 外壳，页脚（84px）在视口下方，
 * 整页多出约 132px 常规滚动，不再追求"总高恰好等于视口"。
 * 420px 下限保证矮屏时内容区仍有可用高度。
 * 只在宽屏启用：窄屏是单列布局，锁定高度会出现"页面 + 内容区"双层滚动。
 *
 * 改动页头 / 概览卡片高度后，用 `node scripts/geometry-check.mjs 1440 900` 重新取值。
 */
@media (min-width: 761px) {
  .workspace-content {
    height: max(420px, calc(100vh - 428px));
    /* 滚动已下放到子视图列表，这里只兜底异常溢出 */
    overflow-y: auto;
    overscroll-behavior: contain;
  }
}
@media (max-width: 760px) {
  .workspace-head {
    justify-content: flex-start;
  }
  .summary-grid {
    grid-template-columns: 1fr;
  }
  .summary-card {
    min-height: 100px;
  }
  .workspace-layout {
    grid-template-columns: 1fr;
  }
  .workspace-nav {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 4px;
  }
  .nav-label {
    grid-column: 1 / -1;
  }
  .nav-label.secondary {
    display: none;
  }
  .workspace-nav button:last-child {
    display: none;
  }
  .workspace-content {
    padding: 18px;
  }
}
</style>
