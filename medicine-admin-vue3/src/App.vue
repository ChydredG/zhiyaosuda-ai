<template>
  <router-view v-if="$route.meta.public" />
  <el-container v-else class="app-shell">
    <el-aside width="220px" class="sidebar">
      <div class="brand">智药速达管理端</div>
      <el-menu router :default-active="$route.path" class="menu">
        <el-menu-item index="/">工作台</el-menu-item>
        <el-menu-item index="/drugs">药品管理</el-menu-item>
        <el-menu-item index="/orders">订单管理</el-menu-item>
        <el-menu-item index="/inventory">库存管理</el-menu-item>
        <el-menu-item index="/riders">骑手管理</el-menu-item>
        <el-menu-item index="/reception">人工接待</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>智药速达</span>
        <el-dropdown @command="handleCommand">
          <span class="admin-account">
            {{ session.admin?.name || session.admin?.username || '管理员' }}
            <span class="account-arrow">⌄</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item disabled>{{ session.admin?.username || '已登录' }}</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main
        class="main-content"
        :class="{ 'drug-main-content': $route.path === '/drugs' }"
      >
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script src="./app/App.js"></script>

<style lang="scss" src="./app/App.scss"></style>
