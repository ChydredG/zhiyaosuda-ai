import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView
  },
  {
    path: '/drugs/:id',
    name: 'drug-detail',
    component: () => import('@/views/DrugDetailView.vue')
  },
  {
    path: '/cart',
    name: 'cart',
    component: () => import('@/views/CartView.vue')
  },
  {
    path: '/addresses',
    name: 'addresses',
    component: () => import('@/views/AddressView.vue')
  },
  {
    path: '/orders',
    name: 'orders',
    component: () => import('@/views/OrderListView.vue')
  },
  {
    path: '/orders/:id',
    name: 'order-detail',
    component: () => import('@/views/OrderDetailView.vue')
  },
  {
    path: '/agent',
    name: 'agent',
    redirect: { path: '/', query: { ai: 'open' } }
  }
]

export default createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes
})
