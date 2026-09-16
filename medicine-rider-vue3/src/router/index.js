import { createRouter, createWebHistory } from 'vue-router'
import { useRiderSessionStore } from '@/stores/session'

const router = createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
    { path: '/', name: 'tasks', component: () => import('@/views/TaskListView.vue') },
    { path: '/orders/:id', name: 'order-detail', component: () => import('@/views/OrderDetailView.vue') },
    { path: '/profile', name: 'profile', component: () => import('@/views/ProfileView.vue') }
  ]
})

router.beforeEach(to => {
  const session = useRiderSessionStore()
  if (!to.meta.public && !session.isLoggedIn) return { name: 'login', query: { redirect: to.fullPath } }
  if (to.name === 'login' && session.isLoggedIn) return { name: 'tasks' }
  return true
})

export default router
