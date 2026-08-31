import { shallowMount } from '@vue/test-utils'
import App from '../../src/App.vue'

describe('user App', () => {
  it('renders the site title', () => {
    const wrapper = shallowMount(App, {
      global: {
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
