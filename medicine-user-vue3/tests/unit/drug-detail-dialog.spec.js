import { flushPromises, shallowMount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { catalogApi } from '@/api/catalog'
import DrugDetailDialog from '@/components/drug/DrugDetailDialog.vue'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'

jest.mock('@/api/catalog', () => ({
  catalogApi: {
    drugDetail: jest.fn()
  }
}))

jest.mock('element-plus', () => ({
  ElMessage: {
    error: jest.fn(),
    success: jest.fn(),
    warning: jest.fn()
  }
}))

describe('DrugDetailDialog', () => {
  beforeEach(() => {
    localStorage.clear()
    const pinia = createPinia()
    setActivePinia(pinia)
    catalogApi.drugDetail.mockReset().mockResolvedValue({
      spu: {
        id: 10,
        tradeName: '测试药品',
        genericName: '测试通用名',
        dosageForm: '片剂',
        otcType: 'OTC_A'
      },
      categories: [],
      images: [],
      skus: [
        { id: 101, specification: '10片', salePrice: 10, availableStock: 128, minPurchaseQuantity: 1, maxPurchaseQuantity: 3, inStock: true },
        { id: 102, specification: '20片', salePrice: 18, availableStock: 2, minPurchaseQuantity: 1, maxPurchaseQuantity: 5, inStock: true }
      ]
    })
  })

  it('loads the selected drug and preselects the recommended SKU', async () => {
    const wrapper = shallowMount(DrugDetailDialog, {
      props: {
        modelValue: true,
        spuId: 10,
        initialSkuId: 102
      },
      global: {
        stubs: {
          ElButton: true,
          ElCollapse: true,
          ElCollapseItem: true,
          ElDialog: true,
          ElEmpty: true,
          ElImage: true,
          ElInputNumber: true
        },
        directives: {
          loading: () => {}
        }
      }
    })

    await flushPromises()

    expect(catalogApi.drugDetail).toHaveBeenCalledWith(10)
    expect(wrapper.vm.selectedSku.id).toBe(102)
    expect(wrapper.vm.purchaseLimit).toBe(2)
    await wrapper.setProps({ initialSkuId: 999 })
    await flushPromises()
    expect(wrapper.vm.invalidRecommendation).toBe(true)
    expect(wrapper.vm.selectedSku).toBeNull()
    expect(wrapper.vm.canPurchase).toBe(false)
    const cart = useCartStore()
    cart.add = jest.fn()
    useSessionStore().setSession({ token: 'test-token', user: { id: 7 } })
    await wrapper.vm.addToCart()
    expect(cart.add).not.toHaveBeenCalled()
  })

  it('adds the selected quantity to the cart', async () => {
    const wrapper = shallowMount(DrugDetailDialog, {
      props: { modelValue: true, spuId: 10 },
      global: {
        stubs: {
          ElButton: true,
          ElCollapse: true,
          ElCollapseItem: true,
          ElDialog: true,
          ElEmpty: true,
          ElImage: true,
          ElInputNumber: true
        },
        directives: { loading: () => {} }
      }
    })
    await flushPromises()
    const session = useSessionStore()
    const cart = useCartStore()
    session.setSession({ token: 'test-token', user: { id: 7 } })
    cart.add = jest.fn().mockResolvedValue({ items: [] })
    wrapper.vm.quantity = 3

    expect(wrapper.vm.purchaseLimit).toBe(3)

    await wrapper.vm.addToCart()

    expect(cart.add).toHaveBeenCalledWith(101, 3)
  })
})
