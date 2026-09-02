import http from './http'

async function categories() {
  const response = await http.get('/user/catalog/categories')
  return response.data || []
}

async function pageDrugs(params) {
  const response = await http.get('/user/drugs', { params })
  return response.data
}

async function drugDetail(spuId) {
  const response = await http.get(`/user/drugs/${spuId}`)
  return response.data
}

export const catalogApi = { categories, pageDrugs, drugDetail }
