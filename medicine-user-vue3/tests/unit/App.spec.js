import { shallowMount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '../../src/App.vue'

describe('user App', () => {
  it('renders the site title', () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/', name: 'home', component: { template: '<div />' } }]
    })
    const wrapper = shallowMount(App, {
      global: {
        plugins: [createPinia(), router],
        stubs: {
          'router-link': { template: '<a><slot /></a>' },
          'router-view': true,
          'el-button': { template: '<button><slot /></button>' },
          'el-dialog': true,
          'el-dropdown': true,
          'el-dropdown-menu': true,
          'el-dropdown-item': true,
          'el-form': true,
          'el-form-item': true,
          'el-input': true
        }
      }
    })

    expect(wrapper.text()).toContain('智药速达')
    expect(wrapper.find('.mobile-tabbar').text()).not.toContain('问药')
    expect(wrapper.findAll('.mobile-tabbar > *')).toHaveLength(3)
  })
})
