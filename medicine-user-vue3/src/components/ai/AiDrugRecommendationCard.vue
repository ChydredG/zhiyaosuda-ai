<template>
  <button type="button" class="ai-drug-card" :aria-label="`查看${drugName}详情`" :disabled="!selectedSku" @click="selectedSku && $emit('select', recommendation)">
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
      <small v-else-if="failed">暂时无法核对商品，请稍后重新查询</small>
      <small v-else-if="!loading">原规格已失效或不可售，请重新查询</small>
      <p v-if="selectedSku && recommendation.reason">{{ recommendation.reason }}</p>
    </div>
    <span class="ai-drug-arrow" aria-hidden="true">›</span>
  </button>
</template>

<script src="./AiDrugRecommendationCard.js"></script>

<style scoped lang="scss" src="./AiDrugRecommendationCard.scss"></style>
