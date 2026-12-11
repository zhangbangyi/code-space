<template>
  <div class="user-collections">
    <div class="panel-head">
      <h2>我的收藏</h2>
      <p v-if="!loading && !errorMessage" class="p-sub">共收藏 {{ collections.length }} 篇文章</p>
      <p v-else class="p-sub">收藏的文章都在这里，点击标题可回看原文。</p>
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
        <div v-for="collection in collections" :key="collection.id" class="tl-card collection-card">
          <div class="tl-head">
            <b class="row-title" @click="viewCollection(collection.id)">{{ collection.title || '未命名文章' }}</b>
            <time>{{ formatDate(collection.createdAt) }}</time>
          </div>
          <p class="row-summary" @click="viewCollection(collection.id)">
            {{ collection.summary || '作者还没有填写摘要。' }}
          </p>
          <div class="tl-metrics">
            <span>✍ {{ collection.authorName || '匿名作者' }}</span>
            <span>◈ {{ collection.viewCount || 0 }} 阅读</span>
            <span>♡ {{ collection.likeCount || 0 }}</span>
            <span>☆ {{ collection.collectCount || 0 }}</span>
            <span class="tl-actions">
              <el-button link type="primary" @click="viewCollection(collection.id)"> 查看 </el-button>
              <el-button
                link
                type="danger"
                :loading="removingId === collection.id"
                @click="removeCollection(collection.id)"
              >
                取消收藏
              </el-button>
            </span>
          </div>
        </div>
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
import { WarningFilled } from '@element-plus/icons-vue'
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

.panel-head h2 {
  margin: 0 0 6px;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 900;
}
.p-sub {
  margin: 0 0 22px;
  font-size: 13px;
  color: var(--ink-faint);
}

/*
 * 列表自身滚动（配合 panel-card 锁定的内容区高度），
 * 让"我的收藏"标题始终固定在卡片顶部。
 */
.collections-list {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-bottom: 4px;
}

.collections-list > * {
  flex-shrink: 0;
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
  border: 1px dashed rgba(255, 138, 138, 0.35);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.04);
  text-align: center;
}

.state-card > .el-icon {
  font-size: 28px;
  color: var(--amber);
}

.state-card h4 {
  margin: 0;
  font-size: 16px;
  color: var(--ink);
}

.state-card p {
  margin: 0;
  color: var(--ink-faint);
  font-size: 13px;
}

/* ---------- 玻璃行卡（拷自原型 .tl-card） ---------- */
.tl-card {
  padding: 20px 22px;
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.11);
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
.row-title {
  cursor: pointer;
  overflow-wrap: anywhere;
}
.row-title:hover {
  color: var(--cyan);
}
.row-summary {
  font-size: 13px;
  color: var(--ink-dim);
  margin: 0 0 10px;
  line-height: 1.7;
  cursor: pointer;
}
.tl-metrics {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-faint);
}
.tl-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
}

:deep(.el-empty) {
  padding: 40px 0;
}

@media (max-width: 640px) {
  .tl-actions {
    width: 100%;
    margin-left: 0;
    justify-content: flex-end;
  }
}
</style>
