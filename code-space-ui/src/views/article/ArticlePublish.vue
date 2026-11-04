<!-- src/views/ArticlePublish.vue -->
<template>
  <div class="publish-page">
    <el-input v-model="title" placeholder="请输入文章标题" class="title-input" />
    <el-input v-model="summary" placeholder="请输入摘要" class="title-input"></el-input>
    <BlogEditor ref="editor" />
    <el-select v-model="categoryId" placeholder="请选择文章分类" class="category-select">
      <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
    </el-select>
    <el-select
      v-model="tagNames"
      multiple
      filterable
      allow-create
      default-first-option
      :reserve-keyword="false"
      :loading="tagLoading"
      placeholder="选择或输入标签（最多 10 个）"
      class="category-select"
    >
      <el-option v-for="item in tagOptions" :key="item.id" :label="item.name" :value="item.name" />
    </el-select>
    <div class="action-buttons">
      <el-button :loading="saving" @click="handleSubmit(DRAFT)">存为草稿</el-button>
      <el-button type="primary" :loading="saving" @click="handleSubmit(PUBLISHED)">立即发布</el-button>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import BlogEditor from '@/components/editor/BlogEditor.vue'
import { publishArticle } from '@/api/article'
import { getAllTags } from '@/api/tag'
import { ElMessage } from 'element-plus'
import router from '@/router'

/** 后端 Article.status 取 code：0=草稿，1=已发布 */
const DRAFT = 0
const PUBLISHED = 1

const title = ref('')
const editor = ref(null)
const summary = ref('')
const categoryId = ref()
const tagNames = ref([])
const tagOptions = ref([])
const tagLoading = ref(false)
const saving = ref(false)
const MAX_TAGS = 10
const categoryOptions = [
  { value: 1, label: 'Java' },
  { value: 2, label: 'Python' },
  { value: 3, label: '前端' },
  { value: 4, label: '后端' },
  { value: 5, label: '大数据' },
  { value: 6, label: '其他' },
]

// 标签来自数据库，allow-create 允许直接新建，后端会按名称自动建档
const loadTags = async () => {
  tagLoading.value = true
  try {
    const response = await getAllTags()
    if (response.data.code !== 200) throw new Error(response.data.msg || '标签加载失败')
    tagOptions.value = response.data.data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || error.message || '标签加载失败')
  } finally {
    tagLoading.value = false
  }
}

/** status 为 0 存草稿，1 立即发布 */
const handleSubmit = async (status) => {
  if (saving.value) return
  if (!editor.value) {
    ElMessage.error('编辑器尚未初始化，请稍后重试')
    return
  }
  if (!title.value.trim()) {
    ElMessage.error('请先填写文章标题')
    return
  }
  if (tagNames.value.length > MAX_TAGS) {
    ElMessage.error(`最多只能选择 ${MAX_TAGS} 个标签`)
    return
  }

  const isDraft = status === DRAFT
  saving.value = true
  try {
    const response = await publishArticle({
      title: title.value,
      summary: summary.value,
      content: editor.value.getContent(),
      categoryId: categoryId.value,
      status,
      tagNames: tagNames.value,
    })
    if (response.data.code !== 200) throw new Error(response.data.msg || '保存失败')

    // 草稿留在创作中心继续编辑，发布则回首页
    if (isDraft) {
      await router.push('/userCenter/articles')
    } else {
      await router.push('/layout/articleHome')
    }
    nextTick(() => ElMessage.success(isDraft ? '草稿已保存' : '发布成功'))
  } catch (error) {
    ElMessage.error(error?.response?.data?.msg || error?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  if (!localStorage.getItem('authorization')) {
    await router.push('/userLogin')
    ElMessage.error('登录已过期，请重新登录')
    return
  }
  await loadTags()
})
</script>

<style scoped>
.publish-page {
  max-width: 1200px;
  margin: 20px auto;
  padding: 0 20px;
}

.title-input {
  margin-bottom: 20px;

  :deep(.el-input__inner) {
    font-size: 24px;
    height: 60px;
  }
}

.action-buttons {
  margin-top: 20px;
  text-align: right;
}
.category-select {
  margin-top: 20px;
  width: 240px;
}
</style>
