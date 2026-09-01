import http from './http'

const resourcePaths = {
  categories: 'drug-categories',
  spus: 'drug-spus',
  skus: 'drug-skus',
  relations: 'drug-category-relations',
  images: 'drug-images'
}

async function listAll(resource) {
  const path = resourcePaths[resource]
  const first = await http.get(`/admin/${path}/page`, {
    params: { current: 1, size: 100 }
  })
  const page = first.data
  if (!page || page.pages <= 1) {
    return page?.records || []
  }

  const remaining = await Promise.all(
    Array.from({ length: page.pages - 1 }, (_, index) =>
      http.get(`/admin/${path}/page`, {
        params: { current: index + 2, size: 100 }
      })
    )
  )
  return [page.records, ...remaining.map(result => result.data.records)].flat()
}

function create(resource, payload) {
  return http.post(`/admin/${resourcePaths[resource]}`, payload)
}

function update(resource, id, payload) {
  return http.put(`/admin/${resourcePaths[resource]}/${id}`, payload)
}

function remove(resource, id) {
  return http.delete(`/admin/${resourcePaths[resource]}/${id}`)
}

function uploadImage(file, metadata) {
  const formData = new FormData()
  formData.append('file', file)
  Object.entries(metadata).forEach(([key, value]) => {
    if (value !== null && typeof value !== 'undefined') {
      formData.append(key, String(value))
    }
  })
  return http.post('/admin/drug-images/upload', formData)
}

function replaceImage(id, file) {
  const formData = new FormData()
  formData.append('file', file)
  return http.put(`/admin/drug-images/${id}/content`, formData)
}

async function listSpusByCategory(categoryId) {
  const result = await http.get(`/admin/drug-spus/by-category/${categoryId}`)
  return result.data || []
}

export const drugApi = {
  listAll,
  create,
  update,
  remove,
  uploadImage,
  replaceImage,
  listSpusByCategory
}
