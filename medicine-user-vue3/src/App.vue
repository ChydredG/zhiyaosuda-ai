<template>
  <div class="app-shell">
    <header class="site-header">
      <div class="content-width header-content">
        <router-link to="/" class="brand">智药速达</router-link>
        <nav class="nav-links">
          <router-link to="/">首页</router-link>
          <router-link to="/agent">AI 用药助手</router-link>
          <span class="placeholder-link">购物车</span>
          <span class="placeholder-link">我的订单</span>
        </nav>
        <el-button plain>登录 / 注册</el-button>
      </div>
    </header>
    <main>
      <router-view />
    </main>
  </div>
</template>
