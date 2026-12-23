import { flushPromises, shallowMount } from '@vue/test-utils'
import { catalogApi } from '@/api/catalog'
import AiDrugRecommendationCard from '@/components/ai/AiDrugRecommendationCard.vue'

jest.mock('@/api/catalog', () => ({
  catalogApi: { drugDetail: jest.fn() }
}))

describe('AiDrugRecommendationCard', () => {
  it('loads and displays the real drug name, image and recommended SKU', async () => {
    catalogApi.drugDetail.mockResolvedValue({
      spu: { id: 11, otcType: 'OTC_A', tradeName: '开瑞坦氯雷他定片', genericName: '氯雷他定片' },
      images: [{ id: 1, imageType: 'MAIN', contentUrl: '/images/loratadine.png' }],
      skus: [{ id: 19, availableStock: 5, specification: '10mg×6片', salePrice: 22.8, inStock: true }]
    })
    const recommendation = { spuId: 11, skuId: 19, reason: '适用于过敏症状' }
    const wrapper = shallowMount(AiDrugRecommendationCard, {
      props: { recommendation },
      global: { stubs: { ElImage: true } }
    })

    await flushPromises()

    expect(catalogApi.drugDetail).toHaveBeenCalledWith(11)
    expect(wrapper.text()).toContain('开瑞坦氯雷他定片')
    expect(wrapper.text()).toContain('10mg×6片 · ￥22.80')
    expect(wrapper.findComponent({ name: 'ElImage' }).attributes('src')).toBe('/images/loratadine.png')
    await wrapper.get('button').trigger('click')
    expect(wrapper.emitted('select')[0][0]).toEqual(recommendation)
  })
  it.each([
    { id: 102, inStock: true, availableStock: 3 },
    { id: 101, inStock: true, availableStock: 1, minPurchaseQuantity: 2 },
    { id: 101, inStock: true, availableStock: 2, inventoryUnavailable: true }
  ])('does not substitute or emit an invalid SKU', async sku => {
    catalogApi.drugDetail.mockResolvedValue({ spu: { id: 11, otcType: 'OTC_A' }, skus: [sku] })
    const wrapper = shallowMount(AiDrugRecommendationCard, {
      props: { recommendation: { spuId: 11, skuId: 101 } },
      global: { stubs: { ElImage: true } }
    })
    await flushPromises()
    expect(wrapper.vm.selectedSku).toBeNull()
    expect(wrapper.text()).toContain('原规格已失效')
    await wrapper.get('button').trigger('click')
    expect(wrapper.emitted('select')).toBeUndefined()
  })
})
