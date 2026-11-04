import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import UserArticles from '@/views/user/UserArticles.vue'
import UserActivities from '@/views/user/UserActivities.vue'

const { getPersonalArticles, getAllPersonalArticles, error, push } = vi.hoisted(() => ({
  getPersonalArticles: vi.fn(),
  getAllPersonalArticles: vi.fn(),
  error: vi.fn(),
  push: vi.fn(),
}))

// 组件只依赖 api 层，测试也只在 api 边界打桩（不再关心具体 URL）
// UserActivities 走 getPersonalArticles；UserArticles 走 getAllPersonalArticles（含草稿）
vi.mock('@/api/article', () => ({
  getPersonalArticles,
  getAllPersonalArticles,
  updateArticle: vi.fn(),
  deleteArticles: vi.fn(),
}))
vi.mock('vue-router', () => ({ useRouter: () => ({ push }) }))
vi.mock('element-plus', () => ({ ElMessage: { error }, ElMessageBox: { confirm: vi.fn() } }))

const slotStub = { template: '<div><slot name="header" /><slot /></div>' }
const stubs = Object.fromEntries(
  [
    'ElButton',
    'ElIcon',
    'ElSkeleton',
    'ElCard',
    'ElTag',
    'ElEmpty',
    'ElTimeline',
    'ElTimelineItem',
    'ElRadioGroup',
    'ElRadioButton',
    'Plus',
    'Calendar',
    'View',
    'Star',
  ].map((name) => [name, slotStub]),
)

describe.each([
  ['personal articles', UserArticles, getAllPersonalArticles, '还没有文章'],
  ['personal activities', UserActivities, getPersonalArticles, '暂无动态'],
])('%s', (_name, component, fetcher, emptyDescription) => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
  })

  it('fetches through the api layer without carrying a token in the URL', async () => {
    fetcher.mockResolvedValue({ data: { code: 200, data: [{ id: 10, title: 'My article' }] } })
    const wrapper = mount(component, { global: { stubs } })
    await flushPromises()

    expect(fetcher).toHaveBeenCalledExactlyOnceWith()
    expect(wrapper.text()).toContain('My article')
    expect(wrapper.find('.loading-container').exists()).toBe(false)
    wrapper.unmount()
  })

  it('renders an empty result without getting stuck loading', async () => {
    fetcher.mockResolvedValue({ data: { code: 200, data: null } })
    const wrapper = mount(component, { global: { stubs } })
    await flushPromises()

    expect(wrapper.find(`[description="${emptyDescription}"]`).exists()).toBe(true)
    expect(wrapper.find('.loading-container').exists()).toBe(false)
    wrapper.unmount()
  })

  it('reports request failures and clears the loading state', async () => {
    fetcher.mockRejectedValue(new Error('Service unavailable'))
    const wrapper = mount(component, { global: { stubs } })
    await flushPromises()

    expect(error).toHaveBeenCalledWith(expect.stringContaining('Service unavailable'))
    expect(wrapper.find('.loading-container').exists()).toBe(false)
    wrapper.unmount()
  })
})
