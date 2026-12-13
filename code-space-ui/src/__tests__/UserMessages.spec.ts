import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import UserMessages from '@/views/user/UserMessages.vue'
import { useMessageStore } from '@/stores/messageStore'
import type { Message } from '@/api/message'

const api = vi.hoisted(() => ({
  getMyMessages: vi.fn(),
  getUnreadCount: vi.fn(),
  markMessageRead: vi.fn(),
  markAllMessagesRead: vi.fn(),
  deleteMessage: vi.fn(),
  clearMessages: vi.fn(),
}))
const ui = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn(), confirm: vi.fn(), push: vi.fn() }))

vi.mock('@/api/message', () => api)
vi.mock('vue-router', () => ({ useRouter: () => ({ push: ui.push }) }))
vi.mock('element-plus', () => ({
  ElMessage: { success: ui.success, error: ui.error },
  ElMessageBox: { confirm: ui.confirm },
}))

// 组件测试只在 api 边界打桩，Element Plus 组件用最小 stub 渲染出插槽
const passthrough = { template: '<div><slot /></div>' }
const cardStub = { template: '<div class="message-card"><slot /></div>' }
const buttonStub = { template: '<button type="button"><slot /></button>' }
const emptyStub = { template: '<div class="empty-stub"><slot /></div>' }
const stubs = {
  'el-card': cardStub,
  'el-button': buttonStub,
  'el-icon': passthrough,
  'el-skeleton': passthrough,
  'el-empty': emptyStub,
  'el-tag': passthrough,
  'el-badge': passthrough,
  'el-dropdown': { template: '<div class="dropdown"><slot /><slot name="dropdown" /></div>' },
  'el-dropdown-menu': passthrough,
  'el-dropdown-item': { template: '<button type="button"><slot /></button>' },
}

const message = (over: Partial<Message> = {}): Message => ({
  id: 1,
  receiverId: 1,
  senderId: 2,
  senderName: '前端小助手',
  type: '评论',
  title: '文章收到新评论',
  content: '「前端小助手」评论了你的文章《Vue 3 实战教程》：写得很清楚',
  articleId: 9,
  isRead: false,
  createdAt: '2026-05-22 16:30:00',
  ...over,
})

const ok = (data: unknown) => ({ data: { code: 200, msg: '成功', data } })

const mountView = async () => {
  const wrapper = mount(UserMessages, { global: { stubs } })
  await flushPromises()
  return wrapper
}

describe('UserMessages（我的消息）', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    ui.push = vi.fn()
    ui.confirm.mockResolvedValue('confirm')
    api.getMyMessages.mockResolvedValue(ok([message()]))
    api.markMessageRead.mockResolvedValue(ok(1))
    api.markAllMessagesRead.mockResolvedValue(ok(2))
    api.deleteMessage.mockResolvedValue(ok(1))
    api.clearMessages.mockResolvedValue(ok(3))
  })

  it('渲染后端返回的真实消息与未读状态', async () => {
    api.getMyMessages.mockResolvedValue(
      ok([message(), message({ id: 2, title: '文章收到点赞', type: '点赞', isRead: true, articleId: null })]),
    )
    const wrapper = await mountView()

    expect(wrapper.findAll('.message-card')).toHaveLength(2)
    expect(wrapper.text()).toContain('「前端小助手」评论了你的文章《Vue 3 实战教程》')
    expect(wrapper.text()).toContain('文章收到点赞')
    expect(wrapper.text()).toContain('共 2 条，1 条未读')
    // 未读卡片靠 .unread 高亮，已读的那条不该带上
    const cards = wrapper.findAll('.message-card')
    expect(cards[0].classes()).toContain('unread')
    expect(cards[1].classes()).not.toContain('unread')
    expect(wrapper.text()).not.toContain('功能测试')
    wrapper.unmount()
  })

  it('首次进入把未读数同步给导航红点', async () => {
    api.getMyMessages.mockResolvedValue(ok([message(), message({ id: 2 }), message({ id: 3 })]))
    const store = useMessageStore()
    await mountView()

    expect(store.unread).toBe(3)
  })

  it('查看相关文章会标记已读并跳转', async () => {
    const store = useMessageStore()
    store.set(1)
    const wrapper = await mountView()

    const link = wrapper.findAll('.tl-link').find((node) => node.text().includes('查看相关文章'))
    await link!.trigger('click')
    await flushPromises()

    expect(api.markMessageRead).toHaveBeenCalledWith(1, true)
    expect(ui.push).toHaveBeenCalledWith('/article/9')
    expect(store.unread).toBe(0)
    wrapper.unmount()
  })

  it('全部已读把列表与红点一起清零', async () => {
    api.getMyMessages.mockResolvedValue(ok([message(), message({ id: 2 })]))
    const store = useMessageStore()
    const wrapper = await mountView()
    expect(store.unread).toBe(2)

    const button = wrapper.findAll('button').find((node) => node.text().includes('全部已读'))
    await button!.trigger('click')
    await flushPromises()

    expect(api.markAllMessagesRead).toHaveBeenCalled()
    expect(store.unread).toBe(0)
    expect(wrapper.findAll('.message-card.unread')).toHaveLength(0)
    wrapper.unmount()
  })

  it('删除单条只移除这一条', async () => {
    api.getMyMessages.mockResolvedValue(ok([message(), message({ id: 2, isRead: true })]))
    const wrapper = await mountView()

    const items = wrapper.findAll('.dropdown')
    await items[0].trigger('command', { action: 'delete' })
    await flushPromises()

    expect(api.deleteMessage).toHaveBeenCalledWith(1)
    expect(wrapper.findAll('.message-card')).toHaveLength(1)
    wrapper.unmount()
  })

  it('清空所有需要二次确认并落到接口', async () => {
    const wrapper = await mountView()

    const button = wrapper.findAll('button').find((node) => node.text().includes('清空所有'))
    await button!.trigger('click')
    await flushPromises()

    expect(ui.confirm).toHaveBeenCalled()
    expect(api.clearMessages).toHaveBeenCalled()
    expect(wrapper.find('.empty-stub').exists()).toBe(true)
    wrapper.unmount()
  })

  it('加载失败时给出错误与重试入口', async () => {
    api.getMyMessages.mockResolvedValue({ data: { code: 500, msg: '服务异常', data: null } })
    const wrapper = await mountView()

    expect(wrapper.text()).toContain('消息加载失败')
    expect(wrapper.text()).toContain('服务异常')

    api.getMyMessages.mockResolvedValue(ok([message()]))
    const retry = wrapper.findAll('button').find((node) => node.text() === '重新加载')
    await retry!.trigger('click')
    await flushPromises()

    expect(wrapper.findAll('.message-card')).toHaveLength(1)
    wrapper.unmount()
  })

  it('标记已读失败时保留未读状态并提示', async () => {
    api.markMessageRead.mockRejectedValue(new Error('网络异常'))
    const store = useMessageStore()
    store.set(1)
    const wrapper = await mountView()

    const link = wrapper.findAll('.tl-link').find((node) => node.text().includes('查看相关文章'))
    await link!.trigger('click')
    await flushPromises()

    expect(ui.error).toHaveBeenCalled()
    expect(wrapper.find('.message-card.unread').exists()).toBe(true)
    expect(store.unread).toBe(1)
    wrapper.unmount()
  })
})
