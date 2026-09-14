import { createPinia, setActivePinia } from 'pinia'
import { cartApi } from '@/api/cart'
import { useCartStore } from '@/stores/cart'

jest.mock('@/api/cart', () => ({
  cartApi: {
    get: jest.fn(),
    add: jest.fn(),
    updateQuantity: jest.fn(),
    updateSelected: jest.fn(),
    remove: jest.fn(),
    clearInvalid: jest.fn()
  }
}))

describe('cart store ordering', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    Object.values(cartApi).forEach(mock => mock.mockReset())
  })

  it('keeps a stable item order when quantity response order changes', async () => {
    const store = useCartStore()
    store.apply({
      items: [
        { id: 20, drugName: '感冒灵', quantity: 1 },
        { id: 10, drugName: '布洛芬', quantity: 1 }
      ]
    })
    cartApi.updateQuantity.mockResolvedValue({
      items: [
        { id: 10, drugName: '布洛芬', quantity: 2 },
        { id: 20, drugName: '感冒灵', quantity: 1 }
      ]
    })

    await store.updateQuantity(10, 2)

    expect(store.items.map(item => item.drugName)).toEqual(['感冒灵', '布洛芬'])
    expect(store.items[1].quantity).toBe(2)
  })

  it('counts cart kinds independently from the total quantity', () => {
    const store = useCartStore()
    store.apply({
      itemCount: 8,
      items: [
        { id: 20, drugName: '感冒灵', quantity: 5 },
        { id: 10, drugName: '布洛芬', quantity: 3 }
      ]
    })

    expect(store.itemCount).toBe(8)
    expect(store.kindCount).toBe(2)
  })
})
