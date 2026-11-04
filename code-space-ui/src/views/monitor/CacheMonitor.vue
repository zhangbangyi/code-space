<template>
  <div class="cache-monitor">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>Redis 缓存监控</span>
          <el-button type="primary" :loading="loading" @click="fetchData">刷新</el-button>
        </div>
      </template>

      <!-- 基础信息 -->
      <el-descriptions :column="2" border>
        <el-descriptions-item label="Redis 版本">
          {{ info.redis_version || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="运行模式">
          {{ info.redis_mode === 'standalone' ? '单机模式' : info.redis_mode || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="运行时间">
          {{ info.uptime_in_seconds ? formatUptime(info.uptime_in_seconds) : 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="端口">
          {{ info.tcp_port || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="连接数">
          {{ info.connected_clients || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="角色">
          {{ info.role === 'master' ? '主节点' : info.role || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="内存使用">
          {{ info.used_memory_human || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="内存峰值">
          {{ info.used_memory_peak_human || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="键数量">
          {{ dbSize || 'N/A' }}
        </el-descriptions-item>
        <el-descriptions-item label="操作系统">
          {{ info.os || 'N/A' }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 性能指标 -->
      <el-row :gutter="20" style="margin-top: 20px">
        <el-col :span="8">
          <el-card class="stat-card">
            <div class="stat-item">
              <div class="stat-label">总连接数</div>
              <div class="stat-value">{{ info.total_connections_received || 0 }}</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-card">
            <div class="stat-item">
              <div class="stat-label">总命令数</div>
              <div class="stat-value">{{ info.total_commands_processed || 0 }}</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-card">
            <div class="stat-item">
              <div class="stat-label">每秒命令数</div>
              <div class="stat-value">{{ info.instantaneous_ops_per_sec || 0 }}</div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 命令调用统计（饼图） -->
      <div v-loading="chartLoading" class="chart-container" style="margin-top: 20px">
        <h4>高频命令调用统计</h4>
        <div v-if="commandStats.length > 0" ref="chartRef" style="width: 100%; height: 400px"></div>
        <el-empty v-else description="暂无命令统计信息" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { getCacheInfo } from '@/api/cache'

/**
 * Redis 基础信息
 * @type {import('vue').Ref<import('@/api/cache').RedisInfo>}
 */
const info = ref({})
const dbSize = ref(0)
const chartRef = ref(null)
const loading = ref(false)
const chartLoading = ref(false)
/** @type {import('vue').Ref<import('@/api/cache').CommandStat[]>} */
const commandStats = ref([])

// 格式化运行时间
const formatUptime = (seconds) => {
  const sec = parseInt(seconds)
  if (sec < 60) return `${sec}秒`
  if (sec < 3600) return `${Math.floor(sec / 60)}分钟`
  if (sec < 86400) return `${Math.floor(sec / 3600)}小时${Math.floor((sec % 3600) / 60)}分钟`

  const days = Math.floor(sec / 86400)
  const hours = Math.floor((sec % 86400) / 3600)
  return `${days}天 ${hours}小时`
}

// 获取数据
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getCacheInfo()
    const data = res.data.data
    info.value = data.info || {}
    dbSize.value = data.dbSize || 0
    commandStats.value = data.commandStats || []

    // 渲染饼图
    renderChart(data.commandStats || [])
  } catch (error) {
    console.error('获取缓存信息失败', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// 渲染饼图
const renderChart = (list) => {
  chartLoading.value = true
  // 确保 DOM 已更新后再初始化图表
  setTimeout(() => {
    if (!chartRef.value) return

    const chart = echarts.init(chartRef.value)
    const top10 = list.slice(0, 10) // 取前10

    // 如果没有数据，显示空状态
    if (top10.length === 0) {
      chart.clear()
      chartLoading.value = false
      return
    }

    chart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{a} <br/>{b}: {c} ({d}%)',
      },
      legend: {
        bottom: '1%',
        type: 'scroll',
      },
      series: [
        {
          name: '调用次数',
          type: 'pie',
          radius: ['40%', '70%'],
          avoidLabelOverlap: false,
          itemStyle: {
            borderRadius: 10,
            borderColor: '#fff',
            borderWidth: 2,
          },
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: '14' },
          },
          data: top10.map((item) => ({
            name: item.name,
            value: parseInt(item.value) || 0,
          })),
        },
      ],
    })

    chartLoading.value = false
  }, 0)
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.cache-monitor {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart-container {
  background: #fff;
  padding: 15px;
  border-radius: 8px;
}

.stat-card {
  :deep(.el-card__body) {
    padding: 15px;
  }
}

.stat-item {
  text-align: center;
}

.stat-label {
  font-size: 14px;
  color: #666;
  margin-bottom: 5px;
}

.stat-value {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}
</style>
