<template>
  <div class="user-activities">
    <div class="panel-head">
      <h2>我的动态</h2>
      <p class="p-sub">最近发布与互动的时间线，点击卡片可进入文章详情。</p>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <el-skeleton :rows="5" animated />
    </div>

    <!-- 活动时间线 -->
    <div v-else class="timeline-scroll">
      <div v-if="activities.length" class="timeline">
        <div v-for="activity in activities" :key="activity.id" class="tl-item">
          <div class="tl-card" @click="viewArticle(activity.id)">
            <div class="tl-head">
              <span class="badge" :class="badgeClass(activity.status)">{{ activity.status }}</span>
              <b>{{ activity.title }}</b>
              <time>{{ formatDate(activity.createdAt) }}</time>
            </div>
            <p>{{ activity.summary || '（未填写摘要）' }}</p>
            <div class="tl-metrics">
              <span>◈ {{ activity.viewCount || 0 }} 阅读</span>
              <span>♡ {{ activity.likeCount || 0 }}</span>
              <span>☆ {{ activity.collectCount || 0 }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <el-empty v-else description="暂无动态">
        <p>您还没有任何动态，开始发布文章吧！</p>
        <el-button type="primary" @click="router.push('/layout/articlePublish')">去发布文章</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPersonalArticles } from '@/api/article'

const router = useRouter()
const activities = ref([])
const loading = ref(true)

// 获取个人文章列表作为用户活动
const fetchActivities = async () => {
  try {
    loading.value = true
    const response = await getPersonalArticles()

    if (response.data.code === 200) {
      activities.value = response.data.data || []
    } else {
      ElMessage.error(response.data.msg || '获取动态失败')
    }
  } catch (error) {
    ElMessage.error('获取动态失败：' + error.message)
  } finally {
    loading.value = false
  }
}

// 查看文章详情
const viewArticle = (articleId) => {
  router.push(`/article/${articleId}`)
}

// 时间线右侧的短日期：当天显示"今天 HH:mm"，其余显示 MM-DD
const formatDate = (dateString) => {
  if (!dateString) return ''
  const date = new Date(dateString)
  if (Number.isNaN(date.getTime())) return String(dateString).replace(/\.\d+$/, '')
  const now = new Date()
  if (date.toDateString() === now.toDateString()) {
    const hm = date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false })
    return `今天 ${hm}`
  }
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' }).replace('/', '-')
}

// 状态徽标（对应原型 .badge.ok / .badge.draft / .badge.del）
const badgeClass = (status) => {
  switch (status) {
    case '已发布':
      return 'ok'
    case '草稿':
      return 'draft'
    case '已删除':
      return 'del'
    default:
      return 'plain'
  }
}

onMounted(() => {
  fetchActivities()
})
</script>

<style scoped>
.user-activities {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.panel-head h2 {
  margin: 0 0 6px;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 900;
}
.p-sub {
  margin: 0 0 26px;
  font-size: 13px;
  color: var(--ink-faint);
}

.loading-container {
  flex: 1;
}

.badge {
  font-size: 11px;
  padding: 4px 11px;
  border-radius: 999px;
  font-weight: 600;
  flex: none;
}
.badge.ok {
  background: rgba(125, 255, 196, 0.14);
  color: var(--mint);
  border: 1px solid rgba(125, 255, 196, 0.3);
}
.badge.draft {
  background: rgba(255, 196, 107, 0.14);
  color: var(--amber);
  border: 1px solid rgba(255, 196, 107, 0.3);
}
.badge.del {
  background: rgba(255, 138, 138, 0.12);
  color: var(--danger, #ff8a8a);
  border: 1px solid rgba(255, 138, 138, 0.35);
}
.badge.plain {
  background: rgba(255, 255, 255, 0.08);
  color: var(--ink-dim);
  border: 1px solid var(--glass-border);
}

/*
 * 时间线自身滚动（配合 panel-card 锁定的内容区高度），
 * 让"我的动态"标题始终固定在卡片顶部。
 */
.timeline-scroll {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding-bottom: 4px;
}

/* ---------- 时间线（拷自原型 .timeline / .tl-*） ---------- */
.timeline {
  position: relative;
  padding-left: 30px;
}
.timeline::before {
  content: '';
  position: absolute;
  left: 8px;
  top: 8px;
  bottom: 8px;
  width: 1.5px;
  background: linear-gradient(180deg, var(--cyan), var(--violet), transparent);
}
.tl-item {
  position: relative;
  padding: 0 0 24px;
}
.tl-item::before {
  content: '';
  position: absolute;
  left: -27px;
  top: 10px;
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: var(--bg-deep);
  border: 2.5px solid var(--cyan);
  box-shadow: 0 0 10px rgba(89, 227, 255, 0.6);
}
.tl-card {
  padding: 20px 22px;
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.11);
  cursor: pointer;
  transition: all 0.3s;
}
.tl-card:hover {
  transform: translateX(4px);
  border-color: rgba(255, 255, 255, 0.22);
}
.tl-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}
.tl-head b {
  font-family: var(--font-display);
  font-size: 15.5px;
}
.tl-head time {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
}
.tl-card p {
  font-size: 13px;
  color: var(--ink-dim);
  margin: 0 0 10px;
  line-height: 1.7;
}
.tl-metrics {
  display: flex;
  gap: 16px;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-faint);
}

:deep(.el-empty) {
  padding: 40px 0;
}
</style>
