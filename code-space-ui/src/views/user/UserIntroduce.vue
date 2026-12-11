<template>
  <div class="intro-panel">
    <div class="section-heading">
      <div class="heading-main">
        <el-avatar :size="40" :src="circleUrl" class="heading-avatar" />
        <div>
          <span class="eyebrow">Quick Edit</span>
          <h3>快速编辑</h3>
        </div>
      </div>
      <p class="intro-sub">与上方表单同步的个人资料精简编辑面板</p>
    </div>

    <el-form :model="form" label-position="top" class="intro-form" @submit.prevent>
      <!-- 基本信息 -->
      <div class="form-grid">
        <el-form-item class="field" label="用户名" prop="username" required>
          <el-input v-model="form.username" placeholder="请输入用户名" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item class="field" label="性别" prop="sex" required>
          <el-select v-model="form.sex" placeholder="请选择性别">
            <el-option v-for="item in options" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item class="field" label="手机号" prop="phone" required>
          <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" show-word-limit />
        </el-form-item>
        <el-form-item class="field" label="邮箱" prop="email" required>
          <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item class="field" label="出生日期" prop="date">
          <el-date-picker
            v-model="form.date"
            placeholder="选择日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            :disabled-date="(time) => time.getTime() > Date.now()"
          />
        </el-form-item>
        <el-form-item class="field" label="所在地点" prop="location">
          <el-input v-model="form.location" placeholder="请输入所在地点" maxlength="50" />
        </el-form-item>
        <el-form-item class="field field-full" label="社交媒体" prop="socialMedia">
          <el-input v-model="form.socialMedia" placeholder="请输入社交媒体账号" maxlength="50" />
        </el-form-item>
      </div>
      <el-form-item class="field" label="个人介绍" prop="introduction">
        <el-input
          v-model="form.introduction"
          type="textarea"
          :rows="3"
          resize="none"
          placeholder="请填写职业技能、擅长的事情、兴趣爱好等"
          maxlength="100"
          show-word-limit
        />
      </el-form-item>
      <div class="form-actions">
        <el-button type="primary" :loading="saving" @click="onSubmit">保存</el-button>
        <el-button :disabled="loading" @click="onReset">重置</el-button>
        <el-button :disabled="loading" @click="onCancel">取消</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile } from '@/api/user'

// 表单数据
const form = reactive({
  id: '',
  username: '',
  email: '',
  sex: '',
  date: '',
  location: '',
  socialMedia: '',
  introduction: '',
  avatar: '',
  phone: '',
})
// 头像
const circleUrl = ref(
  'https://p26-passport.byteacctimg.com/img/user-avatar/349270a573badebe73096ca0c5d88661~150x150.awebp',
)
const options = reactive([
  { value: 0, label: '男' },
  { value: 1, label: '女' },
])
const saving = ref(false)
const loading = ref(false)

// 把后端字段映射进表单（后端用 introduce，表单用 introduction）
const loadProfile = async () => {
  loading.value = true
  try {
    const res = await getProfile()
    const data = res.data.data || {}
    form.id = String(data.userId ?? '')
    form.username = data.authorName || data.username || ''
    form.email = data.email || ''
    // sex 在表单里是字符串（'' 表示未选择），提交时统一转成后端要求的数字
    form.sex = data.sex == null ? '' : String(data.sex)
    form.date = data.date || ''
    form.location = data.location || ''
    form.socialMedia = data.socialMedia || ''
    form.introduction = data.introduce || ''
    form.avatar = data.avatar || ''
    if (data.avatar) circleUrl.value = data.avatar
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || error.message || '资料加载失败')
  } finally {
    loading.value = false
  }
}

const onSubmit = async () => {
  saving.value = true
  try {
    const res = await updateProfile({
      authorName: form.username,
      email: form.email,
      sex: form.sex === '' ? null : Number(form.sex),
      date: form.date || null,
      location: form.location,
      socialMedia: form.socialMedia,
      introduce: form.introduction,
      avatar: form.avatar,
      phone: form.phone,
    })
    if (res.data.code !== 200) throw new Error(res.data.msg || '保存失败')
    ElMessage.success('资料已保存')
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const onReset = () => {
  loadProfile()
}

const onCancel = () => {
  loadProfile()
  ElMessage.info('已撤销未保存的修改')
}

onMounted(loadProfile)
</script>

<style scoped>
/* 作为 Profile 表单卡的内嵌面板，融入 id-card / form-card 玻璃风格 */
.intro-panel {
  margin-top: 16px;
  padding: 16px 18px 14px;
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-md);
  background: rgba(255, 255, 255, 0.04);
}
.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 6px 16px;
  margin-bottom: 12px;
}
.heading-main {
  display: flex;
  align-items: center;
  gap: 12px;
}
.heading-avatar {
  flex: none;
  border: 2px solid rgba(255, 255, 255, 0.4);
}
.intro-panel h3 {
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 900;
  margin: 4px 0 0;
}
.intro-sub {
  margin: 0;
  font-size: 11.5px;
  color: var(--ink-faint);
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 20px;
}
.field-full {
  grid-column: 1 / -1;
}
.intro-form :deep(.el-form-item.field) {
  margin-bottom: 11px;
}
.intro-form :deep(.el-form-item__label) {
  font-size: 12.5px;
  color: var(--ink-dim);
  padding-bottom: 5px;
  line-height: 1.4;
}
.intro-form :deep(.el-input__wrapper),
.intro-form :deep(.el-select__wrapper),
.intro-form :deep(.el-textarea__inner) {
  font-size: 13.5px;
}
.intro-form :deep(.el-select) {
  width: 100%;
}
.intro-form :deep(.el-date-editor.el-input),
.intro-form :deep(.el-date-editor.el-input__wrapper) {
  width: 100%;
}
.form-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
}
@media (max-width: 620px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
