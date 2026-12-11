<template>
  <div class="login-wrap page-container">
    <div class="login-card glass">
      <div class="login-form">
        <router-link class="logo" to="/layout/articleHome">
          <span class="logo-mark">C</span>
          <span><b>CodeSpace</b></span>
        </router-link>
        <h1>欢迎来到个人博客</h1>
        <p class="sub">登录后即可创作文章、收藏内容，并与社区互动。</p>

        <div class="auth-tabs">
          <button :class="{ active: !isRegisterMode }" @click="switchToLogin">登录</button>
          <button :class="{ active: isRegisterMode }" @click="switchToRegister">注册</button>
        </div>

        <el-form
          v-if="isRegisterMode"
          ref="registerFormRef"
          :model="registerForm"
          :rules="registerRules"
          class="auth-form"
          @submit.prevent
        >
          <el-form-item prop="authorName" class="field">
            <label class="g-label">昵称</label>
            <el-input v-model="registerForm.authorName" placeholder="读者将看到的昵称" size="large" />
          </el-form-item>
          <el-form-item prop="username" class="field">
            <label class="g-label">用户名</label>
            <el-input v-model="registerForm.username" placeholder="username" size="large" />
          </el-form-item>
          <el-form-item prop="password" class="field">
            <label class="g-label">密码</label>
            <el-input
              v-model="registerForm.password"
              placeholder="••••••••"
              type="password"
              size="large"
              show-password
            />
          </el-form-item>
          <el-form-item prop="email" class="field">
            <label class="g-label">邮箱</label>
            <el-input v-model="registerForm.email" placeholder="name@example.com" type="email" size="large" />
          </el-form-item>
          <el-button type="primary" size="large" class="login-btn" @click="submitForm(registerFormRef)">
            注 册 →
          </el-button>
          <p class="switch-tip">已有账号？<a @click="switchToLogin">立即登录</a></p>
        </el-form>

        <el-form v-else ref="loginFormRef" :model="loginForm" :rules="loginRules" class="auth-form" @submit.prevent>
          <el-form-item prop="username" class="field">
            <label class="g-label">用户名 / 邮箱</label>
            <el-input v-model="loginForm.username" placeholder="username 或 name@example.com" size="large" />
          </el-form-item>
          <el-form-item prop="password" class="field">
            <label class="g-label">密码</label>
            <el-input
              v-model="loginForm.password"
              placeholder="••••••••"
              type="password"
              size="large"
              show-password
            />
          </el-form-item>
          <div class="form-row">
            <a @click="forgotPwd">忘记密码？</a>
          </div>
          <el-button type="primary" size="large" class="login-btn" @click="submitForm(loginFormRef)">
            登 录 →
          </el-button>
          <p class="switch-tip">
            还没有账号？<a @click="switchToRegister">立即注册</a> ·
            <router-link to="/layout/articleHome">先随便逛逛</router-link>
          </p>
        </el-form>
      </div>

      <div class="login-side">
        <div class="side-quote">
          <h2>把每一段思考，<br />都写成<span class="grad">值得被读到的故事</span></h2>
          <p>CodeSpace 是为创作者打造的个人博客工作台，用编辑视角重新组织技术与生活。</p>
          <div class="side-feats">
            <span><i>✍️</i> 创作文章 · 富文本与 Markdown 双编辑器</span>
            <span><i>⭐</i> 收藏内容 · 建立你自己的灵感库</span>
            <span><i>💬</i> 互动交流 · 评论、聊天室与 AI 问答</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import router from '@/router'
import { useAuthStore } from '@/stores/authStore'
import { login, register } from '@/api/auth'

const isRegisterMode = ref(false)
const registerFormRef = ref<FormInstance>()
const loginFormRef = ref<FormInstance>()
const authStore = useAuthStore()
const route = useRoute()

const registerForm = reactive({
  username: '',
  password: '',
  email: '',
  authorName: '',
})

const loginForm = reactive({
  username: '',
  password: '',
})

const registerRules = reactive<FormRules>({
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  authorName: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [{ required: true, type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }],
})

const loginRules = reactive<FormRules>({
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
})

const submitForm = async (formEl: FormInstance | undefined) => {
  if (!formEl) return

  await formEl.validate(async (valid) => {
    if (!valid) return

    if (isRegisterMode.value) {
      const res = await register(registerForm)
      if (res.data.code === 200) {
        ElMessage.success('注册成功')
        isRegisterMode.value = false
      } else {
        ElMessage.error(`注册失败：${res.data.msg}`)
      }
      return
    }

    const res = await login(loginForm)
    if (res.data.code === 200) {
      authStore.setToken(res.data.data)
      const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/layout/articleHome'
      await router.push(redirect)
      nextTick(() => ElMessage.success('登录成功'))
      return
    }

    ElMessage.error(`登录失败：${res.data.msg}`)
  })
}

const forgotPwd = () => {
  ElMessage.info('忘记密码功能待实现')
}

const switchToLogin = () => {
  isRegisterMode.value = false
}

const switchToRegister = () => {
  isRegisterMode.value = true
}
</script>

<style scoped>
/* ===== 登录页（对齐原型 #p-userLogin）===== */
.login-wrap {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding-top: 40px;
  padding-bottom: 40px;
}

.login-card {
  width: min(960px, 94vw);
  max-height: 100vh;
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  border-radius: var(--radius-lg);
  overflow-x: hidden;
  overflow-y: auto;
}

.login-form {
  padding: 52px 48px;
}

.login-form h1 {
  font-family: var(--font-display);
  font-size: 32px;
  font-weight: 900;
  margin: 14px 0 6px;
}

.login-form p.sub {
  color: var(--ink-dim);
  font-size: 14px;
  margin-bottom: 30px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--ink);
  width: max-content;
}

.logo-mark {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  flex: none;
  display: grid;
  place-items: center;
  background: conic-gradient(from 210deg, var(--cyan), var(--violet), var(--magenta), var(--amber), var(--cyan));
  box-shadow: 0 4px 18px rgba(167, 139, 255, 0.5), inset 0 0 0 1.5px rgba(255, 255, 255, 0.35);
  font-family: var(--font-latin);
  font-weight: 800;
  font-size: 15px;
  color: var(--bg-deep);
}

.logo b {
  font-family: var(--font-latin);
  font-size: 19px;
  letter-spacing: 0.02em;
  font-weight: 700;
}

.auth-tabs {
  display: flex;
  gap: 6px;
  background: var(--glass-soft);
  border: 1px solid var(--glass-edge);
  padding: 5px;
  border-radius: 999px;
  margin-bottom: 26px;
  width: max-content;
}

.auth-tabs button {
  border: none;
  background: none;
  color: var(--ink-dim);
  font-family: var(--font-body);
  font-size: 13.5px;
  padding: 8px 22px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.3s;
}

.auth-tabs button.active {
  background: linear-gradient(120deg, var(--cyan), var(--violet));
  color: var(--bg-deep);
  font-weight: 600;
}

/* 玻璃表单：el-input 配色全局已暗色适配，这里补结构与圆角/间距 */
.g-label {
  display: block;
  font-size: 13px;
  color: var(--ink-dim);
  margin-bottom: 8px;
  font-weight: 500;
}

.field {
  margin-bottom: 18px;
}

.auth-form :deep(.el-form-item__content) {
  display: block;
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: var(--radius-sm);
  padding: 2px 14px;
}

.form-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: var(--ink-faint);
  margin: 4px 0 20px;
}

.form-row a {
  color: var(--cyan);
  text-decoration: none;
  cursor: pointer;
}

.login-btn {
  width: 100%;
  justify-content: center;
  height: 46px;
}

.switch-tip {
  text-align: center;
  font-size: 13.5px;
  color: var(--ink-faint);
  margin-top: 22px;
}

.switch-tip a {
  color: var(--cyan);
  text-decoration: none;
  cursor: pointer;
}

.login-side {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: 44px;
  background: linear-gradient(150deg, rgba(167, 139, 255, 0.24), rgba(89, 227, 255, 0.12) 50%, rgba(255, 122, 217, 0.2));
  border-left: 1px solid var(--glass-border);
}

.login-side::before {
  content: '';
  position: absolute;
  width: 300px;
  height: 300px;
  border-radius: 50%;
  right: -110px;
  top: -90px;
  background: radial-gradient(circle, rgba(255, 196, 107, 0.55), transparent 70%);
  filter: blur(20px);
  animation: floaty 8s ease-in-out infinite;
}

.login-side::after {
  content: '';
  position: absolute;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  left: -80px;
  bottom: 20%;
  background: radial-gradient(circle, rgba(89, 227, 255, 0.4), transparent 70%);
  filter: blur(18px);
  animation: floaty 9s ease-in-out 1.2s infinite;
}

@keyframes floaty {
  50% {
    transform: translateY(-12px);
  }
}

.side-quote {
  position: relative;
  z-index: 1;
}

.side-quote h2 {
  font-family: var(--font-display);
  font-size: 27px;
  font-weight: 900;
  line-height: 1.5;
  margin-bottom: 14px;
}

.side-quote h2 .grad {
  background: linear-gradient(100deg, var(--cyan), var(--magenta));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.side-quote p {
  color: var(--ink-dim);
  font-size: 14px;
  margin-bottom: 22px;
}

.side-feats {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.side-feats span {
  display: inline-flex;
  gap: 10px;
  align-items: center;
  font-size: 13.5px;
  color: var(--ink-dim);
  padding: 9px 15px;
  border-radius: var(--radius-sm);
  background: var(--glass-strong);
  border: 1px solid var(--glass-border);
  width: max-content;
}

.side-feats i {
  font-style: normal;
  font-size: 15px;
}

@media (max-width: 1020px) {
  .login-card {
    grid-template-columns: 1fr;
    gap: 36px;
  }
}
</style>
