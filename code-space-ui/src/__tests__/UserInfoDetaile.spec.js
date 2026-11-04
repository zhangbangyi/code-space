import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import Profile from '@/views/user/Profile.vue'

const { getProfile, updateProfile, clearProfile, success, error, confirm, back } = vi.hoisted(() => ({
  getProfile: vi.fn(),
  updateProfile: vi.fn(),
  clearProfile: vi.fn(),
  success: vi.fn(),
  error: vi.fn(),
  confirm: vi.fn(),
  back: vi.fn(),
}))

// 组件只依赖 api 层，测试也只在 api 边界打桩
vi.mock('@/api/user', () => ({ getProfile, updateProfile, clearProfile }))
vi.mock('@/api/upload', () => ({ uploadImage: vi.fn() }))
vi.mock('vue-router', () => ({ useRouter: () => ({ back }) }))
vi.mock('element-plus', () => ({
  ElMessage: { success, error },
  ElMessageBox: { confirm },
}))

const passthrough = { template: '<div><slot /></div>' }
const stubs = Object.fromEntries(
  [
    'el-avatar',
    'el-button',
    'el-date-picker',
    'el-form',
    'el-form-item',
    'el-icon',
    'el-input',
    'el-option',
    'el-select',
    'el-skeleton',
    'el-tag',
    'el-upload',
  ].map((name) => [name, passthrough]),
)

describe('Profile', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    getProfile.mockResolvedValue({ data: { code: 200, data: { userId: 1, username: 'user-1', authorName: 'Alice' } } })
    updateProfile.mockResolvedValue({
      data: { code: 200, data: { userId: 1, username: 'user-1', authorName: 'Updated' } },
    })
    clearProfile.mockResolvedValue({ data: { code: 200 } })
    confirm.mockResolvedValue(true)
  })

  it('loads the current profile through the api layer', async () => {
    const wrapper = mount(Profile, { global: { stubs } })
    await flushPromises()

    expect(getProfile).toHaveBeenCalledExactlyOnceWith()
    expect(wrapper.text()).toContain('Alice')
    wrapper.unmount()
  })

  it('saves only editable fields and supports clearing the profile', async () => {
    const wrapper = mount(Profile, { global: { stubs } })
    await flushPromises()
    wrapper.vm.formRef = { validate: vi.fn().mockResolvedValue(true) }
    wrapper.vm.form.email = 'alice@example.com'
    await wrapper.vm.save()

    expect(updateProfile).toHaveBeenCalledWith(
      expect.objectContaining({
        authorName: 'Alice',
        email: 'alice@example.com',
      }),
    )
    expect(updateProfile.mock.calls[0][0]).not.toHaveProperty('userId')

    await wrapper.vm.clearProfile()
    expect(clearProfile).toHaveBeenCalledExactlyOnceWith()
    wrapper.unmount()
  })
})
