import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createRouter, createWebHashHistory } from 'vue-router'
import ElementPlus from 'element-plus'

/**
 * 集成回归：直接用「真实路由 + 真实页面组件」挂载应用，
 * 只把网络层打桩。用于覆盖"点了文章再后退，页面只剩导航栏的空白"这类
 * 只有在真实路由切换下才暴露的问题。
 */
const article = (over: Record<string, unknown> = {}) => ({
  id: 1,
  title: '公开文章',
  summary: '摘要',
  authorName: '作者',
  userId: 2,
  status: '已发布',
  createdAt: '2026-01-01 10:00:00',
  viewCount: 1,
  likeCount: 0,
  ...over,
})

vi.mock('@/api/article', () => ({
  getArticleList: vi.fn(async () => ({ data: { code: 200, data: [article(), article({ id: 2, title: '第二篇' })] } })),
  getArticleDetail: vi.fn(async () => ({
    data: {
      code: 200,
      data: { id: 1, title: '文章标题', content: '<p>正文内容</p>', authorName: '作者', createdAt: '2026-01-01' },
    },
  })),
  getPersonalArticles: vi.fn(async () => ({ data: { code: 200, data: [] } })),
  getAllPersonalArticles: vi.fn(async () => ({ data: { code: 200, data: [] } })),
  publishArticle: vi.fn(),
  updateArticle: vi.fn(),
  deleteArticles: vi.fn(),
  toggleLike: vi.fn(),
}))
vi.mock('@/api/collection', () => ({
  toggleCollect: vi.fn(async () => ({ data: { code: 200, data: { collected: true, collectCount: 1 } } })),
  cancelCollect: vi.fn(),
  getMyCollections: vi.fn(async () => ({ data: { code: 200, data: [] } })),
}))
vi.mock('@/api/tag', () => ({
  getHotTags: vi.fn(async () => ({ data: { code: 200, data: [] } })),
  getAllTags: vi.fn(async () => ({ data: { code: 200, data: [] } })),
}))
vi.mock('@/api/comment', () => ({
  getComments: vi.fn(async () => ({ data: { code: 200, data: [] } })),
  addComment: vi.fn(),
}))
vi.mock('@/api/user', () => ({ getProfile: vi.fn(async () => ({ data: { code: 200, data: null } })) }))

const createTestRouter = () =>
  createRouter({
    history: createWebHashHistory(),
    routes: [
      { path: '/', redirect: '/layout/articles' },
      {
        path: '/layout',
        component: () => import('@/layouts/DefaultLayout.vue'),
        children: [
          { path: 'articles', name: 'ArticleList', component: () => import('@/views/article/ArticleList.vue') },
          { path: 'articleHome', name: 'ArticleHome', component: () => import('@/views/article/ArticleHome.vue') },
        ],
      },
      {
        path: '/article/:articleId',
        name: 'ArticleDetail',
        component: () => import('@/views/article/ArticleDetail.vue'),
      },
    ],
  })

describe('路由集成：全部文章 ↔ 文章详情', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('进入「全部文章」能渲染出文章列表', async () => {
    const router = createTestRouter()
    await router.push('/layout/articles')
    await router.isReady()

    const App = (await import('@/App.vue')).default
    const wrapper = mount(App, { global: { plugins: [router, createPinia(), ElementPlus] } })
    await flushPromises()
    await flushPromises()

    expect(wrapper.text()).toContain('全部文章')
    expect(wrapper.findAll('.article-card')).toHaveLength(2)
    expect(wrapper.text()).toContain('公开文章')
    wrapper.unmount()
  })

  it('从文章详情返回列表，页面仍然渲染出列表（不再空白）', async () => {
    const router = createTestRouter()
    await router.push('/layout/articles')
    await router.isReady()

    const App = (await import('@/App.vue')).default
    const wrapper = mount(App, { global: { plugins: [router, createPinia(), ElementPlus] } })
    await flushPromises()
    await flushPromises()
    expect(wrapper.findAll('.article-card')).toHaveLength(2)

    // 点进文章详情
    await router.push('/article/1')
    await flushPromises()
    await flushPromises()
    expect(wrapper.text()).toContain('正文内容')

    // 返回列表（模拟后退：jsdom 下 history.back 不触发导航，这里直接切回同一路径）
    await router.push('/layout/articles')
    await flushPromises()
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/layout/articles')
    expect(wrapper.findAll('.article-card').length).toBeGreaterThan(0)
    expect(wrapper.text()).toContain('公开文章')
    wrapper.unmount()
  })

  it('直接打开文章详情也能渲染正文（不残留上一个页面）', async () => {
    const router = createTestRouter()
    await router.push('/layout/articles')
    await router.isReady()

    const App = (await import('@/App.vue')).default
    const wrapper = mount(App, { global: { plugins: [router, createPinia(), ElementPlus] } })
    await flushPromises()

    await router.push('/article/1')
    await flushPromises()
    await flushPromises()

    expect(router.currentRoute.value.matched.at(-1)?.name).toBe('ArticleDetail')
    expect(wrapper.text()).toContain('正文内容')
    expect(wrapper.text()).not.toContain('ALL STORIES')
    wrapper.unmount()
  })
})
