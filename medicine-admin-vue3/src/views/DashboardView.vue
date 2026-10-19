<template>
  <section>
    <div class="page-title">
      <div>
        <h1>工作台</h1>
        <p>实时查看订单、销售、库存和配送运营状态。</p>
      </div>
    </div>
    <el-row v-loading="loading" :gutter="20">
      <el-col v-for="item in cards" :key="item.label" :span="6">
        <el-card shadow="hover">
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-card shadow="never" class="operations-card">
      <template #header><strong>待处理事项</strong></template>
      <div class="operations">
        <router-link to="/orders"><strong>{{ overview.pendingOrderCount || 0 }}</strong><span>待处理 / 备货订单</span></router-link>
        <router-link to="/inventory"><strong>{{ overview.lowStockSkuCount || 0 }}</strong><span>库存预警 SKU</span></router-link>
        <router-link to="/orders"><strong>{{ overview.exceptionOrderCount || 0 }}</strong><span>配送异常</span></router-link>
        <router-link to="/riders"><strong>{{ overview.availableRiderCount || 0 }}</strong><span>可用骑手</span></router-link>
      </div>
    </el-card>
  </section>
</template>

<script src="./dashboard/DashboardView.js"></script>

<style scoped lang="scss" src="./dashboard/DashboardView.scss"></style>
