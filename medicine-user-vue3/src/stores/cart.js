import { defineStore } from 'pinia'
import { cartApi } from '@/api/cart'

export const useCartStore = defineStore('cart', {
  state: () => ({
    items: [],
    itemCount: 0,
    selectedCount: 0,
    selectedAmount: 0
  }),
  getters: {
    invalidCount: state => state.items.filter(item => !item.valid).length,
    kindCount: state => state.items.length
  },
  actions: {
    apply(cart) {
      // 后端更新数量时会刷新 updateTime；按更新时间展示会导致商品跳动。
      // 前端统一按购物车条目 ID 排序，让数量、勾选等操作前后位置保持稳定。
      this.items = [...(cart?.items || [])].sort((left, right) => Number(right.id) - Number(left.id))
      this.itemCount = Number(cart?.itemCount || 0)
      this.selectedCount = Number(cart?.selectedCount || 0)
      this.selectedAmount = Number(cart?.selectedAmount || 0)
    },
    clear() {
      this.apply(null)
    },
    async load() {
      const cart = await cartApi.get()
      this.apply(cart)
      return cart
    },
    async add(skuId, quantity = 1) {
      const cart = await cartApi.add(skuId, quantity)
      this.apply(cart)
      return cart
    },
    async updateQuantity(cartId, quantity) {
      const cart = await cartApi.updateQuantity(cartId, quantity)
      this.apply(cart)
    },
    async updateSelected(cartId, selected) {
      const cart = await cartApi.updateSelected(cartId, selected)
      this.apply(cart)
    },
    async remove(cartId) {
      const cart = await cartApi.remove(cartId)
      this.apply(cart)
    },
    async clearInvalid() {
      const cart = await cartApi.clearInvalid()
      this.apply(cart)
    }
  }
})
