<template>
  <main class="home-page">
    <section class="hero">
      <div class="page-container hero-grid">
        <div class="hero-copy">
          <div class="hero-kicker"><i></i>杂志编辑风个人博客 · Glassmorphism Edition</div>
          <h1 class="hero-title">
            记录代码、设计与<br />思考的<span class="grad"><em class="latin">Narrative</em> 叙事空间</span>
          </h1>
          <p class="hero-lede">
            这里是 CodeSpace，一个为创作者打造的个人博客工作台。用文字沉淀灵感，用编辑视角重新组织技术与生活。
          </p>
          <div class="hero-actions">
            <button class="btn-primary" type="button" @click="goWorkspace">进入创作中心 →</button>
            <button class="btn-ghost" type="button" @click="goAsk">✦ 向文章库提问</button>
          </div>
          <div class="hero-stats">
            <div class="stat"><strong class="num">{{ stats.articles }}</strong><small>篇文章</small></div><i></i>
            <div class="stat"><strong class="num">{{ compact(stats.views) }}</strong><small>总阅读</small></div><i></i>
            <div class="stat"><strong class="num">{{ compact(stats.likes) }}</strong><small>获赞</small></div>
          </div>
        </div>
        <div class="hero-visual">
          <!-- 静态装饰：代码编辑器模拟块（与原型一致） -->
          <div class="editor-card">
            <div class="editor-bar">
              <span class="dot" style="background: #ff6b6b"></span><span class="dot" style="background: #ffc46b"></span
              ><span class="dot" style="background: #7dffc4"></span>
              <span class="filename">narrative-space.vue</span>
            </div>
            <div class="editor-body">
              <div><span class="ln">01</span><span class="c-cm">// 用文字沉淀灵感</span></div>
              <div><span class="ln">02</span><span class="c-kw">const</span> <span class="c-p">blog =</span> <span class="c-fn">createSpace</span><span class="c-p">({</span></div>
              <div><span class="ln">03</span>&nbsp;&nbsp;theme: <span class="c-str">'glassmorphism'</span><span class="c-p">,</span></div>
              <div><span class="ln">04</span>&nbsp;&nbsp;voice: <span class="c-str">'editorial'</span><span class="c-p">,</span></div>
              <div><span class="ln">05</span>&nbsp;&nbsp;stack: [<span class="c-str">'vue3'</span>, <span class="c-str">'vite'</span>, <span class="c-str">'redis'</span>]<span class="c-p">,</span></div>
              <div><span class="ln">06</span><span class="c-p">})</span><span class="caret"></span></div>
            </div>
          </div>
          <div v-if="featuredLoading" class="featured-card featured-note">
            <div class="fc-label">Weekly Featured</div>
            <el-skeleton :rows="2" animated />
          </div>
          <!-- 加载失败或还没有文章时整块隐藏：宁可空着，也不回落到写死的标题 -->
          <div
            v-else-if="featured"
            class="featured-card featured-note"
            role="link"
            tabindex="0"
            @click="openArticle(featured.id)"
            @keyup.enter="openArticle(featured.id)"
          >
            <div class="fc-spark">✦</div>
            <div class="fc-label">Weekly Featured</div>
            <h3>{{ featured.title }}</h3>
            <small>{{ rankMeta(featured) }}</small>
          </div>
        </div>
      </div>
    </section>

    <section class="block">
      <div class="page-container">
        <div class="block-head">
          <div>
            <span class="eyebrow">Latest Stories</span>
            <h2>最新文章<em>the latest issue</em></h2>
          </div>
          <button class="link-more" type="button" @click="goWorkspace">查看全部 →</button>
        </div>
        <div class="stories-grid">
          <ArticleSection />
          <aside class="side">
            <div class="side-card glass">
              <h3><i></i>热门标签</h3>
              <div class="tag-cloud">
                <el-skeleton v-if="tagLoading" :rows="2" animated />
                <button v-else-if="tagError" type="button" class="tag-pill tag-retry" @click="loadTags">
                  加载失败，点击重试
                </button>
                <template v-else-if="tags.length">
                  <button v-for="tag in tags" :key="tag.name" type="button" class="tag-pill" @click="searchTag(tag.name)">
                    {{ tag.name }}<small v-if="tag.articleCount">{{ tag.articleCount }}</small>
                  </button>
                </template>
                <p v-else class="tag-empty">还没有标签，发布文章时即可添加</p>
              </div>
            </div>
            <div class="side-card glass recommendations">
              <h3><i style="background: var(--amber); box-shadow: 0 0 10px var(--amber)"></i>推荐阅读</h3>
              <el-skeleton v-if="hotLoading" :rows="3" animated />
              <button v-else-if="hotError" type="button" class="tag-retry" @click="loadHotArticles">
                加载失败，点击重试
              </button>
              <template v-else-if="hotList.length">
                <button
                  v-for="(item, index) in hotList"
                  :key="item.id"
                  type="button"
                  class="rank-item"
                  @click="openArticle(item.id)"
                >
                  <span class="rank-no">{{ index + 1 }}</span>
                  <div>
                    <h4>{{ item.title }}</h4>
                    <small>{{ rankMeta(item) }}</small>
                  </div>
                </button>
              </template>
              <p v-else class="tag-empty">还没有可推荐的文章</p>
            </div>
            <div class="join-card">
              <h3>加入创作者社区</h3>
              <p>与 3,000+ 开发者分享你的技术见解与设计灵感。</p>
              <button class="btn-primary" type="button" @click="goWorkspace">立即加入</button>
            </div>
          </aside>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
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
/** 原型 hero 第二个按钮：去 AI 客服向文章库提问 */
const goAsk = () => router.push('/layout/customerService')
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
/* ================= Hero（原型 256-300） ================= */
.hero {
  padding: 88px 0 40px;
}
.hero-grid {
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 56px;
  align-items: center;
}
.hero-copy,
.hero-visual {
  min-width: 0;
}
.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 8px 18px;
  border-radius: 999px;
  font-size: 13px;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  margin-bottom: 26px;
}
.hero-kicker i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--mint);
  box-shadow: 0 0 12px var(--mint);
  animation: pulse 2.4s infinite;
}
@keyframes pulse {
  50% {
    opacity: 0.4;
  }
}
h1.hero-title {
  margin: 0 0 22px;
  font-family: var(--font-display);
  font-weight: 900;
  font-size: clamp(40px, 5vw, 64px);
  line-height: 1.2;
  overflow-wrap: anywhere;
}
h1.hero-title .grad {
  background: linear-gradient(100deg, var(--cyan) 5%, var(--violet) 45%, var(--magenta) 90%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  font-style: normal;
}
h1.hero-title .latin {
  font-family: var(--font-latin);
  font-weight: 400;
  font-style: italic;
}
.hero-lede {
  max-width: 34em;
  margin: 0 0 34px;
  font-size: 15.5px;
  color: var(--ink-dim);
}
.hero-actions {
  display: flex;
  gap: 16px;
  align-items: center;
  margin-bottom: 44px;
  flex-wrap: wrap;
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
  backdrop-filter: blur(10px);
  transition: all 0.3s;
}
.btn-ghost:hover {
  background: rgba(255, 255, 255, 0.11);
  transform: translateY(-2px);
}
.hero-stats {
  display: flex;
  align-items: center;
  gap: 28px;
}
.hero-stats .stat {
  display: flex;
  flex-direction: column;
}
.hero-stats strong {
  font-family: var(--font-latin);
  font-size: 32px;
  font-weight: 600;
  line-height: 1.1;
  background: linear-gradient(120deg, #fff, rgba(255, 255, 255, 0.55));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.hero-stats small {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink-faint);
  letter-spacing: 0.12em;
}
.hero-stats i {
  width: 1px;
  height: 40px;
  background: linear-gradient(180deg, transparent, rgba(255, 255, 255, 0.25), transparent);
}

.hero-visual {
  position: relative;
}
.editor-card {
  overflow: hidden;
  border-radius: var(--radius-lg);
  background: rgba(16, 19, 38, 0.55);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(20px) saturate(150%);
  -webkit-backdrop-filter: blur(20px) saturate(150%);
  box-shadow: var(--shadow-lift), inset 0 1px 0 rgba(255, 255, 255, 0.14);
  animation: floaty 7s ease-in-out infinite;
}
@keyframes floaty {
  50% {
    transform: translateY(-12px);
  }
}
.editor-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 13px 18px;
  background: rgba(255, 255, 255, 0.045);
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.editor-bar .dot {
  width: 11px;
  height: 11px;
  border-radius: 50%;
}
.editor-bar .filename {
  margin-left: 10px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-faint);
}
.editor-body {
  padding: 22px 24px 26px;
  font-family: var(--font-mono);
  font-size: 13px;
  line-height: 2.05;
}
.editor-body .ln {
  display: inline-block;
  width: 26px;
  color: rgba(238, 240, 255, 0.22);
  user-select: none;
}
.c-kw {
  color: var(--magenta);
}
.c-fn {
  color: var(--cyan);
}
.c-str {
  color: var(--mint);
}
.c-cm {
  color: rgba(238, 240, 255, 0.3);
  font-style: italic;
}
.c-p {
  color: var(--ink-dim);
}
.caret {
  display: inline-block;
  width: 8px;
  height: 16px;
  vertical-align: -3px;
  background: var(--cyan);
  box-shadow: 0 0 8px var(--cyan);
  animation: blink 1.1s steps(1) infinite;
}
@keyframes blink {
  50% {
    opacity: 0;
  }
}
.featured-card {
  position: absolute;
  right: -20px;
  bottom: -30px;
  width: 292px;
  padding: 20px 22px;
  border-radius: var(--radius-md);
  cursor: pointer;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(26px) saturate(180%);
  -webkit-backdrop-filter: blur(26px) saturate(180%);
  box-shadow: var(--shadow-lift), inset 0 1px 0 rgba(255, 255, 255, 0.3);
  transition: transform 0.4s cubic-bezier(0.22, 0.9, 0.3, 1);
  animation: floaty 7s ease-in-out 0.9s infinite;
}
.featured-card:hover {
  transform: translateY(-6px) scale(1.02);
}
.featured-card .fc-label {
  margin-bottom: 10px;
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.3em;
  color: var(--amber);
  text-transform: uppercase;
}
.featured-card h3 {
  margin: 0 0 10px;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.featured-card small {
  font-size: 12px;
  color: var(--ink-faint);
}
.fc-spark {
  position: absolute;
  top: -14px;
  right: -14px;
  width: 52px;
  height: 52px;
  border-radius: 16px;
  display: grid;
  place-items: center;
  font-size: 22px;
  transform: rotate(8deg);
  background: linear-gradient(135deg, var(--amber), var(--magenta));
  box-shadow: 0 8px 24px rgba(255, 160, 130, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.4);
}

/* ================= 区块头 + Stories 布局（原型 301-311） ================= */
.block {
  padding: 66px 0 30px;
}
.block-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 34px;
}
.block-head .eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.block-head .eyebrow::before {
  content: '';
  width: 26px;
  height: 1px;
  background: linear-gradient(90deg, var(--cyan), transparent);
}
.block-head h2 {
  margin: 12px 0 0;
  font-family: var(--font-display);
  font-size: clamp(26px, 3vw, 38px);
  font-weight: 900;
}
.block-head h2 em {
  margin-left: 14px;
  font-family: var(--font-latin);
  font-weight: 400;
  font-style: italic;
  font-size: 0.62em;
  color: var(--ink-faint);
}
.link-more {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 18px;
  border: 1px solid transparent;
  border-radius: 999px;
  color: var(--ink-dim);
  background: none;
  font-size: 14px;
  font-family: var(--font-body);
  text-decoration: none;
  cursor: pointer;
  transition: all 0.3s;
}
.link-more:hover {
  color: var(--ink);
  border-color: var(--glass-border);
  background: rgba(255, 255, 255, 0.06);
}
.stories-grid {
  display: grid;
  grid-template-columns: 1fr 330px;
  gap: 28px;
  align-items: start;
}

/* ================= 侧栏（原型 331-355） ================= */
aside.side {
  position: sticky;
  top: 96px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.side-card {
  padding: 24px;
  border-radius: var(--radius-md);
}
.side-card h3 {
  display: flex;
  align-items: center;
  gap: 9px;
  margin: 0 0 16px;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
}
.side-card h3 i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--violet);
  box-shadow: 0 0 10px var(--violet);
}
.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
}
.tag-cloud .el-skeleton {
  flex: 1 1 100%;
}
.tag-pill {
  padding: 7px 15px;
  border: 1px solid rgba(255, 255, 255, 0.11);
  border-radius: 999px;
  color: var(--ink-dim);
  background: rgba(255, 255, 255, 0.05);
  font-size: 12.5px;
  font-family: var(--font-body);
  cursor: pointer;
  transition: all 0.3s;
}
.tag-pill:hover {
  color: #0b0d1c;
  background: linear-gradient(120deg, var(--cyan), var(--mint));
  border-color: transparent;
  transform: translateY(-2px);
}
.tag-pill small {
  margin-left: 4px;
  font-family: var(--font-mono);
  font-size: 10px;
  opacity: 0.65;
}
.tag-retry {
  width: 100%;
  padding: 9px 15px;
  border: 1px dashed rgba(255, 255, 255, 0.18);
  border-radius: 999px;
  color: var(--ink-faint);
  background: rgba(255, 255, 255, 0.04);
  font-size: 12.5px;
  font-family: var(--font-body);
  cursor: pointer;
  transition: all 0.3s;
}
.tag-retry:hover {
  color: var(--ink);
  background: rgba(255, 255, 255, 0.08);
}
.tag-empty {
  margin: 0;
  font-size: 12.5px;
  color: var(--ink-faint);
  line-height: 1.6;
}
.rank-item {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  width: 100%;
  padding: 12px 10px;
  border: none;
  border-radius: var(--radius-sm);
  color: inherit;
  background: none;
  font-family: var(--font-body);
  text-align: left;
  cursor: pointer;
  transition: background 0.3s;
}
.rank-item:hover {
  background: rgba(255, 255, 255, 0.07);
}
.rank-no {
  flex: none;
  width: 28px;
  font-family: var(--font-latin);
  font-size: 20px;
  font-weight: 700;
  line-height: 1.2;
  background: linear-gradient(120deg, var(--cyan), var(--violet));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.rank-item:first-of-type .rank-no {
  background: linear-gradient(120deg, var(--amber), var(--magenta));
  -webkit-background-clip: text;
  background-clip: text;
}
.rank-item h4 {
  margin: 0;
  font-size: 13.5px;
  font-weight: 500;
  line-height: 1.55;
}
.rank-item small {
  font-size: 11.5px;
  color: var(--ink-faint);
  font-family: var(--font-mono);
}
.join-card {
  position: relative;
  overflow: hidden;
  padding: 26px 24px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: var(--radius-md);
  background: linear-gradient(140deg, rgba(167, 139, 255, 0.2), rgba(89, 227, 255, 0.12) 55%, rgba(255, 122, 217, 0.16));
  backdrop-filter: blur(var(--blur));
  -webkit-backdrop-filter: blur(var(--blur));
  box-shadow: var(--shadow-glass), inset 0 1px 0 rgba(255, 255, 255, 0.25);
}
.join-card h3 {
  margin: 0 0 8px;
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
}
.join-card p {
  margin: 0 0 18px;
  font-size: 13px;
  color: var(--ink-dim);
}
.join-card .btn-primary {
  width: 100%;
  justify-content: center;
}

@media (prefers-reduced-motion: reduce) {
  .editor-card,
  .featured-card,
  .hero-kicker i {
    animation: none;
  }
}
/* ================= 响应式（原型 651-669） ================= */
@media (max-width: 1020px) {
  .hero-grid {
    grid-template-columns: 1fr;
    gap: 36px;
  }
  .stories-grid {
    grid-template-columns: 1fr;
  }
  aside.side {
    position: static;
  }
  .featured-card {
    right: 6px;
    bottom: -26px;
  }
}
@media (max-width: 560px) {
  .hero {
    padding: 40px 0 48px;
  }
  .hero-stats {
    gap: 18px;
  }
  .hero-stats strong {
    font-size: 26px;
  }
  .featured-card {
    width: min(292px, 100%);
  }
}
</style>
