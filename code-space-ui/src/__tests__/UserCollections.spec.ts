import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import UserCollections from '@/views/user/UserCollections.vue'

const { getMyCollections, cancelCollect, success, error, push, confirm } = vi.hoisted(() => ({
  getMyCollections: vi.fn(),
  cancelCollect: vi.fn(),
  success: vi.fn(),
  error: vi.fn(),
  push: vi.fn(),
  confirm: vi.fn(),
}))

vi.mock('@/api/collection', () => ({ getMyCollections, cancelCollect }))
vi.mock('vue-router', () => ({ useRouter: () => ({ push }) }))
vi.mock('element-plus', () => ({
  ElMessage: { success, error },
  ElMessageBox: { confirm },
}))

const passthrough = { template: '<div><slot /></div>' }
// el-card 的按钮在 header 插槽里，stub 必须把该插槽渲染出来才能点击
const cardStub = { template: '<div class="collection-card"><slot name="header" /><slot /></div>' }
// el-button 渲染成真实 button，测试才能用 .collection-card button 定位「查看 / 取消收藏」
const buttonStub = { template: '<button type="button"><slot /></button>' }
const emptyStub = { template: '<div class="empty-stub"><slot /></div>' }
const stubs = {
  'el-card': cardStub,
  'el-button': buttonStub,
  'el-icon': passthrough,
  'el-skeleton': passthrough,
  'el-empty': emptyStub,
}

const collected = (over: Record<string, unknown> = {}) => ({
  id: 1,
  title: '被收藏的文章',
  summary: '摘要',
  authorName: '作者',
  createdAt: '2026-01-01 10:00:00',
  viewCount: 20,
  likeCount: 3,
  collectCount: 9,
  collected: true,
  ...over,
})

const mountPage = () => mount(UserCollections, { global: { stubs } })

describe('UserCollections（我的收藏）', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    confirm.mockResolvedValue('confirm')
  })

  it('渲染后端返回的收藏文章与互动计数', async () => {
    getMyCollections.mockResolvedValue({
      data: { code: 200, data: [collected(), collected({ id: 2, title: '第二篇' })] },
    })

    const wrapper = mountPage()
    await flushPromises()

    expect(getMyCollections).toHaveBeenCalledTimes(1)
    expect(wrapper.findAll('.collection-card')).toHaveLength(2)
    expect(wrapper.text()).toContain('第二篇')
    expect(wrapper.text()).toContain('共收藏 2 篇文章')
    // 浏览 / 点赞 / 收藏三个计数都要看得见
    expect(wrapper.text()).toContain('20')
    expect(wrapper.text()).toContain('3')
    expect(wrapper.text()).toContain('9')
    wrapper.unmount()
  })

  it('没有收藏时展示空状态', async () => {
    getMyCollections.mockResolvedValue({ data: { code: 200, data: [] } })

    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.find('.empty-stub').exists()).toBe(true)
    wrapper.unmount()
  })

  it('确认后取消收藏并把该文章移出列表', async () => {
    getMyCollections.mockResolvedValue({ data: { code: 200, data: [collected(), collected({ id: 2 })] } })
    cancelCollect.mockResolvedValue({ data: { code: 200, data: { collected: false, collectCount: 8 } } })

    const wrapper = mountPage()
    await flushPromises()

    // 卡片内按钮依次为「查看」「取消收藏」
    await wrapper.findAll('.collection-card button')[1].trigger('click')
    await flushPromises()
    await flushPromises()

    expect(cancelCollect).toHaveBeenCalledWith(1)
    expect(wrapper.findAll('.collection-card')).toHaveLength(1)
    wrapper.unmount()
  })

  it('取消收藏失败时保留列表并提示', async () => {
    getMyCollections.mockResolvedValue({ data: { code: 200, data: [collected()] } })
    cancelCollect.mockRejectedValue(new Error('网络异常'))

    const wrapper = mountPage()
    await flushPromises()

    await wrapper.findAll('.collection-card button')[1].trigger('click')
    await flushPromises()
    await flushPromises()

    expect(wrapper.findAll('.collection-card')).toHaveLength(1)
    expect(error).toHaveBeenCalled()
    wrapper.unmount()
  })

  it('接口失败时展示错误态而不是空列表', async () => {
    getMyCollections.mockRejectedValue(new Error('服务不可用'))

    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.find('.state-card').exists()).toBe(true)
    expect(wrapper.text()).toContain('服务不可用')
    wrapper.unmount()
  })
})
