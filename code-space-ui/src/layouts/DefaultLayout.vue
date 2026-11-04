<template>
  <div class="app-shell">
    <main class="app-main">
      <router-view v-slot="{ Component }">
        <!--
         * 这里不用 out-in 过渡：它把新页面的挂载排在旧页面离场动画之后，而离场动画依赖
         * requestAnimationFrame 与 transitionend。标签页被后台节流、或在 0.18s 内连点后退
         * 打断动画时 done 回调不再触发，出口会一直空着，只能刷新恢复（表现为进出文章页空白）。
         * 改成换 key 重挂载 + CSS animation：动画没播放时元素也保持可见的默认态。
         -->
        <div :key="route.path" class="page-view">
          <component :is="Component" />
        </div>
      </router-view>
    </main>
    <footer class="site-footer page-container">
      <span>CodeSpace · 记录每一次思考</span>
      <button type="button" @click="scrollTop">回到顶部 ↑</button>
    </footer>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'

const route = useRoute()
const scrollTop = () => window.scrollTo({ top: 0, behavior: 'smooth' })
</script>

<style scoped>
.app-shell {
  min-height: 100%;
}
.app-main {
  min-height: calc(100vh - 60px);
}
.site-footer {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 26px 0 34px;
  color: var(--muted);
  font-size: 13px;
}
.site-footer button {
  border: 0;
  color: var(--brand);
  background: transparent;
  cursor: pointer;
}
.page-view {
  /*
   * 只位移、不淡入：隐藏/被节流的标签页会把动画冻结在第 0 帧，
   * 一旦 from 里写了 opacity: 0，页面就整块看不见（又回到"空白只能刷新"）。
   * 位移冻结最多偏 8px，内容始终可读，动画恢复播放即自动归位。
   */
  animation: page-in 0.22s ease;
}
@keyframes page-in {
  from {
    transform: translateY(8px);
  }
}
@media (prefers-reduced-motion: reduce) {
  .page-view {
    animation: none;
  }
}
@media (max-width: 700px) {
  .site-footer {
    padding: 22px 0 28px;
  }
}
</style>
