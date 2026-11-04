import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ArticleList from '@/views/article/ArticleList.vue'
import type { Article } from '@/api/article'

const { getArticleList, toggleLike, toggleCollect, getHotTags, getToken, push, query } = vi.hoisted(() => ({
  getArticleList: vi.fn(),
  toggleLike: vi.fn(),
  toggleCollect: vi.fn(),
  getHotTags: vi.fn(),
  getToken: vi.fn(),
  push: vi.fn(),
  query: { value: {} as Record<string, string> },
}))

vi.mock('@/api/article', () => ({ getArticleList, toggleLike }))
vi.mock('@/api/collection', () => ({ toggleCollect }))
vi.mock('@/api/tag', () => ({ getHotTags }))
vi.mock('@/utils/request', () => ({ getToken }))
vi.mock('@/stores/useUserId', () => ({
  default: () => ({ userId: null as number | null }),
}))
vi.mock('vue-router', () => ({
  useRouter: () => ({ push }),
  useRoute: () => ({ query: query.value, fullPath: '/layout/articles' }),
}))
vi.mock('element-plus', () => ({ ElMessage: { info: vi.fn(), error: vi.fn() } }))

const passthrough = { template: '<div><slot /><slot name="prefix" /></div>' }
const stubs = Object.fromEntries(['el-button', 'el-icon', 'el-input', 'el-skeleton'].map((name) => [name, passthrough]))

const article = (over: Partial<Article> = {}): Article => ({
  id: 1,
  title: '文章标题',
  summary: '摘要',
  authorName: '阿义有问题',
  userId: 2,
  status: '已发布',
  ...over,
})

const mountList = () => mount(ArticleList, { global: { stubs } })

describe('ArticleList（全部文章）', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    query.value = {}
    // 热门标签默认返回空，避免侧栏内容干扰主区断言
    getHotTags.mockResolvedValue({ data: { code: 200, data: [] } })
  })

  it('只渲染已发布文章，他人草稿不出现', async () => {
    getArticleList.mockResolvedValue({
      data: {
        code: 200,
        data: [
          article({ id: 1, title: '公开文章甲', status: '已发布' }),
          article({ id: 2, title: '别人的草稿', status: '草稿', userId: 3 }),
          article({ id: 3, title: '公开文章乙', status: '已发布' }),
        ],
      },
    })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.findAll('.article-card')).toHaveLength(2)
    expect(wrapper.text()).toContain('公开文章甲')
    expect(wrapper.text()).toContain('公开文章乙')
    expect(wrapper.text()).not.toContain('别人的草稿')
    expect(wrapper.text()).toContain('共 2 篇')
    wrapper.unmount()
  })

  it('按作者名筛选后只显示该作者的文章', async () => {
    getArticleList.mockResolvedValue({
      data: {
        code: 200,
        data: [
          article({ id: 1, title: '甲的文章', authorName: '阿义有问题' }),
          article({ id: 2, title: '乙的文章', authorName: '阿义在测试' }),
        ],
      },
    })
    query.value = { keyword: '阿义在测试' }

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.findAll('.article-card')).toHaveLength(1)
    expect(wrapper.text()).toContain('乙的文章')
    expect(wrapper.text()).not.toContain('甲的文章')
    expect(wrapper.find('.filter-bar').exists()).toBe(true)
    wrapper.unmount()
  })

  it('未登录时不显示草稿提示（草稿只对本人才有意义）', async () => {
    getToken.mockReturnValue(null)
    getArticleList.mockResolvedValue({
      data: { code: 200, data: [article({ id: 1, status: '已发布' })] },
    })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.find('.draft-note').exists()).toBe(false)
    wrapper.unmount()
  })

  it('接口失败时展示错误态并可重试', async () => {
    getArticleList.mockRejectedValueOnce(new Error('服务不可用')).mockResolvedValueOnce({
      data: { code: 200, data: [article({ id: 1 })] },
    })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.find('.state-card').exists()).toBe(true)
    expect(wrapper.text()).toContain('服务不可用')

    // 直接触发重试：stub 是透传组件、不转发 click，无法通过 DOM 交互
    await (wrapper.vm as unknown as { load: () => Promise<void> }).load()
    await flushPromises()

    expect(wrapper.findAll('.article-card')).toHaveLength(1)
    wrapper.unmount()
  })

  it('每张卡片展示浏览量、点赞数与收藏数', async () => {
    getArticleList.mockResolvedValue({
      data: { code: 200, data: [article({ id: 1, viewCount: 128, likeCount: 12, collectCount: 7 })] },
    })

    const wrapper = mountList()
    await flushPromises()

    const footer = wrapper.find('.article-footer').text()
    expect(footer).toContain('128')
    expect(footer).toContain('12')
    expect(footer).toContain('7')
    wrapper.unmount()
  })

  it('后端下发的 liked/collected 直接点亮按钮', async () => {
    getArticleList.mockResolvedValue({
      data: { code: 200, data: [article({ id: 1, liked: true, collected: true })] },
    })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.find('.like-button').classes()).toContain('liked')
    expect(wrapper.find('.collect-button').classes()).toContain('collected')
    wrapper.unmount()
  })

  it('收藏成功后按钮点亮，计数采用后端返回值而不是前端推算', async () => {
    getToken.mockReturnValue('token-1')
    getArticleList.mockResolvedValue({
      data: { code: 200, data: [article({ id: 1, collectCount: 7 })] },
    })
    toggleCollect.mockResolvedValue({ data: { code: 200, data: { collected: true, collectCount: 8 } } })

    const wrapper = mountList()
    await flushPromises()
    await wrapper.find('.collect-button').trigger('click')
    await flushPromises()

    expect(toggleCollect).toHaveBeenCalledWith(1)
    expect(wrapper.find('.collect-button').classes()).toContain('collected')
    expect(wrapper.find('.collect-button').text()).toContain('8')
    wrapper.unmount()
  })

  it('未登录点击收藏只跳转登录，不发收藏请求', async () => {
    getToken.mockReturnValue(null)
    getArticleList.mockResolvedValue({ data: { code: 200, data: [article({ id: 1 })] } })

    const wrapper = mountList()
    await flushPromises()
    await wrapper.find('.collect-button').trigger('click')
    await flushPromises()

    expect(toggleCollect).not.toHaveBeenCalled()
    expect(push).toHaveBeenCalled()
    wrapper.unmount()
  })

  it('侧栏分类给出真实篇数，点击后只显示该分类', async () => {
    getArticleList.mockResolvedValue({
      data: {
        code: 200,
        data: [
          article({ id: 1, title: 'Vue 实践', categoryId: 1 }),
          article({ id: 2, title: 'Python 爬虫', categoryId: 2 }),
          article({ id: 3, title: 'Vue 路由', categoryId: 1 }),
        ],
      },
    })

    const wrapper = mountList()
    await flushPromises()

    const items = wrapper.findAll('.cat-item')
    expect(items[0].text()).toContain('全部')
    expect(items[0].text()).toContain('3')
    const frontend = items.find((item) => item.text().includes('前端工程'))
    expect(frontend?.text()).toContain('2')

    await frontend?.trigger('click')
    expect(wrapper.findAll('.article-card')).toHaveLength(2)
    expect(wrapper.text()).not.toContain('Python 爬虫')
    expect(wrapper.findAll('.cat-item')[0].classes()).not.toContain('is-active')
    wrapper.unmount()
  })

  it('一次只显示 6 篇，点第 2 页看到剩下的', async () => {
    getArticleList.mockResolvedValue({
      data: {
        code: 200,
        data: Array.from({ length: 8 }, (_, index) =>
          article({ id: index + 1, title: `第 ${index + 1} 篇文章`, status: '已发布' }),
        ),
      },
    })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.findAll('.article-card')).toHaveLength(6)
    expect(wrapper.text()).toContain('第 6 篇文章')
    expect(wrapper.text()).not.toContain('第 7 篇文章')

    const secondPage = wrapper.findAll('.pager-num').find((node) => node.text() === '2')
    await secondPage?.trigger('click')

    expect(wrapper.findAll('.article-card')).toHaveLength(2)
    expect(wrapper.text()).toContain('第 7 篇文章')
    wrapper.unmount()
  })

  it('网格/列表切换改变卡片排列容器', async () => {
    getArticleList.mockResolvedValue({ data: { code: 200, data: [article({ id: 1 })] } })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.find('.card-grid').classes()).toContain('card-grid--grid')
    const listButton = wrapper.findAll('.view-btn')[1]
    await listButton.trigger('click')
    expect(wrapper.find('.card-grid').classes()).toContain('card-grid--list')
    wrapper.unmount()
  })

  it('热门标签点击后按标签名搜索', async () => {
    getHotTags.mockResolvedValue({
      data: { code: 200, data: [{ id: 9, name: 'Vue', articleCount: 3 }] },
    })
    getArticleList.mockResolvedValue({ data: { code: 200, data: [article({ id: 1 })] } })

    const wrapper = mountList()
    await flushPromises()

    expect(wrapper.find('.tag-pill').text()).toContain('Vue')
    await wrapper.find('.tag-pill').trigger('click')
    expect(push).toHaveBeenCalledWith({ path: '/layout/articles', query: { keyword: 'Vue' } })
    wrapper.unmount()
  })
})
