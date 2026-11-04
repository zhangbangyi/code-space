<template>
  <div class="user-login">
    <div class="login-container">
      <div class="form-wrapper">
        <div class="form-header">
          <div class="logo">
            <img src="/src/assets/images/logo.jpg" alt="Logo" />
            <h2>CodeSpace</h2>
          </div>
          <h1>{{ isRegisterMode ? '欢迎注册' : '欢迎登录' }}</h1>
          <p class="subtitle">
            {{ isRegisterMode ? '创建账号，开始分享你的内容' : '登录后继续浏览与创作' }}
          </p>
        </div>

        <div v-if="isRegisterMode" class="form-content">
          <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" class="auth-form">
            <el-form-item prop="username">
              <el-input v-model="registerForm.username" placeholder="请输入用户名" size="large" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="registerForm.password"
                placeholder="请输入密码"
                type="password"
                size="large"
                :prefix-icon="Lock"
                show-password
              />
            </el-form-item>
            <el-form-item prop="authorName">
              <el-input
                v-model="registerForm.authorName"
                placeholder="请输入昵称"
                size="large"
                :prefix-icon="UserFilled"
              />
            </el-form-item>
            <el-form-item prop="email">
              <el-input
                v-model="registerForm.email"
                placeholder="请输入邮箱"
                type="email"
                size="large"
                :prefix-icon="Message"
              />
            </el-form-item>
            <el-form-item class="form-actions">
              <el-button type="primary" size="large" class="submit-btn" @click="submitForm(registerFormRef)">
                注册账号
              </el-button>
            </el-form-item>
            <div class="form-footer">
              <p>
                已有账号？
                <el-button type="primary" link @click="switchToLogin">立即登录</el-button>
              </p>
            </div>
          </el-form>
        </div>

        <div v-else class="form-content">
          <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" class="auth-form">
            <el-form-item prop="username">
              <el-input v-model="loginForm.username" placeholder="请输入用户名" size="large" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                placeholder="请输入密码"
                type="password"
                size="large"
                :prefix-icon="Lock"
                show-password
              />
            </el-form-item>
            <el-form-item class="form-actions">
              <el-button type="primary" size="large" class="submit-btn" @click="submitForm(loginFormRef)">
                登录账号
              </el-button>
            </el-form-item>
            <div class="form-footer">
              <div class="footer-links">
                <el-button type="primary" link @click="forgotPwd">忘记密码</el-button>
                <el-button type="primary" link @click="switchToRegister">还没有账号？立即注册</el-button>
              </div>
            </div>
          </el-form>
        </div>
      </div>

      <div class="illustration-wrapper">
        <div class="illustration-content">
          <h3>欢迎来到个人博客</h3>
          <p>记录知识、沉淀经验、连接更多同好</p>
          <div class="features">
            <div class="feature-item">
              <el-icon><Edit /></el-icon>
              <span>创作文章</span>
            </div>
            <div class="feature-item">
              <el-icon><ChatLineRound /></el-icon>
              <span>互动交流</span>
            </div>
            <div class="feature-item">
              <el-icon><Star /></el-icon>
              <span>收藏内容</span>
            </div>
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
import { Edit, ChatLineRound, Star, User, Lock, UserFilled, Message } from '@element-plus/icons-vue'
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
.user-login {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  /* 交给根组件的氛围光层：登录页不再自带渐变，避免与全站玻璃主题两套语言 */
  background: transparent;
  padding: 20px;
}

.login-container {
  display: flex;
  width: min(960px, 100%);
  min-height: 650px;
  border: 1px solid var(--glass-border);
  background: var(--glass-strong);
  -webkit-backdrop-filter: blur(24px) saturate(var(--glass-saturate));
  backdrop-filter: blur(24px) saturate(var(--glass-saturate));
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 30px 70px -30px rgba(28, 25, 23, 0.4);
}

.form-wrapper,
.illustration-wrapper {
  flex: 1;
  padding: 40px;
}

.form-wrapper {
  display: flex;
  flex-direction: column;
}

.form-header {
  text-align: center;
  margin-bottom: 28px;
}

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 16px;
}

.logo img {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  object-fit: cover;
}

.subtitle {
  color: #6b7280;
  font-size: 14px;
}

.form-content {
  flex: 1;
}

.auth-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: 999px;
  padding: 6px 18px;
}

.form-actions {
  margin-top: 24px;
}

.submit-btn {
  width: 100%;
  border: none;
  border-radius: 999px;
  height: 46px;
  /* 与全站品牌色一致：不再使用蓝紫渐变 */
  background: linear-gradient(135deg, var(--brand) 0%, var(--brand-dark) 100%);
}

.form-footer {
  text-align: center;
}

.footer-links {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.illustration-wrapper {
  background:
    radial-gradient(circle at top, var(--brand-wash), transparent 46%),
    linear-gradient(135deg, var(--navy) 0%, var(--brand-600) 100%);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.illustration-content h3 {
  font-size: 28px;
  margin-bottom: 14px;
}

.illustration-content p {
  opacity: 0.9;
  margin-bottom: 32px;
}

.features {
  display: grid;
  gap: 16px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
}

@media (max-width: 768px) {
  .login-container {
    flex-direction: column;
    min-height: auto;
  }

  .illustration-wrapper {
    display: none;
  }
}
</style>
