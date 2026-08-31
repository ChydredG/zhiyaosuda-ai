<template>
  <section>
    <div class="page-title">
      <div>
        <h1>工作台</h1>
        <p>后续在这里展示订单、库存、临期批次和 AI 质检统计。</p>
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

<script setup>
const cards = [
  { label: '今日订单', value: '--' },
  { label: '在售药品', value: '--' },
  { label: '临期批次', value: '--' },
  { label: 'AI 会话', value: '--' }
]
</script>
