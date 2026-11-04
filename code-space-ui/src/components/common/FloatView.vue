<template>
  <div class="float-view">
    <!-- 悬浮按钮或浮动内容 -->
    <div class="float-content">
      <slot>
        <!-- 默认内容：可以是客服、反馈或其他浮动功能 -->
        <div class="float-button" @click="$emit('click')">
          <span>💬</span>
        </div>
      </slot>
    </div>
  </div>
</template>

<script setup>
// 悬浮视图组件
// 用于展示浮动按钮、客服入口、反馈入口等功能
defineEmits(['click'])
</script>

<style scoped>
.float-view {
  position: fixed;
  bottom: 40px;
  right: 40px;
  z-index: 1000;
}

.float-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.float-button {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 1px solid var(--glass-border);
  background: var(--glass-strong);
  -webkit-backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: var(--glass-shadow);
  transition: all 0.3s ease;
  font-size: 24px;
}

.float-button:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 22px -8px var(--brand-glow);
}

.float-button:active {
  transform: scale(0.95);
}

/* 移动端适配 */
@media (max-width: 768px) {
  .float-view {
    bottom: 20px;
    right: 20px;
  }

  .float-button {
    width: 48px;
    height: 48px;
    font-size: 20px;
  }
}
</style>
