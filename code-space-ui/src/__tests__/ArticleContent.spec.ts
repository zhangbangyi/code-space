import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { reactive } from 'vue'
import ArticleContent from '@/components/article/ArticleContent.vue'

const { getArticleDetail, toggleLike, toggleCollect, getToken, error, push, routeParams } = vi.hoisted(() => ({
  getArticleDetail: vi.fn(),
  toggleLike: vi.fn(),
  toggleCollect: vi.fn(),
  getToken: vi.fn(),
  error: vi.fn(),
  push: vi.fn(),
  routeParams: { value: {} as Record<string, string> },
}))

vi.mock('@/api/article', () => ({ getArticleDetail, toggleLike }))
vi.mock('@/api/collection', () => ({ toggleCollect }))
vi.mock('@/utils/request', () => ({ getToken }))
vi.mock('element-plus', () => ({ ElMessage: { error, info: vi.fn() } }))
// route.params 用响应式对象模拟，以便测试中改变 articleId 触发 watch
vi.mock('vue-router', () => ({
  useRoute: () => ({ params: routeParams.value, fullPath: '/article/1' }),
  useRouter: () => ({ push }),
}))
vi.mock('@/components/comment/Comment.vue', () => ({ default: { template: '<div class="comment-stub" />' } }))

const passthrough = { template: '<div><slot /></div>' }
// el-result / el-skeleton 靠 props 表达状态，透传 stub 不渲染文本，用带标记的 stub 便于断言分支
const resultStub = {
  props: ['title', 'subTitle', 'icon'],
  template: '<div class="result-stub" :data-title="title"><slot name="extra" /></div>',
}
const skeletonStub = { template: '<div class="skeleton-stub" />' }
const stubs = {
  'el-card': passthrough,
  'el-button': passthrough,
  'el-divider': passthrough,
  'el-icon': passthrough,
  'el-result': resultStub,
  'el-skeleton': skeletonStub,
}

const detail = (over: Record<string, unknown> = {}) => ({
  data: {
    code: 200,
    data: { title: '标题', content: '<p>正文</p>', authorName: '作者', createdAt: '2026-01-01', ...over },
  },
})

describe('ArticleContent', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    routeParams.value = {}
  })

  it('首次渲染就拉取文章（不依赖 onMounted）', async () => {
    routeParams.value = reactive({ articleId: '1' })
    getArticleDetail.mockResolvedValue(detail({ title: '第一篇文章' }))

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()

    expect(getArticleDetail).toHaveBeenCalledWith('1')
    expect(wrapper.text()).toContain('第一篇文章')
    expect(wrapper.html()).toContain('正文')
    wrapper.unmount()
  })

  it('切换文章 id 时重新拉取，而不是停留在旧内容或空白', async () => {
    routeParams.value = reactive({ articleId: '1' })
    getArticleDetail.mockResolvedValue(detail({ title: '第一篇文章' }))

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()
    expect(wrapper.text()).toContain('第一篇文章')

    // 模拟从文章 1 跳到文章 2（组件被复用、不会重新挂载）
    getArticleDetail.mockResolvedValue(detail({ title: '第二篇文章' }))
    routeParams.value.articleId = '2'
    await flushPromises()

    expect(getArticleDetail).toHaveBeenCalledWith('2')
    expect(wrapper.text()).toContain('第二篇文章')
    expect(wrapper.text()).not.toContain('第一篇文章')
    wrapper.unmount()
  })

  it('后端返回 data=null（无权限或已删除）时展示提示而不是空白', async () => {
    routeParams.value = reactive({ articleId: '9' })
    getArticleDetail.mockResolvedValue({ data: { code: 200, data: null } })

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()

    expect(wrapper.find('.result-stub').attributes('data-title')).toBe('文章暂不可访问')
    expect(wrapper.find('.article-detail').exists()).toBe(true)
    wrapper.unmount()
  })

  it('请求失败时展示可重试的错误态', async () => {
    routeParams.value = reactive({ articleId: '1' })
    getArticleDetail
      .mockRejectedValueOnce(new Error('服务不可用'))
      .mockResolvedValueOnce(detail({ title: '恢复后的文章' }))

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()
    expect(wrapper.find('.result-stub').attributes('data-title')).toBe('文章加载失败')

    await (wrapper.vm as unknown as { loadArticle: () => Promise<void> }).loadArticle()
    await flushPromises()
    expect(wrapper.text()).toContain('恢复后的文章')
    expect(wrapper.find('.result-stub').exists()).toBe(false)
    wrapper.unmount()
  })

  it('详情页对所有人展示浏览、点赞与收藏计数', async () => {
    routeParams.value = reactive({ articleId: '1' })
    getArticleDetail.mockResolvedValue(detail({ viewCount: 36, likeCount: 5, collectCount: 2 }))

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()

    const metrics = wrapper.find('.byline-metrics').text()
    expect(metrics).toContain('36')
    expect(metrics).toContain('5')
    expect(metrics).toContain('2')
    wrapper.unmount()
  })

  it('收藏后按钮状态与计数采用后端返回值', async () => {
    getToken.mockReturnValue('token-1')
    routeParams.value = reactive({ articleId: '1' })
    getArticleDetail.mockResolvedValue(detail({ collectCount: 2 }))
    toggleCollect.mockResolvedValue({ data: { code: 200, data: { collected: true, collectCount: 3 } } })

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()

    const collectButton = wrapper.findAll('.interact-bar .btn-ghost')[1]
    await collectButton.trigger('click')
    await flushPromises()

    expect(toggleCollect).toHaveBeenCalledWith(1)
    expect(wrapper.find('.byline-metrics').text()).toContain('3')
    expect(wrapper.findAll('.interact-bar .btn-ghost')[1].classes()).toContain('marked')
    wrapper.unmount()
  })

  it('未登录时只引导登录，不发收藏请求', async () => {
    getToken.mockReturnValue(null)
    routeParams.value = reactive({ articleId: '1' })
    getArticleDetail.mockResolvedValue(detail({}))

    const wrapper = mount(ArticleContent, { global: { stubs } })
    await flushPromises()

    await wrapper.findAll('.interact-bar .btn-ghost')[1].trigger('click')
    await flushPromises()

    expect(toggleCollect).not.toHaveBeenCalled()
    expect(push).toHaveBeenCalled()
    wrapper.unmount()
  })
})
