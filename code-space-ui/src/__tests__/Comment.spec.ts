import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { reactive } from 'vue'
import Comment from '@/components/comment/Comment.vue'

const { getComments, error, routeParams } = vi.hoisted(() => ({
  getComments: vi.fn(),
  error: vi.fn(),
  routeParams: { value: {} as Record<string, string> },
}))

vi.mock('@/api/comment', () => ({ getComments }))
vi.mock('element-plus', () => ({ ElMessage: { error } }))
vi.mock('vue-router', () => ({ useRoute: () => ({ params: routeParams.value }) }))
// 子组件只关心渲染条数，这里用极简 stub
vi.mock('@/components/comment/CommentItem.vue', () => ({
  default: { props: ['comment'], template: '<div class="comment-item-stub">{{ comment.content }}</div>' },
}))
vi.mock('@/components/comment/CommentForm.vue', () => ({ default: { template: '<div class="comment-form-stub" />' } }))

const passthrough = { template: '<div><slot /></div>' }
const stubs = { 'el-icon': passthrough, 'el-button': passthrough, 'el-skeleton': passthrough }

const list = (...contents: string[]) => ({
  data: { code: 200, data: contents.map((content, i) => ({ id: i + 1, content, children: [] })) },
})

describe('Comment（评论列表）', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    routeParams.value = {}
  })

  it('按当前文章 id 拉取评论', async () => {
    routeParams.value = reactive({ articleId: '7' })
    getComments.mockResolvedValue(list('第一条'))

    const wrapper = mount(Comment, { global: { stubs } })
    await flushPromises()

    expect(getComments).toHaveBeenCalledWith('7')
    expect(wrapper.text()).toContain('第一条')
    wrapper.unmount()
  })

  it('渲染后重新拉取不会重复叠加评论', async () => {
    routeParams.value = reactive({ articleId: '7' })
    getComments.mockResolvedValue(list('第一条', '第二条'))

    const wrapper = mount(Comment, { global: { stubs } })
    await flushPromises()
    expect(wrapper.findAll('.comment-item-stub')).toHaveLength(2)

    // 模拟提交评论后触发的刷新（走 provide 出去的同一个方法）
    await (wrapper.vm as unknown as { getCommentData: () => Promise<void> }).getCommentData()
    await flushPromises()

    expect(wrapper.findAll('.comment-item-stub')).toHaveLength(2)
    wrapper.unmount()
  })

  it('切换文章 id 时重新拉取该文章的评论', async () => {
    routeParams.value = reactive({ articleId: '7' })
    getComments.mockResolvedValue(list('文章7的评论'))

    const wrapper = mount(Comment, { global: { stubs } })
    await flushPromises()
    expect(wrapper.text()).toContain('文章7的评论')

    getComments.mockResolvedValue(list('文章8的评论'))
    routeParams.value.articleId = '8'
    await flushPromises()

    expect(getComments).toHaveBeenCalledWith('8')
    expect(wrapper.text()).toContain('文章8的评论')
    expect(wrapper.text()).not.toContain('文章7的评论')
    wrapper.unmount()
  })

  it('接口失败时展示错误提示', async () => {
    routeParams.value = reactive({ articleId: '7' })
    getComments.mockRejectedValue(new Error('boom'))

    const wrapper = mount(Comment, { global: { stubs } })
    await flushPromises()

    expect(error).toHaveBeenCalled()
    wrapper.unmount()
  })
})
