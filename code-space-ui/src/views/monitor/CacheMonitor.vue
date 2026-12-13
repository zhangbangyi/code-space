<template>
  <div class="monitor-grid page-container">
    <div class="col">
      <div class="metric-grid">
        <div class="metric-card">
          <small>每秒命令数 (QPS)</small>
          <div class="val">{{ info.instantaneous_ops_per_sec || 0 }}</div>
        </div>
        <div class="metric-card">
          <small>总命令数</small>
          <div class="val">{{ info.total_commands_processed || 0 }}</div>
        </div>
        <div class="metric-card">
          <small>当前连接数</small>
          <div class="val">{{ info.connected_clients || 0 }}</div>
        </div>
        <div class="metric-card">
          <small>缓存键数量</small>
          <div class="val">{{ dbSize || 0 }}</div>
        </div>
      </div>

      <div class="m-card glass">
        <h2>
          <span class="live-dot"></span>
          高频命令调用统计
          <el-button class="refresh-btn" size="small" type="primary" :loading="loading" @click="fetchData">
            刷新
          </el-button>
        </h2>
        <div v-if="topCommands.length > 0" class="bar-chart">
          <div v-for="cmd in topCommands" :key="cmd.name" class="bar-row">
            <span class="b-name">{{ cmd.name }}</span>
            <div class="b-track">
              <div class="b-fill" :style="{ width: cmd.pct + '%' }"></div>
            </div>
            <span class="b-val">{{ cmd.label }}</span>
          </div>
        </div>
        <el-empty v-else-if="!loading" description="暂无命令统计信息" />
      </div>
    </div>

    <div class="col">
      <div class="m-card glass">
        <h2><span class="live-dot"></span>Redis 基础信息</h2>
        <div class="desc-list">
          <div class="desc-item">
            <small>REDIS VERSION</small>
            <b>{{ info.redis_version || 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>运行时长 (UPTIME)</small>
            <b>{{ info.uptime_in_seconds ? formatUptime(info.uptime_in_seconds) : 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>当前连接数</small>
            <b>{{ info.connected_clients || 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>内存使用</small>
            <b>{{ info.used_memory_human || 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>内存峰值</small>
            <b>{{ info.used_memory_peak_human || 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>运行模式</small>
            <b>{{ info.redis_mode === 'standalone' ? '单机模式' : info.redis_mode || 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>节点角色</small>
            <b>{{ info.role === 'master' ? '主节点' : info.role || 'N/A' }}</b>
          </div>
          <div class="desc-item">
            <small>TCP PORT</small>
            <b>{{ info.tcp_port || 'N/A' }}</b>
          </div>
        </div>
      </div>

      <div class="m-card glass">
        <h2>命令调用占比</h2>
        <div v-loading="chartLoading" class="chart-box">
          <div v-if="commandStats.length > 0" ref="chartRef" class="pie-chart"></div>
          <el-empty v-else description="暂无命令统计信息" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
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

// 高频命令条形图：按调用量降序取前 6 条
const topCommands = computed(() => {
  const list = [...commandStats.value]
    .sort((a, b) => (parseInt(b.value) || 0) - (parseInt(a.value) || 0))
    .slice(0, 6)
  const max = Math.max(...list.map((s) => parseInt(s.value) || 0), 1)
  const fmt = (n) => (n >= 1000 ? (n / 1000).toFixed(1) + 'k' : String(n))
  return list.map((s) => {
    const n = parseInt(s.value) || 0
    return { name: s.name, pct: Math.round((n / max) * 100), label: fmt(n) }
  })
})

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

// 渲染饼图（暗色适配：文字淡色、背景透明、分隔线用底色）
const renderChart = (list) => {
  chartLoading.value = true
  // 确保 DOM 已更新后再初始化图表
  setTimeout(() => {
    if (!chartRef.value) {
      chartLoading.value = false
      return
    }

    const chart = echarts.init(chartRef.value)
    const top10 = list.slice(0, 10) // 取前10

    // 如果没有数据，显示空状态
    if (top10.length === 0) {
      chart.clear()
      chartLoading.value = false
      return
    }

    chart.setOption({
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'item',
        formatter: '{a} <br/>{b}: {c} ({d}%)',
        backgroundColor: 'rgba(22, 25, 50, 0.92)',
        borderColor: 'rgba(255, 255, 255, 0.14)',
        textStyle: { color: 'rgba(238, 240, 255, 0.62)' },
      },
      legend: {
        bottom: '1%',
        type: 'scroll',
        textStyle: { color: 'rgba(238, 240, 255, 0.62)' },
        inactiveColor: 'rgba(238, 240, 255, 0.38)',
        pageTextStyle: { color: 'rgba(238, 240, 255, 0.38)' },
      },
      series: [
        {
          name: '调用次数',
          type: 'pie',
          radius: ['40%', '70%'],
          avoidLabelOverlap: false,
          itemStyle: {
            borderRadius: 10,
            borderColor: '#0b0d1c',
            borderWidth: 2,
          },
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: '14', color: 'rgba(238, 240, 255, 0.62)' },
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
/* ===== 缓存监控（对齐原型 #p-cache）===== */
.monitor-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(0, 0.9fr);
  gap: 24px;
  align-items: start;
  padding-top: 44px;
  padding-bottom: 40px;
}

.col {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.m-card {
  padding: 26px 28px;
  border-radius: var(--radius-lg);
}

.m-card h2 {
  font-family: var(--font-display);
  font-size: 19px;
  font-weight: 900;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.m-card h2 .live-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--mint);
  box-shadow: 0 0 10px var(--mint);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  50% {
    opacity: 0.4;
  }
}

.refresh-btn {
  margin-left: auto;
}

.desc-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.desc-item {
  padding: 14px 18px;
  border-radius: var(--radius-sm);
  background: var(--surface);
  border: 1px solid var(--glass-edge);
}

.desc-item small {
  display: block;
  font-size: 11.5px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
  margin-bottom: 5px;
  letter-spacing: 0.08em;
}

.desc-item b {
  font-size: 14.5px;
  font-weight: 600;
}

.metric-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-bottom: 26px;
}

.metric-card {
  padding: 20px 22px;
  border-radius: var(--radius-md);
  background: var(--glass);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--blur));
  -webkit-backdrop-filter: blur(var(--blur));
  box-shadow: var(--shadow-glass), inset 0 1px 0 rgba(255, 255, 255, 0.13);
}

.metric-card small {
  font-size: 12px;
  color: var(--ink-faint);
}

.metric-card .val {
  font-family: var(--font-latin);
  font-size: 30px;
  font-weight: 700;
  margin: 4px 0 2px;
}

.bar-chart {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.bar-row {
  display: grid;
  grid-template-columns: 86px 1fr 60px;
  gap: 12px;
  align-items: center;
  font-size: 12.5px;
}

.bar-row .b-name {
  font-family: var(--font-mono);
  color: var(--ink-dim);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bar-row .b-track {
  height: 10px;
  border-radius: 999px;
  background: var(--warm-100);
  overflow: hidden;
}

.bar-row .b-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, var(--cyan), var(--violet));
  box-shadow: 0 0 12px var(--brand-glow);
}

.bar-row:nth-child(2) .b-fill {
  background: linear-gradient(90deg, var(--violet), var(--magenta));
}

.bar-row:nth-child(3) .b-fill {
  background: linear-gradient(90deg, var(--magenta), var(--amber));
}

.bar-row:nth-child(4) .b-fill {
  background: linear-gradient(90deg, var(--amber), var(--mint));
}

.bar-row:nth-child(5) .b-fill {
  background: linear-gradient(90deg, var(--mint), var(--cyan));
}

.bar-row .b-val {
  font-family: var(--font-mono);
  color: var(--ink-faint);
  text-align: right;
}

.pie-chart {
  width: 100%;
  height: 340px;
}

/* fit 模式：左右两列各自内部滚动（对齐原型 body.fit #p-cache） */
:global(html.fit) .page-view .monitor-grid {
  display: grid;
  align-items: stretch;
}

:global(html.fit) .page-view .monitor-grid > div {
  min-height: 0;
  overflow-y: auto;
}

@media (max-width: 1020px) {
  .monitor-grid {
    grid-template-columns: 1fr;
    gap: 36px;
  }
}
</style>
