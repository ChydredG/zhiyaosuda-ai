import http from './http'

const resourcePaths = {
  categories: 'drug-categories',
  spus: 'drug-spus',
  skus: 'drug-skus',
  relations: 'drug-category-relations',
  images: 'drug-images'
}

async function listAll(resource) {
  const response = await http.get(`/admin/${resourcePaths[resource]}/page`, {
    params: { current: 1, size: 100 }
  })
  return response.data?.records || []
}

export const catalogApi = { listAll }
