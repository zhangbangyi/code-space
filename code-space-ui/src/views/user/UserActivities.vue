<template>
  <div class="user-activities">
    <div class="activities-header">
      <h3>我的动态</h3>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <el-skeleton :rows="5" animated />
    </div>

    <!-- 活动列表 -->
    <div v-else class="activities-list">
      <el-timeline>
        <el-timeline-item
          v-for="activity in activities"
          :key="activity.id"
          :timestamp="formatDate(activity.createdAt)"
          placement="top"
        >
          <el-card class="activity-card" @click="viewArticle(activity.id)">
            <h4>{{ activity.title }}</h4>
            <p>{{ activity.summary }}</p>
            <div class="activity-meta">
              <el-tag size="small" :type="getStatusType(activity.status)">
                {{ activity.status }}
              </el-tag>
              <span class="view-count">
                <el-icon><View /></el-icon>
                {{ activity.viewCount || 0 }}
              </span>
              <span class="view-count">
                <el-icon><StarFilled /></el-icon>
                {{ activity.likeCount || 0 }}
              </span>
              <span class="view-count">
                <el-icon><Collection /></el-icon>
                {{ activity.collectCount || 0 }}
              </span>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>

      <!-- 空状态 -->
      <el-empty v-if="activities.length === 0" description="暂无动态">
        <p>您还没有任何动态，开始发布文章吧！</p>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Collection, StarFilled, View } from '@element-plus/icons-vue'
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

// 格式化日期
const formatDate = (dateString) => {
  if (!dateString) return ''
  return dateString.replace(/\.\d+$/, '') // 移除毫秒部分
}

// 获取状态标签类型
const getStatusType = (status) => {
  switch (status) {
    case '已发布':
      return 'success'
    case '草稿':
      return 'warning'
    case '已删除':
      return 'danger'
    default:
      return 'info'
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

.activities-header {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.activities-header h3 {
  margin: 0;
  font-size: 20px;
  color: #333;
  font-weight: 600;
}

.loading-container {
  flex: 1;
}

/*
 * 列表自身滚动（配合 UserCenter 锁定的内容区高度），
 * 让"我的动态"标题始终固定在卡片顶部。
 */
.activities-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 0 10px;
  padding-bottom: 4px;
}

.activity-card {
  margin-bottom: 16px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.activity-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.activity-card h4 {
  margin: 0 0 8px 0;
  font-size: 16px;
  color: #333;
}

.activity-card p {
  margin: 0 0 12px 0;
  color: #666;
  font-size: 14px;
}

.activity-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.view-count {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
}

:deep(.el-timeline-item__timestamp) {
  color: #999;
  font-size: 12px;
}

:deep(.el-empty) {
  padding: 40px 0;
}
</style>
