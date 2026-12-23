import { createRouter, createWebHistory } from 'vue-router'
import DashboardView from '@/views/DashboardView.vue'

const TOKEN_KEY = 'medicine_admin_token'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    name: 'dashboard',
    component: DashboardView
  },
  {
    path: '/drugs',
    name: 'drugs',
    component: () => import('@/views/DrugListView.vue')
  },
  { path: '/orders', name: 'orders', component: () => import('@/views/OrderManageView.vue') },
  { path: '/reception', name: 'reception', component: () => import('@/views/ReceptionView.vue') },
  { path: '/inventory', name: 'inventory', component: () => import('@/views/InventoryView.vue') },
  { path: '/riders', name: 'riders', component: () => import('@/views/RiderManageView.vue') }
]

const router = createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes
})

router.beforeEach(to => {
  const hasToken = Boolean(localStorage.getItem(TOKEN_KEY))
  if (!to.meta.public && !hasToken) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && hasToken) {
    return { name: 'dashboard' }
  }
  return true
})

export default router
