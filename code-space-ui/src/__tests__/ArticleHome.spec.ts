import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ArticleHome from '@/views/article/ArticleHome.vue'
import type { Article } from '@/api/article'

const { getArticleList, getWeeklyFeatured, getHotArticles, getHotTags, push } = vi.hoisted(() => ({
  getArticleList: vi.fn(),
  getWeeklyFeatured: vi.fn(),
  getHotArticles: vi.fn(),
  getHotTags: vi.fn(),
  push: vi.fn(),
}))

vi.mock('@/api/article', () => ({ getArticleList, getWeeklyFeatured, getHotArticles }))
vi.mock('@/api/tag', () => ({ getHotTags }))
vi.mock('vue-router', () => ({
  useRouter: () => ({ push }),
  useRoute: () => ({ query: {}, fullPath: '/layout/articleHome' }),
}))

const passthrough = { template: '<div><slot /><slot name="prefix" /></div>' }
const stubs = {
  ...Object.fromEntries(['el-button', 'el-icon', 'el-input', 'el-skeleton'].map((name) => [name, passthrough])),
  // 文章流有自己的一份测试，这里只关心首页两张卡片
  ArticleSection: true,
}

const ok = (data: Article[]) => ({ data: { code: 200, data } })

const ranked = (over: Partial<Article> = {}): Article => ({
  id: 1,
  title: '真实热度榜文章',
  authorName: '阿义有问题',
  status: '已发布',
  viewCount: 120,
  likeCount: 8,
  collectCount: 3,
  ...over,
})

const mountHome = async () => {
  const wrapper = mount(ArticleHome, { global: { stubs } })
  await flushPromises()
  return wrapper
}

describe('ArticleHome 本周精选', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    getArticleList.mockResolvedValue(ok([]))
    getHotTags.mockResolvedValue({ data: { code: 200, data: [] } })
    getHotArticles.mockResolvedValue(ok([]))
  })

  it('渲染热度榜第一条的真实标题与计数', async () => {
    getWeeklyFeatured.mockResolvedValue(ok([ranked({ id: 9, title: '本周第一名的文章' })]))

    const wrapper = await mountHome()
    const note = wrapper.find('.featured-note')

    expect(note.exists()).toBe(true)
    expect(note.text()).toContain('本周第一名的文章')
    expect(note.text()).toContain('8 点赞')
    expect(note.text()).toContain('3 收藏')
    // 写死的占位标题不能再出现
    expect(note.text()).not.toContain('TypeScript')
    wrapper.unmount()
  })

  it('点击精选卡片跳到对应文章详情', async () => {
    getWeeklyFeatured.mockResolvedValue(ok([ranked({ id: 9 })]))

    const wrapper = await mountHome()
    await wrapper.find('.featured-note').trigger('click')

    expect(push).toHaveBeenCalledWith('/article/9')
    wrapper.unmount()
  })

  it('精选接口失败时整块隐藏，不回落到假数据', async () => {
    getWeeklyFeatured.mockRejectedValue(new Error('boom'))

    const wrapper = await mountHome()

    expect(wrapper.find('.featured-note').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('本周精选')
    wrapper.unmount()
  })

  it('还没有已发布文章时不渲染精选卡片', async () => {
    getWeeklyFeatured.mockResolvedValue(ok([]))

    const wrapper = await mountHome()

    expect(wrapper.find('.featured-note').exists()).toBe(false)
    wrapper.unmount()
  })
})

describe('ArticleHome 推荐阅读', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    getArticleList.mockResolvedValue(ok([]))
    getHotTags.mockResolvedValue({ data: { code: 200, data: [] } })
    getWeeklyFeatured.mockResolvedValue(ok([]))
  })

  it('渲染热度榜条目，副标题用真实计数而不是编造阅读时长', async () => {
    getHotArticles.mockResolvedValue(ok([ranked({ id: 1, title: '热榜第一' }), ranked({ id: 2, title: '热榜第二' })]))

    const wrapper = await mountHome()
    const items = wrapper.findAll('.recommendations button')

    expect(items).toHaveLength(2)
    expect(items[0].text()).toContain('热榜第一')
    expect(items[0].text()).toContain('120 阅读')
    expect(wrapper.text()).not.toContain('分钟阅读')
    wrapper.unmount()
  })

  it('点击推荐条目进入对应文章', async () => {
    getHotArticles.mockResolvedValue(ok([ranked({ id: 7, title: '热榜第一' })]))

    const wrapper = await mountHome()
    await wrapper.find('.recommendations button').trigger('click')

    expect(push).toHaveBeenCalledWith('/article/7')
    wrapper.unmount()
  })

  it('加载失败给出重试入口，点击后重新请求', async () => {
    getHotArticles.mockRejectedValueOnce(new Error('boom')).mockResolvedValueOnce(ok([ranked()]))

    const wrapper = await mountHome()
    const retry = wrapper.find('.tag-retry')

    expect(retry.text()).toContain('加载失败')
    await retry.trigger('click')
    await flushPromises()

    expect(getHotArticles).toHaveBeenCalledTimes(2)
    expect(wrapper.find('.recommendations button').text()).toContain('真实热度榜文章')
    wrapper.unmount()
  })

  it('热榜为空时显示空态', async () => {
    getHotArticles.mockResolvedValue(ok([]))

    const wrapper = await mountHome()

    expect(wrapper.find('.recommendations .tag-empty').text()).toContain('还没有可推荐的文章')
    wrapper.unmount()
  })
})
