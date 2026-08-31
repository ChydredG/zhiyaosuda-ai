import { shallowMount } from '@vue/test-utils'
import App from '../../src/App.vue'

describe('admin App', () => {
  it('renders the admin title', () => {
    const wrapper = shallowMount(App, {
      global: {
        mocks: {
          $route: { path: '/' }
        },
        stubs: {
          'el-container': { template: '<div><slot /></div>' },
          'el-aside': { template: '<aside><slot /></aside>' },
          'el-menu': { template: '<nav><slot /></nav>' },
          'el-menu-item': { template: '<span><slot /></span>' },
          'el-header': { template: '<header><slot /></header>' },
          'el-tag': { template: '<span><slot /></span>' },
          'el-main': { template: '<main><slot /></main>' },
          'router-view': true
        }
      }
    })

    expect(wrapper.text()).toContain('智药速达管理端')
  })
})
