<template>
  <main class="home-page">
    <section class="hero-section">
      <div class="page-container hero-grid">
        <div class="hero-copy">
          <div class="hero-kicker"><span></span>杂志编辑风个人博客</div>
          <h1>记录代码、<br />设计与思考的<span>叙事空间</span></h1>
          <p>这里是 CodeSpace，一个为创作者打造的个人博客工作台。用文字沉淀灵感，用编辑视角重新组织技术与生活。</p>
          <div class="hero-actions">
            <el-button type="primary" size="large" round @click="goWorkspace"
              >进入创作中心 <el-icon><ArrowRight /></el-icon
            ></el-button>
          </div>
          <div class="hero-stats">
            <div>
              <strong>{{ stats.articles }}</strong
              ><small>篇文章</small>
            </div>
            <i></i>
            <div>
              <strong>{{ compact(stats.views) }}</strong
              ><small>总阅读</small>
            </div>
            <i></i>
            <div>
              <strong>{{ compact(stats.likes) }}</strong
              ><small>获赞</small>
            </div>
          </div>
        </div>
        <div class="hero-visual">
          <div class="hero-image">
            <img src="/src/assets/images/hero-editorial.jpg" alt="CodeSpace 首页主视觉" />
            <div class="image-fade"></div>
          </div>
          <div v-if="featuredLoading" class="featured-note">
            <h3>本周精选</h3>
            <el-skeleton :rows="1" animated />
          </div>
          <!-- 加载失败或还没有文章时整块隐藏：宁可空着，也不回落到写死的标题 -->
          <div
            v-else-if="featured"
            class="featured-note is-clickable"
            role="link"
            tabindex="0"
            @click="openArticle(featured.id)"
            @keyup.enter="openArticle(featured.id)"
          >
            <h3>本周精选</h3>
            <p>{{ featured.title }}</p>
            <small>{{ rankMeta(featured) }}</small>
          </div>
        </div>
      </div>
    </section>

    <section class="stories-section">
      <div class="page-container">
        <div class="stories-heading">
          <div>
            <p class="eyebrow">LATEST STORIES</p>
            <h2>最新文章</h2>
          </div>
          <button type="button" @click="goWorkspace">
            查看全部 <el-icon><ArrowRight /></el-icon>
          </button>
        </div>
        <div class="stories-grid">
          <div class="stories-main"><ArticleSection /></div>
          <aside class="community-sidebar">
            <section class="sidebar-card">
              <h3>热门标签</h3>
              <div class="tag-list">
                <el-skeleton v-if="tagLoading" :rows="2" animated /><template v-else-if="tagError"
                  ><button type="button" class="tag-retry" @click="loadTags">加载失败，点击重试</button></template
                ><template v-else-if="tags.length"
                  ><button v-for="tag in tags" :key="tag.name" type="button" @click="searchTag(tag.name)">
                    {{ tag.name }}<small v-if="tag.articleCount">{{ tag.articleCount }}</small>
                  </button></template
                >
                <p v-else class="tag-empty">还没有标签，发布文章时即可添加</p>
              </div>
            </section>
            <section class="join-card">
              <h3>加入创作者社区</h3>
              <p>与 3,000+ 开发者分享你的技术见解与设计灵感。</p>
              <el-button @click="goWorkspace">立即加入</el-button>
            </section>
            <section class="sidebar-card recommendations">
              <h3>推荐阅读</h3>
              <el-skeleton v-if="hotLoading" :rows="3" animated />
              <template v-else-if="hotError"
                ><button type="button" class="tag-retry" @click="loadHotArticles">加载失败，点击重试</button></template
              ><template v-else-if="hotList.length"
                ><button v-for="item in hotList" :key="item.id" type="button" @click="openArticle(item.id)">
                  <strong>{{ item.title }}</strong
                  ><small>{{ rankMeta(item) }}</small>
                </button></template
              >
              <p v-else class="tag-empty">还没有可推荐的文章</p>
            </section>
          </aside>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight } from '@element-plus/icons-vue'
import { getArticleList, getHotArticles, getWeeklyFeatured } from '@/api/article'
import { getHotTags } from '@/api/tag'
import ArticleSection from '@/views/article/ArticleSection.vue'

const router = useRouter()
const stats = reactive({ articles: 0, views: 0, likes: 0 })
const tags = ref([])
const tagLoading = ref(false)
const tagError = ref('')
/** 本周精选（热度榜第一条）；null 表示暂无或加载失败，卡片直接不渲染 */
const featured = ref(null)
const featuredLoading = ref(false)
const hotList = ref([])
const hotLoading = ref(false)
const hotError = ref('')
const compact = (number) => (number > 999 ? `${(number / 1000).toFixed(number > 9999 ? 0 : 1)}k` : number)
const goWorkspace = () => router.push('/userCenter')
const searchTag = (tag) => router.push({ path: '/layout/articleHome', query: { keyword: tag } })
const openArticle = (id) => id && router.push(`/article/${id}`)
/** 榜单副标题只放真实计数；原先的"N 分钟阅读"是写死的假数据 */
const rankMeta = (article) =>
  `${article.authorName || '匿名作者'} · ${compact(article.viewCount || 0)} 阅读 · ${article.likeCount || 0} 点赞 · ${
    article.collectCount || 0
  } 收藏`
const loadFeatured = async () => {
  featuredLoading.value = true
  try {
    const response = await getWeeklyFeatured(1)
    if (response.data.code !== 200) throw new Error(response.data.msg || '精选加载失败')
    featured.value = (response.data.data || [])[0] || null
  } catch {
    featured.value = null
  } finally {
    featuredLoading.value = false
  }
}
const loadHotArticles = async () => {
  hotLoading.value = true
  hotError.value = ''
  try {
    const response = await getHotArticles(3)
    if (response.data.code !== 200) throw new Error(response.data.msg || '推荐加载失败')
    hotList.value = response.data.data || []
  } catch (error) {
    hotError.value = error.response?.data?.msg || error.message || '推荐加载失败'
  } finally {
    hotLoading.value = false
  }
}
const loadStats = async () => {
  try {
    const response = await getArticleList()
    const list = response.data?.data || []
    stats.articles = list.length
    stats.views = list.reduce((sum, article) => sum + (article.viewCount || 0), 0)
    stats.likes = list.reduce((sum, article) => sum + (article.likeCount || 0), 0)
  } catch {
    /* 文章列表组件会展示自己的错误状态 */
  }
}
const loadTags = async () => {
  tagLoading.value = true
  tagError.value = ''
  try {
    const response = await getHotTags(12)
    if (response.data.code !== 200) throw new Error(response.data.msg || '标签加载失败')
    tags.value = response.data.data || []
  } catch (error) {
    tagError.value = error.response?.data?.msg || error.message || '标签加载失败'
  } finally {
    tagLoading.value = false
  }
}
onMounted(() => {
  loadStats()
  loadTags()
  loadFeatured()
  loadHotArticles()
})
</script>

<style scoped>
.hero-section {
  min-height: calc(100vh - var(--header-offset));
  overflow: hidden;
  border-bottom: 1px solid var(--line);
}
.hero-grid {
  display: grid;
  grid-template-columns: 7fr 5fr;
  align-items: center;
  gap: 48px;
  padding-top: 64px;
  padding-bottom: 88px;
}
.hero-copy {
  max-width: 680px;
}
.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 6px 12px;
  border-radius: 999px;
  color: var(--brand-dark);
  background: var(--brand-soft);
  font-size: 12px;
  font-weight: 600;
}
.hero-kicker span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--brand);
}
.hero-copy h1 {
  margin: 28px 0 22px;
  font: 600 clamp(44px, 6vw, 76px)/1.08 var(--font-display);
  letter-spacing: -0.025em;
}
.hero-copy h1 span {
  color: var(--brand);
}
.hero-copy > p {
  max-width: 610px;
  margin: 0;
  color: var(--muted);
  font-size: 18px;
  line-height: 1.65;
}
.hero-actions {
  margin-top: 30px;
}
.hero-actions :deep(.el-button) {
  padding: 14px 23px;
}
.hero-stats {
  display: flex;
  align-items: center;
  gap: 28px;
  padding-top: 31px;
}
.hero-stats div {
  display: grid;
  gap: 1px;
}
.hero-stats strong {
  color: var(--brand);
  font: 600 25px var(--font-body);
}
.hero-stats small {
  color: var(--muted);
  font-size: 12px;
}
.hero-stats i {
  width: 1px;
  height: 40px;
  background: var(--line);
}
.hero-visual {
  position: relative;
  width: min(100%, 430px);
  margin-left: auto;
}
.hero-image {
  aspect-ratio: 4 / 5;
  overflow: hidden;
  border-radius: 14px;
  box-shadow: var(--shadow-float);
}
.hero-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.image-fade {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(28, 25, 23, 0.18), transparent 55%);
  pointer-events: none;
}
.featured-note {
  position: absolute;
  bottom: -25px;
  left: -34px;
  width: 260px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--surface);
  box-shadow: var(--shadow-overlay);
}
.featured-note.is-clickable {
  cursor: pointer;
}
.featured-note.is-clickable:hover p {
  color: var(--brand-dark);
}
.featured-note small {
  display: block;
  margin-top: 6px;
  color: var(--muted);
  font-size: 11px;
}
.featured-note h3 {
  margin: 0 0 7px;
  font: 600 14px var(--font-display);
}
.featured-note p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
}
.stories-section {
  padding: 80px 0 105px;
  background: var(--surface);
}
.stories-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 45px;
}
.stories-heading h2 {
  margin: 0;
  font: 600 clamp(28px, 4vw, 40px) var(--font-display);
}
.stories-heading button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 0;
  border: 0;
  color: var(--brand);
  background: transparent;
  font-size: 14px;
  cursor: pointer;
}
.stories-grid {
  display: grid;
  grid-template-columns: 8fr 4fr;
  gap: 32px;
}
.community-sidebar {
  display: grid;
  align-content: start;
  gap: 24px;
}
.sidebar-card,
.join-card {
  padding: 24px;
  border: 1px solid var(--glass-border);
  border-radius: 10px;
  background: var(--glass-soft);
  -webkit-backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  backdrop-filter: blur(var(--glass-blur)) saturate(var(--glass-saturate));
  box-shadow: var(--glass-shadow);
}
.sidebar-card h3,
.join-card h3 {
  margin: 0 0 17px;
  font: 600 19px var(--font-display);
}
.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.tag-list .el-skeleton {
  flex: 1 1 100%;
}
.tag-list button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--ink);
  background: transparent;
  font-size: 12px;
  cursor: pointer;
}
.tag-list button:hover {
  color: var(--brand);
  background: var(--brand-soft);
  border-color: var(--brand-pale);
}
.tag-list button small {
  color: var(--muted);
  font-size: 11px;
  line-height: 1;
}
.tag-list button:hover small {
  color: var(--brand-dark);
}
.tag-list .tag-retry {
  width: 100%;
  justify-content: center;
  border-style: dashed;
  color: var(--muted);
}
.tag-list .tag-empty {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
}
.join-card {
  border-color: var(--brand);
  color: #fff;
  background: var(--brand);
}
.join-card p {
  margin: 0 0 18px;
  color: rgba(255, 255, 255, 0.88);
  font-size: 13px;
  line-height: 1.6;
}
.join-card :deep(.el-button) {
  width: 100%;
  border: 0;
  color: var(--brand);
  background: #fff;
}
.recommendations {
  display: grid;
  gap: 0;
}
.recommendations h3 {
  margin-bottom: 4px;
}
.recommendations button {
  display: grid;
  gap: 4px;
  padding: 14px 0;
  border: 0;
  border-top: 1px solid var(--line);
  color: var(--ink);
  background: transparent;
  text-align: left;
  cursor: pointer;
}
.recommendations button:hover strong {
  color: var(--brand);
}
.recommendations strong {
  font-size: 13px;
  font-weight: 600;
  line-height: 1.45;
}
.recommendations small {
  color: var(--muted);
  font-size: 11px;
}
.hero-copy,
.hero-visual {
  min-width: 0;
}
.hero-copy h1 {
  overflow-wrap: anywhere;
}
@media (max-width: 900px) {
  .hero-grid {
    grid-template-columns: 1fr;
    padding-top: 48px;
  }
  .hero-visual {
    width: 100%;
    max-width: 430px;
    margin: 0 auto;
  }
  .stories-grid {
    grid-template-columns: 1fr;
  }
  .community-sidebar {
    grid-template-columns: repeat(2, 1fr);
  }
  .recommendations {
    grid-column: 1 / -1;
  }
}
@media (max-width: 560px) {
  .hero-section {
    min-height: 0;
    overflow-x: hidden;
  }
  .hero-grid {
    gap: 36px;
    padding-top: 34px;
    padding-bottom: 75px;
  }
  .hero-copy h1 {
    margin-top: 22px;
    font-size: 40px;
    word-break: break-all;
  }
  .hero-copy > p {
    font-size: 15px;
    overflow-wrap: anywhere;
  }
  .hero-stats {
    gap: 17px;
  }
  .hero-stats strong {
    font-size: 21px;
  }
  .featured-note {
    left: 12px;
    width: 230px;
  }
  .stories-section {
    padding: 58px 0 70px;
  }
  .stories-heading {
    align-items: start;
    flex-direction: column;
    margin-bottom: 28px;
  }
  .community-sidebar {
    grid-template-columns: 1fr;
  }
}
</style>
