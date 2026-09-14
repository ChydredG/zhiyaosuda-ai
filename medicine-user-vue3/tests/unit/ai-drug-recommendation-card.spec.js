import { flushPromises, shallowMount } from '@vue/test-utils'
import { catalogApi } from '@/api/catalog'
import AiDrugRecommendationCard from '@/components/ai/AiDrugRecommendationCard.vue'

jest.mock('@/api/catalog', () => ({
  catalogApi: { drugDetail: jest.fn() }
}))

describe('AiDrugRecommendationCard', () => {
  it('loads and displays the real drug name, image and recommended SKU', async () => {
    catalogApi.drugDetail.mockResolvedValue({
      spu: { tradeName: '开瑞坦氯雷他定片', genericName: '氯雷他定片' },
      images: [{ id: 1, imageType: 'MAIN', contentUrl: '/images/loratadine.png' }],
      skus: [{ id: 19, specification: '10mg×6片', salePrice: 22.8, inStock: true }]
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
})
