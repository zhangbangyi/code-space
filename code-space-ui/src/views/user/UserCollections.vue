<template>
  <div class="user-collections">
    <div class="collections-header">
      <h3>我的收藏</h3>
      <p v-if="!loading && !errorMessage" class="collections-count">共收藏 {{ collections.length }} 篇文章</p>
    </div>

    <div class="collections-list">
      <div v-if="loading" class="loading-list">
        <el-skeleton v-for="item in 3" :key="item" :rows="3" animated />
      </div>

      <div v-else-if="errorMessage" class="state-card">
        <el-icon><WarningFilled /></el-icon>
        <h4>收藏加载失败</h4>
        <p>{{ errorMessage }}</p>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>

      <template v-else-if="collections.length > 0">
        <el-card v-for="collection in collections" :key="collection.id" class="collection-card">
          <template #header>
            <div class="collection-header">
              <h4 class="collection-title">{{ collection.title || '未命名文章' }}</h4>
              <div class="collection-actions">
                <el-button link type="primary" @click="viewCollection(collection.id)"> 查看 </el-button>
                <el-button
                  link
                  type="danger"
                  :loading="removingId === collection.id"
                  @click="removeCollection(collection.id)"
                >
                  取消收藏
                </el-button>
              </div>
            </div>
          </template>

          <div class="collection-content">
            <p class="collection-summary">{{ collection.summary || '作者还没有填写摘要。' }}</p>
            <div class="collection-meta">
              <span class="meta-item">
                <el-icon><User /></el-icon>
                {{ collection.authorName || '匿名作者' }}
              </span>
              <span class="meta-item">
                <el-icon><Calendar /></el-icon>
                {{ formatDate(collection.createdAt) }}
              </span>
              <span class="meta-item">
                <el-icon><View /></el-icon>
                {{ collection.viewCount || 0 }}
              </span>
              <span class="meta-item">
                <el-icon><StarFilled /></el-icon>
                {{ collection.likeCount || 0 }}
              </span>
              <span class="meta-item">
                <el-icon><Collection /></el-icon>
                {{ collection.collectCount || 0 }}
              </span>
            </div>
          </div>
        </el-card>
      </template>

      <!-- 空状态 -->
      <el-empty v-else description="暂无收藏">
        <p>您还没有收藏任何内容，快去发现精彩内容吧！</p>
        <el-button type="primary" @click="router.push('/layout/articles')">去看看文章</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Calendar, Collection, StarFilled, User, View, WarningFilled } from '@element-plus/icons-vue'
import { cancelCollect, getMyCollections } from '@/api/collection'
import { describeRequestError } from '@/utils/errorMessage'

const router = useRouter()
const collections = ref([])
const loading = ref(true)
const errorMessage = ref('')
/** 正在取消收藏的文章 ID，用于只在该卡片上显示按钮 loading */
const removingId = ref(null)

const formatDate = (value) =>
  value
    ? new Date(value).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
    : '未知时间'

const load = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getMyCollections()
    if (res.data.code !== 200) throw new Error(res.data.msg || '接口返回异常')
    collections.value = res.data.data ?? []
  } catch (error) {
    errorMessage.value = describeRequestError(error, '收藏加载失败')
  } finally {
    loading.value = false
  }
}

// 查看收藏内容：跳到文章详情
const viewCollection = (id) => {
  if (id) router.push(`/article/${id}`)
}

// 取消收藏
const removeCollection = (id) => {
  if (!id) return
  ElMessageBox.confirm('确定要取消收藏这篇文章吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  })
    .then(async () => {
      removingId.value = id
      try {
        const res = await cancelCollect(id)
        if (res.data.code !== 200) throw new Error(res.data.msg || '取消收藏失败')
        // 收藏数以后端返回值为准，卡片移除后由列表重新渲染
        collections.value = collections.value.filter((item) => item.id !== id)
        ElMessage.success('已取消收藏')
      } catch (error) {
        ElMessage.error(describeRequestError(error, '取消收藏失败'))
      } finally {
        removingId.value = null
      }
    })
    .catch(() => {
      // 用户取消操作
    })
}

onMounted(load)
</script>

<style scoped>
.user-collections {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.collections-header {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.collections-header h3 {
  margin: 0;
  font-size: 20px;
  color: #333;
  font-weight: 600;
}

.collections-count {
  margin: 6px 0 0;
  font-size: 13px;
  color: #999;
}

/*
 * 列表自身滚动（配合 UserCenter 锁定的内容区高度），
 * 让"我的收藏"标题始终固定在卡片顶部。
 */
.collections-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
}

.loading-list {
  display: grid;
  gap: 16px;
  padding: 8px 0;
}

.state-card {
  display: grid;
  gap: 10px;
  justify-items: center;
  padding: 40px 24px;
  border: 1px dashed #e4e7ed;
  text-align: center;
}

.state-card > .el-icon {
  font-size: 28px;
  color: #e6a23c;
}

.state-card h4 {
  margin: 0;
  font-size: 16px;
  color: #333;
}

.state-card p {
  margin: 0;
  color: #999;
  font-size: 13px;
}

.collection-card {
  margin-bottom: 16px;
}

.collection-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.collection-title {
  margin: 0;
  font-size: 16px;
  color: #333;
  font-weight: 500;
}

.collection-content {
  padding: 10px 0;
}

.collection-summary {
  margin: 0 0 12px 0;
  color: #666;
  font-size: 14px;
  line-height: 1.5;
}

.collection-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
}

:deep(.el-empty) {
  padding: 40px 0;
}

:deep(.el-card__header) {
  padding: 12px 20px;
}

:deep(.el-card__body) {
  padding: 16px 20px;
}
</style>
