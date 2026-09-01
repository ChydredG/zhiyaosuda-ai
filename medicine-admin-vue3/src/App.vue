<template>
  <el-container class="app-shell">
    <el-aside width="220px" class="sidebar">
      <div class="brand">智药速达管理端</div>
      <el-menu router :default-active="$route.path" class="menu">
        <el-menu-item index="/">工作台</el-menu-item>
        <el-menu-item index="/drugs">药品管理</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>智药速达</span>
        <el-tag type="success">前后端联调中</el-tag>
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
