<template>
  <section>
    <div class="page-title">
      <div>
        <h1>工作台</h1>
        <p>后续在这里展示订单、SKU 库存预警和 AI 会话统计。</p>
      </div>
    </div>
    <el-row :gutter="20">
      <el-col v-for="item in cards" :key="item.label" :span="6">
        <el-card shadow="hover">
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
        </el-card>
      </el-col>
    </el-row>
  </section>
</template>

<script src="./dashboard/DashboardView.js"></script>

<style scoped lang="scss" src="./dashboard/DashboardView.scss"></style>
