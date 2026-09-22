<template>
  <div class="rider-app">
    <header v-if="session.isLoggedIn" class="app-header">
      <div class="app-width header-inner">
        <router-link to="/" class="brand"><span>骑</span><strong>智药配送</strong></router-link>
        <div class="rider-summary">
          <span class="online-dot"></span>
          <span>{{ session.rider?.name || '骑手' }} · 在线</span>
        </div>
      </div>
    </header>

    <main><router-view /></main>

    <nav v-if="session.isLoggedIn" class="bottom-tabs" aria-label="骑手端主导航">
      <router-link to="/"><span aria-hidden="true">▤</span><small>配送任务</small></router-link>
      <router-link to="/profile"><span aria-hidden="true">○</span><small>我的</small></router-link>
    </nav>
  </div>
</template>

<script setup>
import { useRiderSessionStore } from '@/stores/session'

const session = useRiderSessionStore()
</script>
