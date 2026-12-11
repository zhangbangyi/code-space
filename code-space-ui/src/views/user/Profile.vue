<template>
  <div class="profile-page page-container">
    <section class="profile2-layout">
      <!-- 左：身份卡 -->
      <aside class="id-card glass">
        <div class="id-avatar-wrap">
          <img v-if="form.avatar" class="id-avatar is-img" :src="form.avatar" alt="用户头像" />
          <div v-else class="id-avatar">{{ avatarText }}</div>
          <span class="id-status" title="在线"></span>
        </div>
        <div class="id-main">
          <h1 :class="{ placeholder: !form.authorName }">{{ form.authorName || '未设置昵称' }}</h1>
          <p class="id-username">@{{ form.username || 'codespace' }} · 在线</p>
          <p class="id-bio">{{ form.introduce || '还没有个人介绍，在右侧写下你的方向与兴趣吧。' }}</p>
        </div>
        <div class="avatar-actions2">
          <el-upload
            :show-file-list="false"
            :http-request="uploadAvatar"
            :before-upload="beforeAvatarUpload"
            accept="image/png,image/jpeg,image/webp"
          >
            <button class="btn-ghost" type="button">📤 上传头像</button>
          </el-upload>
          <button v-if="form.avatar" class="btn-ghost btn-danger" type="button" @click="removeAvatar">移除</button>
        </div>
        <p class="avatar-note">支持 JPG / PNG / WebP · 最大 2MB</p>
        <div class="id-divider"></div>
        <div class="id-facts">
          <div v-if="form.email" class="id-fact"><i>✉️</i><span>{{ form.email }}</span></div>
          <div v-if="form.location" class="id-fact"><i class="fact-violet">📍</i><span>{{ form.location }}</span></div>
          <div v-if="form.socialMedia" class="id-fact"><i class="fact-mint">🔗</i><span>{{ form.socialMedia }}</span></div>
          <div v-if="form.date" class="id-fact"><i class="fact-amber">🎂</i><span>{{ formatDate(form.date) }}</span></div>
        </div>
        <div class="id-completeness">
          <div class="ring" :style="ringStyle"><i>{{ completeness }}%</i></div>
          <p>资料完整度 {{ completeness }}%<br />{{ completenessTip }}</p>
        </div>
        <button class="btn-primary id-cta" type="button" @click="router.push('/userCenter')">进入创作中心 →</button>
      </aside>

      <!-- 右：资料表单卡 -->
      <section class="form-card glass">
        <div class="section-heading">
          <div>
            <span class="eyebrow">Profile Details</span>
            <h2>个人资料</h2>
          </div>
          <span v-if="saved" class="badge ok">✓ 已保存</span>
        </div>

        <el-skeleton v-if="loading" :rows="8" animated />
        <el-form
          v-else
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="profile-form"
          @submit.prevent="save"
        >
          <div class="form-grid">
            <el-form-item class="field" label="昵称" prop="authorName">
              <el-input v-model="form.authorName" maxlength="50" show-word-limit placeholder="读者将看到的昵称" />
            </el-form-item>
            <el-form-item class="field" label="邮箱" prop="email">
              <el-input v-model="form.email" maxlength="100" placeholder="name@example.com" />
            </el-form-item>
            <el-form-item class="field" label="性别">
              <el-select v-model="form.sex" clearable placeholder="请选择">
                <el-option label="男" :value="0" />
                <el-option label="女" :value="1" />
              </el-select>
            </el-form-item>
            <el-form-item class="field" label="出生日期">
              <el-date-picker
                v-model="form.date"
                type="date"
                value-format="YYYY-MM-DD HH:mm:ss"
                format="YYYY-MM-DD"
                :disabled-date="disabledFutureDate"
                placeholder="请选择出生日期"
              />
            </el-form-item>
            <el-form-item class="field" label="所在地">
              <el-input v-model="form.location" maxlength="255" placeholder="例如：杭州" />
            </el-form-item>
            <el-form-item class="field" label="手机号" prop="phone">
              <el-input v-model="form.phone" maxlength="11" placeholder="可选，格式 1xx-xxxx-xxxx" />
            </el-form-item>
            <el-form-item class="field field-full" label="社交媒体">
              <el-input v-model="form.socialMedia" maxlength="255" placeholder="GitHub、X 或其他主页" />
            </el-form-item>
          </div>
          <el-form-item class="field" label="个人介绍">
            <el-input
              v-model="form.introduce"
              type="textarea"
              :rows="3"
              resize="none"
              maxlength="255"
              show-word-limit
              placeholder="介绍你的方向、兴趣，或正在做的事情"
            />
          </el-form-item>

          <div class="form-actions">
            <el-button type="danger" plain :loading="deleting" @click="clearProfile">清空资料</el-button>
            <span class="action-spacer"></span>
            <el-button @click="router.back()">取消</el-button>
            <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
          </div>
        </el-form>

        <!-- 子路由出口：/user/userIntroduce 时在表单卡内追加内嵌面板 -->
        <router-view />
      </section>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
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

// 资料完整度：按已填字段数实时计算，替换原型里的假数据
const COMPLETENESS_FIELDS = ['authorName', 'email', 'avatar', 'sex', 'date', 'location', 'phone', 'socialMedia', 'introduce']
const isFilled = (value) => value !== null && value !== undefined && String(value).trim() !== ''
const completeness = computed(() => {
  const filled = COMPLETENESS_FIELDS.filter((key) => isFilled(form[key])).length
  return Math.round((filled / COMPLETENESS_FIELDS.length) * 100)
})
const ringStyle = computed(() => ({
  background: `conic-gradient(var(--mint) ${completeness.value}%, rgba(255,255,255,0.12) 0)`,
}))
const completenessTip = computed(() => {
  if (!isFilled(form.phone)) return '补全手机号可提升完整度'
  if (!isFilled(form.introduce)) return '写一句个人介绍会更完整'
  if (!isFilled(form.location)) return '补充所在地让主页更完整'
  if (!isFilled(form.socialMedia)) return '添加社交媒体链接可提升完整度'
  return '资料很完整，继续保持 ✦'
})
const formatDate = (value) => (value ? String(value).slice(0, 10) : '')

onMounted(loadProfile)
</script>

<style scoped>
/* 容器：flex column + gap 20px（原型 body.fit #p-userInfoDetaile > .container），
   顶部 padding 减到 24px（.app-with-header 已有 88px 让位） */
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding-top: 24px;
  padding-bottom: 28px;
}
.profile2-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  grid-template-rows: minmax(0, 1fr);
  gap: 22px;
  flex: 1;
  min-height: 0;
  align-items: stretch;
}

/* ---------- 通用按钮 / 徽标（拷自原型全局段，颜色走令牌） ---------- */
.num {
  font-family: var(--font-latin);
  font-weight: 600;
}
.btn-primary {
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
.btn-ghost {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 22px;
  border-radius: 999px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--glass-border);
  color: var(--ink);
  font-size: 14px;
  font-family: var(--font-body);
  transition: all 0.3s;
}
.btn-ghost:hover {
  background: rgba(255, 255, 255, 0.11);
  transform: translateY(-2px);
}
.btn-danger {
  background: rgba(255, 138, 138, 0.1);
  border: 1px solid rgba(255, 138, 138, 0.35);
  color: var(--danger, #ff8a8a);
}
.btn-danger:hover {
  background: rgba(255, 138, 138, 0.2);
}
.badge {
  font-size: 11px;
  padding: 4px 11px;
  border-radius: 999px;
  font-weight: 600;
}
.badge.ok {
  background: rgba(125, 255, 196, 0.14);
  color: var(--mint);
  border: 1px solid rgba(125, 255, 196, 0.3);
}

/* ---------- 左：身份卡 ---------- */
.id-card {
  padding: 18px 20px 14px;
  border-radius: var(--radius-lg);
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow-y: auto;
}
.id-avatar-wrap {
  position: relative;
  width: 68px;
  margin: 0 auto 8px;
  flex: none;
}
.id-avatar {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-family: var(--font-latin);
  font-size: 26px;
  font-weight: 800;
  color: #0b0d1c;
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  border: 3px solid rgba(255, 255, 255, 0.4);
  box-shadow: 0 8px 22px rgba(255, 150, 180, 0.4);
  object-fit: cover;
}
.id-avatar.is-img {
  background: none;
}
.id-status {
  position: absolute;
  right: 3px;
  bottom: 3px;
  width: 13px;
  height: 13px;
  border-radius: 50%;
  background: var(--mint);
  border: 2.5px solid rgba(11, 13, 28, 0.92);
  box-shadow: 0 0 10px var(--mint);
}
.id-card h1 {
  font-family: var(--font-display);
  font-size: 21px;
  font-weight: 900;
  text-align: center;
  margin: 0;
  overflow-wrap: anywhere;
}
.id-card h1.placeholder {
  color: var(--ink-faint);
  font-size: 17px;
  font-weight: 600;
}
/* 桌面端参与卡片纵向排布；窄屏单列时变为横排文本块 */
.id-main {
  display: contents;
}
.id-username {
  text-align: center;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--ink-faint);
  margin: 0 0 5px;
  overflow-wrap: anywhere;
}
.id-bio {
  text-align: center;
  font-size: 12.5px;
  color: var(--ink-dim);
  line-height: 1.65;
  margin: 0 0 10px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.avatar-actions2 {
  display: flex;
  gap: 8px;
  justify-content: center;
  margin-bottom: 5px;
}
.avatar-actions2 .btn-ghost {
  padding: 6px 12px;
  font-size: 12px;
}
.avatar-actions2 :deep(.el-upload) {
  margin-right: 0;
}
.avatar-note {
  text-align: center;
  font-size: 10.5px;
  color: var(--ink-faint);
  margin: 0 0 10px;
}
.id-divider {
  height: 1px;
  flex: none;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.16), transparent);
  margin-bottom: 10px;
}
.id-facts {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 10px;
}
.id-fact {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 12.5px;
  color: var(--ink-dim);
  padding: 6px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
}
.id-fact i {
  font-style: normal;
  width: 23px;
  height: 23px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 11px;
  flex: none;
  background: rgba(89, 227, 255, 0.12);
  border: 1px solid rgba(89, 227, 255, 0.28);
}
.id-fact i.fact-violet {
  background: rgba(167, 139, 255, 0.14);
  border-color: rgba(167, 139, 255, 0.3);
}
.id-fact i.fact-mint {
  background: rgba(125, 255, 196, 0.12);
  border-color: rgba(125, 255, 196, 0.28);
}
.id-fact i.fact-amber {
  background: rgba(255, 196, 107, 0.14);
  border-color: rgba(255, 196, 107, 0.3);
}
.id-fact span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.id-completeness {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: 12px;
  margin-bottom: 10px;
  background: rgba(125, 255, 196, 0.07);
  border: 1px dashed rgba(125, 255, 196, 0.3);
}
.ring {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  flex: none;
  display: grid;
  place-items: center;
}
.ring i {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: #12152b;
  display: grid;
  place-items: center;
  font-family: var(--font-latin);
  font-size: 11px;
  font-weight: 700;
  color: var(--mint);
  font-style: normal;
}
.id-completeness p {
  font-size: 11.5px;
  color: var(--ink-dim);
  line-height: 1.6;
  margin: 0;
}
.id-stats {
  display: flex;
  margin-bottom: 10px;
}
.id-stats div {
  flex: 1;
  text-align: center;
}
.id-stats b {
  font-family: var(--font-latin);
  font-size: 16px;
  display: block;
}
.id-stats small {
  font-size: 10.5px;
  color: var(--ink-faint);
}
.id-cta {
  margin-top: auto;
  width: 100%;
  justify-content: center;
}

/* ---------- 右：资料表单卡 ---------- */
.form-card {
  padding: 18px 26px 16px;
  border-radius: var(--radius-lg);
  overflow-y: auto;
  min-height: 0;
}
.form-card .section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.form-card .section-heading h2 {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 900;
  margin: 6px 0 0;
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 20px;
}
.field-full {
  grid-column: 1 / -1;
}
.form-card :deep(.el-form-item.field) {
  margin-bottom: 11px;
}
.form-card :deep(.el-form-item__label) {
  font-size: 12.5px;
  color: var(--ink-dim);
  padding-bottom: 5px;
  line-height: 1.4;
}
.form-card :deep(.el-input__wrapper),
.form-card :deep(.el-select__wrapper),
.form-card :deep(.el-textarea__inner) {
  font-size: 13.5px;
}
.form-card :deep(.el-select) {
  width: 100%;
}
.form-card :deep(.el-date-editor.el-input),
.form-card :deep(.el-date-editor.el-input__wrapper) {
  width: 100%;
}
.form-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
}
.action-spacer {
  flex: 1;
}

/* 窄屏：单列 + 身份卡压缩为横排（同原型响应式段） */
@media (max-width: 1020px) {
  .profile-page {
    padding-top: 16px;
  }
  .profile2-layout {
    grid-template-columns: 1fr;
    grid-template-rows: none;
  }
  .id-card {
    flex-direction: row;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px 16px;
    padding: 16px 20px;
    overflow: visible;
  }
  .id-avatar-wrap {
    width: 64px;
    margin: 0;
  }
  .id-avatar {
    width: 64px;
    height: 64px;
    font-size: 24px;
  }
  .id-status {
    width: 12px;
    height: 12px;
    right: 2px;
    bottom: 2px;
  }
  .id-main {
    display: block;
    flex: 1;
    min-width: 200px;
  }
  .id-card h1 {
    font-size: 20px;
    text-align: left;
  }
  .id-username,
  .id-bio {
    text-align: left;
    margin-bottom: 2px;
    display: block;
  }
  .avatar-actions2,
  .avatar-note,
  .id-divider,
  .id-facts,
  .id-completeness,
  .id-cta {
    display: none;
  }
}
@media (max-width: 620px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .form-actions {
    flex-wrap: wrap;
  }
  .action-spacer {
    display: none;
  }
}
</style>
