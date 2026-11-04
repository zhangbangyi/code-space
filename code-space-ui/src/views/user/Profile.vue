<template>
  <div class="profile-page page-container">
    <section class="profile-cover">
      <div class="cover-shape"></div>
      <div class="profile-intro">
        <el-avatar :size="84" :src="form.avatar">{{ avatarText }}</el-avatar>
        <div class="profile-identity">
          <p class="eyebrow">YOUR PROFILE</p>
          <h1 :class="{ placeholder: !form.authorName }">{{ form.authorName || '完善你的个人资料' }}</h1>
          <div v-if="form.username || form.email" class="identity-meta">
            <span v-if="form.username" class="identity-item"
              ><el-icon><User /></el-icon>@{{ form.username }}</span
            >
            <span v-if="form.email" class="identity-item"
              ><el-icon><Message /></el-icon>{{ form.email }}</span
            >
          </div>
          <p v-else class="identity-empty">添加邮箱，让社区更容易联系到你</p>
        </div>
      </div>
    </section>

    <section class="profile-layout">
      <div class="profile-card">
        <div class="section-heading">
          <div>
            <p class="eyebrow">PROFILE DETAILS</p>
            <h2>个人资料</h2>
          </div>
          <el-tag v-if="saved" type="success">已保存</el-tag>
        </div>

        <el-skeleton v-if="loading" :rows="8" animated />
        <el-form v-else ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="save">
          <div class="avatar-editor">
            <el-avatar :size="74" :src="form.avatar">{{ avatarText }}</el-avatar>
            <div class="avatar-actions">
              <el-upload
                :show-file-list="false"
                :http-request="uploadAvatar"
                :before-upload="beforeAvatarUpload"
                accept="image/png,image/jpeg,image/webp"
              >
                <el-button plain>上传头像</el-button>
              </el-upload>
              <el-button v-if="form.avatar" link type="danger" @click="removeAvatar">移除头像</el-button>
              <small>支持 JPG、PNG、WebP，最大 2MB</small>
            </div>
          </div>

          <div class="form-grid">
            <el-form-item label="昵称" prop="authorName"
              ><el-input v-model="form.authorName" maxlength="50" show-word-limit placeholder="读者将看到的昵称"
            /></el-form-item>
            <el-form-item label="邮箱" prop="email"
              ><el-input v-model="form.email" maxlength="100" placeholder="name@example.com"
            /></el-form-item>
            <el-form-item label="性别"
              ><el-select v-model="form.sex" clearable placeholder="请选择" style="width: 100%"
                ><el-option label="男" :value="0" /><el-option label="女" :value="1" /></el-select
            ></el-form-item>
            <el-form-item label="出生日期"
              ><el-date-picker
                v-model="form.date"
                type="date"
                value-format="YYYY-MM-DD HH:mm:ss"
                format="YYYY-MM-DD"
                :disabled-date="disabledFutureDate"
                placeholder="请选择出生日期"
                style="width: 100%"
            /></el-form-item>
            <el-form-item label="所在地"
              ><el-input v-model="form.location" maxlength="255" placeholder="例如：杭州"
            /></el-form-item>
            <el-form-item label="手机号" prop="phone"
              ><el-input v-model="form.phone" maxlength="11" placeholder="可选"
            /></el-form-item>
            <el-form-item label="社交媒体"
              ><el-input v-model="form.socialMedia" maxlength="255" placeholder="GitHub、X 或其他主页"
            /></el-form-item>
          </div>
          <el-form-item label="个人介绍"
            ><el-input
              v-model="form.introduce"
              type="textarea"
              :rows="5"
              maxlength="255"
              show-word-limit
              placeholder="介绍你的方向、兴趣，或正在做的事情"
          /></el-form-item>

          <div class="form-actions">
            <el-button type="danger" plain :loading="deleting" @click="clearProfile">清空资料</el-button>
            <span class="action-spacer"></span>
            <el-button @click="router.back()">取消</el-button>
            <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
          </div>
        </el-form>
      </div>
      <aside class="profile-tip">
        <div class="tip-icon">✦</div>
        <h3>让你的主页<br />更有温度</h3>
        <p>一段简短的介绍，会让每一次互动都更自然。</p>
      </aside>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Message, User } from '@element-plus/icons-vue'
import { clearProfile as clearProfileApi, getProfile, updateProfile } from '@/api/user'
import { uploadImage } from '@/api/upload'

const router = useRouter()
const formRef = ref()
const loading = ref(true)
const saving = ref(false)
const deleting = ref(false)
const saved = ref(false)
const form = reactive({
  userId: null,
  username: '',
  authorName: '',
  email: '',
  avatar: '',
  sex: null,
  date: null,
  location: '',
  phone: '',
  socialMedia: '',
  introduce: '',
})
const avatarText = computed(() => (form.authorName || form.username || form.email || 'U').slice(0, 1).toUpperCase())
const rules = {
  authorName: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [{ type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }],
}

const loadProfile = async () => {
  loading.value = true
  try {
    const response = await getProfile()
    if (response.data.code !== 200) throw new Error(response.data.msg || '个人资料加载失败')
    Object.assign(form, response.data.data || {})
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || error.message || '个人资料加载失败')
  } finally {
    loading.value = false
  }
}

const MAX_AVATAR_SIZE = 2 * 1024 * 1024
const ACCEPTED_AVATAR_TYPES = ['image/jpeg', 'image/png', 'image/webp']

// 与服务端 UploadFileServiceImp 的 2MB 校验保持一致，先在浏览器端拦掉超限文件
const beforeAvatarUpload = (file) => {
  if (!ACCEPTED_AVATAR_TYPES.includes(file.type)) {
    ElMessage.error('仅支持 JPG、PNG、WebP 格式的图片')
    return false
  }
  if (file.size > MAX_AVATAR_SIZE) {
    ElMessage.error('图片大小不能超过 2MB，请压缩后重试')
    return false
  }
  return true
}

const uploadAvatar = async ({ file, onSuccess, onError }) => {
  try {
    const response = await uploadImage(file)
    if (response.data.code !== 200 || !response.data.data) throw new Error(response.data.msg || '头像上传失败')
    form.avatar = response.data.data
    onSuccess(response.data)
    ElMessage.success('头像已上传，保存资料后生效')
  } catch (error) {
    onError(error)
    ElMessage.error(error.response?.data?.msg || error.message || '头像上传失败')
  }
}

const save = async () => {
  if (!(await formRef.value?.validate())) return
  saving.value = true
  saved.value = false
  try {
    const response = await updateProfile({
      authorName: form.authorName,
      email: form.email,
      avatar: form.avatar,
      sex: form.sex,
      date: form.date,
      location: form.location,
      phone: form.phone,
      socialMedia: form.socialMedia,
      introduce: form.introduce,
    })
    if (response.data.code !== 200) throw new Error(response.data.msg || '保存失败')
    Object.assign(form, response.data.data || {})
    saved.value = true
    window.dispatchEvent(new CustomEvent('profile-updated', { detail: response.data.data }))
    ElMessage.success('资料已保存')
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const clearProfile = async () => {
  try {
    await ElMessageBox.confirm('将清空昵称、头像和个人介绍等资料，确定继续吗？', '清空个人资料', { type: 'warning' })
    deleting.value = true
    const response = await clearProfileApi()
    if (response.data.code !== 200) throw new Error(response.data.msg || '清空失败')
    await loadProfile()
    window.dispatchEvent(new CustomEvent('profile-updated', { detail: form }))
    ElMessage.success('个人资料已清空')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close')
      ElMessage.error(error.response?.data?.msg || error.message || '清空失败')
  } finally {
    deleting.value = false
  }
}

const removeAvatar = () => {
  form.avatar = ''
}
const disabledFutureDate = (date) => date.getTime() > Date.now()

onMounted(loadProfile)
</script>

<style scoped>
.profile-page {
  padding-bottom: 30px;
}
.profile-cover {
  position: relative;
  min-height: 220px;
  overflow: hidden;
  margin: 22px 0 20px;
  padding: 38px 46px;
  border-radius: var(--radius-lg);
  background: var(--navy);
  color: #fff;
}
.cover-shape {
  position: absolute;
  right: -3%;
  top: -50%;
  width: 48%;
  height: 180%;
  border-radius: 50%;
  background: var(--brand);
  opacity: 0.9;
  transform: rotate(24deg);
}
.profile-intro {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 22px;
}
.profile-intro :deep(.el-avatar) {
  flex-shrink: 0;
  border: 3px solid rgba(255, 255, 255, 0.45);
  background: var(--brand-700);
  font-size: 25px;
}
.profile-identity {
  min-width: 0;
}
.profile-intro h1 {
  margin: 0;
  color: #fff;
  font:
    700 38px/1.15 'Space Grotesk',
    'PingFang SC',
    sans-serif;
  letter-spacing: 0.01em;
  text-shadow: 0 1px 2px rgba(15, 23, 42, 0.45);
  overflow-wrap: anywhere;
}
.profile-intro h1.placeholder {
  color: var(--warm-100);
  font-size: 28px;
  font-weight: 600;
}
.identity-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.identity-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 100%;
  padding: 4px 11px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 999px;
  color: var(--warm-100);
  background: rgba(255, 255, 255, 0.1);
  font-size: 13.5px;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.identity-item .el-icon {
  flex-shrink: 0;
  font-size: 14px;
  opacity: 0.9;
}
.identity-empty {
  margin: 12px 0 0;
  color: var(--warm-300);
  font-size: 13.5px;
}
.profile-intro .eyebrow {
  color: var(--gold-light);
}
.profile-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 20px;
}
.profile-card {
  padding: 30px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: #fff;
  box-shadow: var(--shadow);
}
.profile-card h2 {
  margin: 0;
  font:
    700 25px 'Space Grotesk',
    sans-serif;
}
.avatar-editor {
  display: flex;
  align-items: center;
  gap: 16px;
  margin: 24px 0;
  padding: 16px;
  border-radius: 14px;
  background: var(--soft);
}
.avatar-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.avatar-actions small {
  flex-basis: 100%;
  color: var(--muted);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 0 18px;
}
.form-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 26px;
}
.action-spacer {
  flex: 1;
}
.profile-tip {
  align-self: start;
  padding: 25px;
  border-radius: var(--radius-md);
  background: #f2e9df;
}
.tip-icon {
  color: var(--brand);
  font-size: 34px;
}
.profile-tip h3 {
  margin: 8px 0;
  font:
    700 25px/1.1 'Space Grotesk',
    sans-serif;
}
.profile-tip p {
  color: var(--muted);
  font-size: 14px;
}
@media (max-width: 700px) {
  .profile-cover {
    padding: 28px 22px;
  }
  .profile-intro {
    align-items: flex-start;
    gap: 16px;
  }
  .profile-intro h1 {
    font-size: 26px;
  }
  .profile-intro h1.placeholder {
    font-size: 22px;
  }
  .profile-intro :deep(.el-avatar) {
    width: 64px;
    height: 64px;
    font-size: 20px;
  }
  .identity-meta {
    margin-top: 10px;
  }
  .profile-layout {
    grid-template-columns: 1fr;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .profile-card {
    padding: 22px;
  }
  .form-actions {
    flex-wrap: wrap;
  }
  .action-spacer {
    display: none;
  }
}
</style>
