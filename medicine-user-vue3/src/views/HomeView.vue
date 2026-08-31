<template>
  <section class="content-width page-section">
    <div class="hero">
      <div>
        <el-tag type="success">PC 网页版</el-tag>
        <h1>买药更清楚，选择更安心</h1>
        <p>浏览非处方药、查看说明书，也可以让 AI 助手帮你整理症状和筛选候选药品。</p>
        <div class="hero-actions">
          <el-button type="primary" size="large" disabled>浏览药品</el-button>
          <el-button size="large" @click="$router.push('/agent')">咨询 AI 助手</el-button>
        </div>
      </div>
      <div class="hero-card">
        <strong>项目骨架已创建</strong>
        <span>下一阶段接入分类、商品、库存和订单接口。</span>
      </div>
    </div>

    <h2>常用场景</h2>
    <el-row :gutter="20">
      <el-col v-for="scene in scenes" :key="scene" :span="6">
        <el-card shadow="hover" class="scene-card">{{ scene }}</el-card>
      </el-col>
    </el-row>
  </section>
</template>

<script setup>
const scenes = ['感冒发热', '咳嗽咽痛', '肠胃不适', '止痛退热']
</script>
