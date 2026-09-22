import { shallowMount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import App from '../../src/App.vue'

jest.mock('element-plus', () => ({
  ElMessage: { info: jest.fn(), success: jest.fn(), error: jest.fn() }
}))

jest.mock('vue-router', () => ({
  useRouter: () => ({
    currentRoute: { value: { name: 'home', path: '/' } },
    push: jest.fn(),
    replace: jest.fn()
  })
}))

describe('user App', () => {
  it('renders the site title', () => {
    const wrapper = shallowMount(App, {
      global: {
        plugins: [createPinia()],
        stubs: {
          'router-link': { template: '<a><slot /></a>' },
          'router-view': true,
          'el-button': { template: '<button><slot /></button>' }
        }
      }
    })

    expect(wrapper.text()).toContain('智药速达')
  })
})
