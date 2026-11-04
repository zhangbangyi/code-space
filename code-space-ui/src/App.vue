<template>
  <div id="app-shell" :class="{ 'app-with-header': showHeader }">
    <!-- 氛围光层：玻璃表面的模糊来源，固定铺满视口且不响应交互 -->
    <div class="ambient" aria-hidden="true">
      <span class="ambient__blob ambient__blob--one"></span>
      <span class="ambient__blob ambient__blob--two"></span>
      <span class="ambient__blob ambient__blob--three"></span>
      <span class="ambient__blob ambient__blob--four"></span>
    </div>
    <NavHeader v-if="showHeader" />
    <router-view></router-view>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import NavHeader from '@/layouts/NavHeader.vue'

const route = useRoute()
// 登录页为整屏独立卡片，不显示导航栏；其余页面统一保留
const showHeader = computed(() => route.name !== 'UserLogin')
</script>

<style scoped>
#app-shell {
  min-height: 100vh;
}
</style>
