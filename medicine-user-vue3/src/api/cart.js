import http from './http'

async function request(config) {
  const response = await http(config)
  return response.data
}

export const cartApi = {
  get() {
    return request({ method: 'get', url: '/user/cart' })
  },
  add(skuId, quantity = 1) {
    return request({ method: 'post', url: '/user/cart/items', data: { skuId, quantity } })
  },
  updateQuantity(cartId, quantity) {
    return request({ method: 'put', url: `/user/cart/items/${cartId}/quantity`, data: { quantity } })
  },
  updateSelected(cartId, selected) {
    return request({ method: 'put', url: `/user/cart/items/${cartId}/selected`, data: { selected } })
  },
  remove(cartId) {
    return request({ method: 'delete', url: `/user/cart/items/${cartId}` })
  },
  clearInvalid() {
    return request({ method: 'delete', url: '/user/cart/invalid-items' })
  }
}
