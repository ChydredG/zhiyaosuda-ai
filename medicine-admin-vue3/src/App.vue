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
        <span>AI 药品外卖项目</span>
        <el-tag type="success">骨架阶段</el-tag>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>
