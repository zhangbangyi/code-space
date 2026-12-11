<!-- src/components/AuthorInfo.vue -->
<template>
  <div class="author-card glass">
    <div class="big-avatar">{{ author.name.charAt(0) }}</div>
    <h3>{{ author.name }}</h3>
    <p class="bio">{{ author.bio }}</p>
    <div class="author-stats">
      <div>
        <b class="num">{{ author.articlesCount }}</b>
        <small>文章</small>
      </div>
      <div>
        <b class="num">{{ author.followers }}</b>
        <small>关注者</small>
      </div>
    </div>
    <button type="button" class="btn-primary">＋ 关注作者</button>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const author = ref({
  name: '阿义有问题',
  avatar: 'https://p26-passport.byteacctimg.com/img/user-avatar/349270a573badebe73096ca0c5d88661~150x150.awebp',
  bio: '我是测试员，专注于前端开发和用户体验设计。',
  articlesCount: 10,
  followers: 10,
})
</script>

<style scoped>
/* ---------- 作者卡（原型 .author-card / .big-avatar / .author-stats） ---------- */
.author-card {
  padding: 26px;
  border-radius: var(--radius-md);
  text-align: center;
}

.big-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  margin: 0 auto 14px;
  display: grid;
  place-items: center;
  font-family: var(--font-latin);
  font-size: 26px;
  font-weight: 800;
  color: #0b0d1c;
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  border: 3px solid rgba(255, 255, 255, 0.4);
  box-shadow: 0 8px 26px rgba(255, 150, 180, 0.4);
}

.author-card h3 {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  margin: 0 0 4px;
  color: var(--ink);
}

.author-card .bio {
  font-size: 12.5px;
  color: var(--ink-faint);
  line-height: 1.7;
  margin: 0 0 16px;
}

.author-stats {
  display: flex;
  justify-content: center;
  gap: 22px;
  margin-bottom: 18px;
}

.author-stats div b {
  font-family: var(--font-latin);
  font-size: 19px;
  font-weight: 600;
  color: var(--ink);
}

.author-stats div small {
  display: block;
  font-size: 11px;
  color: var(--ink-faint);
  margin-top: 2px;
}

/* 主按钮：原型渐变胶囊 */
.btn-primary {
  width: 100%;
  justify-content: center;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 24px;
  border-radius: 999px;
  border: none;
  cursor: pointer;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet) 70%, var(--magenta));
  background-size: 160% 100%;
  box-shadow: 0 6px 24px rgba(120, 160, 255, 0.4);
  transition: all 0.35s;
}

.btn-primary:hover {
  background-position: 90% 0;
  transform: translateY(-2px);
  box-shadow: 0 10px 32px rgba(150, 130, 255, 0.55);
}
</style>
