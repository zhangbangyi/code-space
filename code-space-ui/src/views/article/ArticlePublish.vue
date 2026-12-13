<!-- src/views/article/ArticlePublish.vue -->
<template>
  <main class="publish-page page-container">
    <div class="publish-grid">
      <!-- 左：标题 + 摘要 + 编辑器（fit 下编辑器占满剩余高度，正文画布内部滚动） -->
      <div class="publish-main glass">
        <input
          v-model="title"
          class="g-input title-input"
          maxlength="100"
          placeholder="给这一期起个标题…"
        />
        <textarea
          v-model="summary"
          class="g-textarea summary-input"
          rows="3"
          maxlength="200"
          placeholder="摘要会出现在文章列表中（选填）"
        ></textarea>
        <div class="editor-slot">
          <BlogEditor ref="editor" />
        </div>
      </div>

      <!-- 右：分类 / 标签 / 发布操作 -->
      <aside class="publish-side">
        <div class="pub-card glass">
          <h3>分类</h3>
          <div class="chip-row">
            <button
              v-for="item in categoryOptions"
              :key="item.id"
              type="button"
              class="sel-chip"
              :class="{ on: categoryId === item.id }"
              @click="categoryId = categoryId === item.id ? undefined : item.id"
            >
              {{ item.name }}
            </button>
          </div>
        </div>

        <div class="pub-card glass">
          <h3>标签（最多 {{ MAX_TAGS }} 个）</h3>
          <div class="chip-row chip-row--tags">
            <el-skeleton v-if="tagLoading" :rows="1" animated class="tag-skeleton" />
            <template v-else-if="tagOptions.length">
              <button
                v-for="tag in tagOptions"
                :key="tag.id"
                type="button"
                class="tag-pill"
                :class="{ on: tagNames.includes(tag.name) }"
                @click="toggleTag(tag.name)"
              >
                {{ tag.name }}<span v-if="tagNames.includes(tag.name)" class="pill-x">✕</span>
              </button>
            </template>
            <span v-else class="side-note">暂无可选标签，可直接在下方输入创建</span>
          </div>
          <div class="tag-input-row">
            <input v-model="newTag" class="g-input" placeholder="输入标签后回车" @keyup.enter="addTag" />
            <button type="button" class="btn-ghost" @click="addTag">添加</button>
          </div>
        </div>

        <div class="publish-actions">
          <button type="button" class="btn-ghost" :disabled="saving" @click="handleSubmit(DRAFT)">
            存为草稿
          </button>
          <button type="button" class="btn-primary" :disabled="saving" @click="handleSubmit(PUBLISHED)">
            立即发布 ✦
          </button>
        </div>
      </aside>
    </div>
  </main>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import BlogEditor from '@/components/editor/BlogEditor.vue'
import { publishArticle } from '@/api/article'
import { getCategories } from '@/api/category'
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
const categoryOptions = ref([])

// 侧栏标签输入行（承接原多选下拉的 allow-create 能力）
const newTag = ref('')

const loadCategories = async () => {
  try {
    const response = await getCategories()
    if (response.data.code !== 200) throw new Error(response.data.msg || '分类加载失败')
    categoryOptions.value = response.data.data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || error.message || '分类加载失败')
  }
}

// 标签来自数据库，后端会按名称自动建档；这里提供选中/取消与手动创建两条路径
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

/** 点击候选标签 pill：已选则移除，未选且未超限时加入 */
const toggleTag = (name) => {
  const index = tagNames.value.indexOf(name)
  if (index >= 0) {
    tagNames.value.splice(index, 1)
    return
  }
  if (tagNames.value.length >= MAX_TAGS) {
    ElMessage.warning(`最多只能选择 ${MAX_TAGS} 个标签`)
    return
  }
  tagNames.value.push(name)
}

/** 输入行创建新标签（等价原 el-select 的 allow-create） */
const addTag = () => {
  const name = newTag.value.trim()
  if (!name) return
  if (!tagNames.value.includes(name)) {
    if (tagNames.value.length >= MAX_TAGS) {
      ElMessage.warning(`最多只能选择 ${MAX_TAGS} 个标签`)
      return
    }
    tagNames.value.push(name)
  }
  newTag.value = ''
}

/** 去掉 HTML 标签后判断正文是否为空 */
const isContentEmpty = () => {
  const content = editor.value.getContent() || ''
  return !content.replace(/<[^>]*>/g, '').trim()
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
  if (isContentEmpty()) {
    ElMessage.error('请先填写文章正文')
    return
  }
  if (status === PUBLISHED && !categoryId.value) {
    ElMessage.error('发布前请先选择文章分类')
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
      title: title.value.trim(),
      summary: summary.value.trim(),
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
  await loadCategories()
  await loadTags()
})
</script>

<style scoped>
/* ---------- 页面骨架：fit 下 flex column，双栏 stretch，编辑器吃满剩余高度 ---------- */
.publish-page {
  display: flex;
  flex-direction: column;
  padding: 24px 0 40px;
}
.publish-grid {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 28px;
  align-items: stretch;
}

/* ---------- 玻璃表单控件（原型 .g-input / .g-textarea） ---------- */
.g-input,
.g-textarea {
  width: 100%;
  padding: 12px 16px;
  border-radius: var(--radius-sm);
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(255, 255, 255, 0.13);
  color: var(--ink);
  font-family: var(--font-body);
  font-size: 14px;
  outline: none;
  transition:
    border-color 0.3s,
    box-shadow 0.3s,
    background 0.3s;
}
.g-input::placeholder,
.g-textarea::placeholder {
  color: var(--ink-faint);
}
.g-input:focus,
.g-textarea:focus {
  border-color: rgba(89, 227, 255, 0.5);
  box-shadow: 0 0 0 3px rgba(89, 227, 255, 0.12);
  background: rgba(255, 255, 255, 0.08);
}
.g-textarea {
  resize: vertical;
  line-height: 1.8;
}

/* ---------- 主栏（原型 .publish-main / .title-input） ---------- */
.publish-main {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 36px 38px;
  border-radius: var(--radius-lg);
}
.title-input {
  flex: none;
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 700;
  padding: 14px 18px;
  margin-bottom: 16px;
}
.summary-input {
  flex: none;
  min-height: 80px;
  margin-bottom: 20px;
}

/* 编辑器区域：外观对齐原型 .editor-mock，内部交给 Quill */
.editor-slot {
  flex: 1;
  min-height: 300px;
  display: flex;
  flex-direction: column;
  border-radius: var(--radius-md);
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(10, 12, 26, 0.5);
}
/* fit 模式下允许收缩，正文画布内部滚动 */
html.fit .editor-slot {
  min-height: 0;
}

/* ---------- Quill 玻璃化（原型 .ed-toolbar / .ed-canvas 观感） ---------- */
.editor-slot :deep(.blog-editor) {
  flex: 1;
  min-height: 0;
  width: 100%;
  max-width: none;
  height: 100%;
  margin: 0;
  display: flex;
  flex-direction: column;
  border: 0;
  border-radius: 0;
  background: transparent;
}
.editor-slot :deep(.ql-toolbar) {
  flex: none;
  padding: 10px 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 0;
  font-family: var(--font-mono);
}
.editor-slot :deep(.ql-toolbar button:hover),
.editor-slot :deep(.ql-toolbar button.ql-active) {
  background: rgba(255, 255, 255, 0.1);
}
.editor-slot :deep(.ql-toolbar select) {
  color: var(--ink-dim);
  background: transparent;
  border: 0;
  font-family: var(--font-mono);
  font-size: 12px;
}
.editor-slot :deep(.ql-toolbar select option) {
  background: #141731;
  color: var(--ink);
}
.editor-slot :deep(.ql-container) {
  height: auto;
  flex: 1;
  min-height: 0;
  border: 0;
  border-radius: 0;
  font-size: 14px;
  font-family: var(--font-body);
}
.editor-slot :deep(.ql-editor) {
  height: 100%;
  overflow-y: auto;
  padding: 22px 24px 26px;
  line-height: 2;
  color: var(--ink-dim);
}
.editor-slot :deep(.ql-editor.ql-blank::before) {
  color: var(--ink-faint);
  font-style: normal;
  left: 24px;
  right: 24px;
}
.editor-slot :deep(.ql-snow .ql-stroke) {
  stroke: rgba(238, 240, 255, 0.62);
}
.editor-slot :deep(.ql-snow.ql-toolbar button:hover .ql-stroke),
.editor-slot :deep(.ql-snow .ql-stroke.ql-active) {
  stroke: var(--ink);
}
.editor-slot :deep(.ql-snow .ql-fill),
.editor-slot :deep(.ql-snow .ql-stroke.ql-fill) {
  fill: rgba(238, 240, 255, 0.62);
}
.editor-slot :deep(.ql-snow .ql-picker-label) {
  color: var(--ink-dim);
}
.editor-slot :deep(.ql-snow .ql-picker-options) {
  background: #141731;
  border-color: rgba(255, 255, 255, 0.14);
  box-shadow: var(--shadow-glass);
}
.editor-slot :deep(.ql-snow .ql-picker-options .ql-picker-item:hover) {
  color: var(--cyan);
}

/* ---------- 侧栏（原型 .publish-side / .pub-card / .chip-row / .tag-input-row） ---------- */
.publish-side {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-height: 0;
  overflow-y: auto;
  position: sticky;
  top: 96px;
  padding: 2px;
}
.pub-card {
  flex: none;
  padding: 24px;
  border-radius: var(--radius-md);
}
.pub-card h3 {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 700;
  margin: 0 0 14px;
}
.chip-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.chip-row--tags {
  margin-bottom: 12px;
}
.sel-chip {
  padding: 7px 15px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink-dim);
  font-family: var(--font-body);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.3s;
}
.sel-chip:hover {
  color: var(--ink);
  background: rgba(255, 255, 255, 0.11);
}
.sel-chip.on {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  border-color: transparent;
  font-weight: 600;
}
.tag-pill {
  padding: 7px 15px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  background: rgba(255, 255, 255, 0.05);
  color: var(--ink-dim);
  font-family: var(--font-body);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.3s;
}
.tag-pill:hover {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  border-color: transparent;
  transform: translateY(-2px);
}
.tag-pill.on {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--violet), var(--magenta));
  border-color: transparent;
}
.pill-x {
  margin-left: 6px;
  font-family: var(--font-mono);
  font-size: 10px;
  opacity: 0.75;
}
.tag-skeleton {
  width: 200px;
}
.side-note {
  font-size: 12.5px;
  color: var(--ink-faint);
}
.tag-input-row {
  display: flex;
  gap: 8px;
}
.tag-input-row .g-input {
  flex: 1;
  padding: 9px 14px;
  font-size: 13px;
}

/* ---------- 发布操作（原型 .publish-actions + .btn-ghost / .btn-primary） ---------- */
.publish-actions {
  flex: none;
  display: flex;
  gap: 12px;
  margin-top: 8px;
}
.btn-ghost,
.btn-primary {
  flex: 1;
  justify-content: center;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 24px;
  border-radius: 999px;
  cursor: pointer;
  font-family: var(--font-body);
  font-size: 14px;
  transition: all 0.3s;
}
.btn-ghost {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--glass-border);
  color: var(--ink);
  backdrop-filter: blur(10px);
}
.btn-ghost:hover {
  background: rgba(255, 255, 255, 0.11);
  transform: translateY(-2px);
}
.btn-primary {
  border: none;
  font-weight: 600;
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--violet) 70%, var(--magenta));
  background-size: 160% 100%;
  box-shadow: 0 6px 24px rgba(120, 160, 255, 0.4);
}
.btn-primary:hover {
  background-position: 90% 0;
  transform: translateY(-2px);
  box-shadow: 0 10px 32px rgba(150, 130, 255, 0.55);
}
.btn-ghost:disabled,
.btn-primary:disabled {
  opacity: 0.55;
  cursor: not-allowed;
  transform: none;
}

/* ---------- 响应式：窄屏单列，编辑器给保底高度 ---------- */
@media (max-width: 1024px) {
  .publish-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .publish-side {
    position: static;
    overflow: visible;
  }
  .editor-slot {
    min-height: 360px;
  }
}
@media (max-width: 700px) {
  .publish-main {
    padding: 22px 20px;
  }
  .title-input {
    font-size: 21px;
  }
}
</style>
