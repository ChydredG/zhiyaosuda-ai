<template>
  <button type="button" class="ai-drug-card" :aria-label="`查看${drugName}详情`" @click="$emit('select', recommendation)">
    <div class="ai-drug-image">
      <el-image v-if="coverImage" :src="coverImage" fit="contain">
        <template #error><span>药</span></template>
      </el-image>
      <span v-else>{{ loading ? '…' : '药' }}</span>
    </div>
    <div class="ai-drug-content">
      <strong>{{ drugName }}</strong>
      <small v-if="selectedSku">
        {{ selectedSku.specification }} · ￥{{ money(selectedSku.salePrice) }}
      </small>
      <small v-else-if="failed">点击查看药品详情</small>
      <p v-if="recommendation.reason">{{ recommendation.reason }}</p>
    </div>
    <span class="ai-drug-arrow" aria-hidden="true">›</span>
  </button>
</template>

<script src="./AiDrugRecommendationCard.js"></script>

<style scoped lang="scss" src="./AiDrugRecommendationCard.scss"></style>
