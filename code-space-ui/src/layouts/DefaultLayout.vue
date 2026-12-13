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
    <!-- 胶囊页脚：与导航胶囊同宽同质地，链接与导航一致 -->
    <footer class="site-footer">
      <button type="button" class="foot-logo" @click="go('/layout/articleHome')">
        <span class="foot-mark">C</span>
        <span class="foot-logo-text"><b>CodeSpace</b><small>NARRATIVE BLOG</small></span>
      </button>
      <nav class="foot-links" aria-label="页脚导航">
        <button type="button" @click="go('/layout/articleHome')">首页</button>
        <button type="button" @click="go('/layout/articles')">全部文章</button>
        <button type="button" @click="go('/userCenter')">创作中心</button>
        <button type="button" @click="go('/layout/customerService')">AI 助手</button>
        <button type="button" @click="go('/layout/message')">聊天室</button>
        <button type="button" @click="go('/user/userInfoDetaile')">个人资料</button>
      </nav>
      <small>© 2026 CodeSpace · 记录每一次思考</small>
    </footer>
  </div>
</template>

<script setup>
import { onBeforeUnmount, watchEffect } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const go = (path) => router.push(path)

/* 除首页外启用全窗口 fit 模式（与原型一致）：整页锁定一屏，内部滚动 */
watchEffect(() => {
  document.documentElement.classList.toggle('fit', route.name !== 'ArticleHome')
})
onBeforeUnmount(() => document.documentElement.classList.remove('fit'))
</script>

<style scoped>
.app-shell {
  /* 导航由 #app-shell 的 padding-top（--header-offset）让位，这里占满剩余视口：
     flex 纵向 + .app-main flex:1，短内容页页脚贴底且整页恰好一屏、不出滚动条 */
  min-height: calc(100vh - var(--header-offset));
  display: flex;
  flex-direction: column;
}
.app-main {
  /* 旧实现写死 min-height: calc(100vh - 60px)，与 84px 导航占位叠加后
     任何页面都必然溢出约 100px，是右侧滚动条问题的根因，已移除 */
  flex: 1;
}
/* 胶囊页脚：与导航胶囊同宽、同玻璃质地 */
.site-footer {
  flex-shrink: 0;
  width: min(1200px, 92vw);
  margin: 14px auto 16px;
  padding: 12px 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--glass-border);
  -webkit-backdrop-filter: blur(24px) saturate(170%);
  backdrop-filter: blur(24px) saturate(170%);
  box-shadow:
    0 18px 50px rgba(4, 6, 20, 0.45),
    inset 0 1px 0 rgba(255, 255, 255, 0.15);
}
.foot-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0;
  border: 0;
  color: var(--ink);
  background: transparent;
  cursor: pointer;
}
.foot-mark {
  display: inline-grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 11px;
  color: #0b0d1c;
  background: conic-gradient(from 210deg, var(--cyan), var(--violet), var(--magenta), var(--amber), var(--cyan));
  box-shadow:
    0 4px 18px rgba(167, 139, 255, 0.5),
    inset 0 0 0 1.5px rgba(255, 255, 255, 0.35);
  font: 800 14px var(--font-latin);
}
.foot-logo-text {
  text-align: left;
  line-height: 1.15;
}
.foot-logo-text b {
  display: block;
  font: 700 15px var(--font-latin);
}
.foot-logo-text small {
  display: block;
  font: 500 9px var(--font-mono);
  letter-spacing: 0.28em;
  color: var(--ink-faint);
}
.foot-links {
  display: flex;
  gap: 22px;
  flex-wrap: wrap;
}
.foot-links button {
  padding: 0;
  border: 0;
  color: var(--ink-faint);
  background: transparent;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.3s;
}
.foot-links button:hover {
  color: var(--cyan);
}
.site-footer > small {
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11.5px;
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
    border-radius: 20px;
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
  .foot-links {
    gap: 14px;
  }
}
</style>
