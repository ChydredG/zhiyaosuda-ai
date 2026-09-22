import { shallowMount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '../../src/App.vue'

describe('admin App', () => {
  it('renders the admin title', () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/', name: 'dashboard', component: { template: '<div />' } }]
    })
    const wrapper = shallowMount(App, {
      global: {
        plugins: [createPinia(), router],
        stubs: {
          'el-container': { template: '<div><slot /></div>' },
          'el-aside': { template: '<aside><slot /></aside>' },
          'el-menu': { template: '<nav><slot /></nav>' },
          'el-menu-item': { template: '<span><slot /></span>' },
          'el-header': { template: '<header><slot /></header>' },
          'el-tag': { template: '<span><slot /></span>' },
          'el-main': { template: '<main><slot /></main>' },
          'el-dropdown': true,
          'el-dropdown-menu': true,
          'el-dropdown-item': true,
          'router-view': true
        }
      }
    })

    expect(wrapper.text()).toContain('智药速达管理端')
  })
})
