<template>
  <section v-loading="loading" class="content-width detail-page">
    <div class="detail-breadcrumb">
      <router-link to="/">首页</router-link><span>›</span><span>{{ drug?.spu?.tradeName || drug?.spu?.genericName || '药品详情' }}</span>
    </div>

    <el-empty v-if="!loading && !drug" description="药品不存在或已下架">
      <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
    </el-empty>

    <template v-if="drug">
      <section class="detail-hero">
        <div class="gallery-panel">
          <div class="main-image-wrap">
            <el-image v-if="currentImage" :src="currentImage" :preview-src-list="visibleImageUrls" preview-teleported fit="contain" class="main-image" />
            <div v-else class="image-empty">暂无药品图片</div>
          </div>
          <div v-if="visibleImages.length > 1" class="thumbnail-list">
            <button v-for="image in visibleImages" :key="image.id" type="button" :class="{ active: currentImage === image.contentUrl }" @click="currentImage = image.contentUrl">
              <el-image :src="image.contentUrl" fit="contain" />
            </button>
          </div>
        </div>

        <div class="purchase-panel">
          <div class="detail-tags">
            <span>{{ drug.spu.otcType === 'OTC_A' ? 'OTC 甲类' : 'OTC 乙类' }}</span>
            <span v-for="category in drug.categories" :key="category.id">{{ category.name }}</span>
          </div>
          <h1>{{ drug.spu.tradeName || drug.spu.genericName }}</h1>
          <p class="detail-generic">{{ drug.spu.genericName }} · {{ drug.spu.dosageForm }}</p>
          <p class="detail-indications">{{ drug.spu.indications || '请仔细阅读说明书并按说明使用' }}</p>

          <div class="price-panel">
            <span>销售价</span>
            <div><small>¥</small><strong>{{ selectedSku ? money(selectedSku.salePrice) : '--' }}</strong></div>
            <del v-if="selectedSku?.marketPrice">¥{{ money(selectedSku.marketPrice) }}</del>
          </div>

          <div class="sku-section">
            <label>选择规格</label>
            <div class="sku-options">
              <button v-for="sku in drug.skus" :key="sku.id" type="button" :class="{ active: selectedSkuId === sku.id, disabled: !sku.inStock }" @click="selectSku(sku)">
                <strong>{{ sku.specification }}</strong>
                <small>{{ sku.inStock ? `库存 ${sku.availableStock}` : '暂时缺货' }}</small>
              </button>
            </div>
          </div>

          <dl class="basic-info">
            <div><dt>生产企业</dt><dd>{{ drug.spu.manufacturer }}</dd></div>
            <div><dt>批准文号</dt><dd>{{ drug.spu.approvalNumber || '请查看包装说明' }}</dd></div>
            <div><dt>主要成分</dt><dd>{{ ingredientText }}</dd></div>
            <div><dt>储存条件</dt><dd>{{ drug.spu.storageCondition || '请按药品说明书储存' }}</dd></div>
          </dl>

          <el-button type="primary" size="large" class="add-cart-button" :disabled="!selectedSku?.inStock" @click="addToCart">
            {{ selectedSku?.inStock ? '加入购物车' : '当前规格缺货' }}
          </el-button>
          <p class="medicine-notice">非处方药也需合理使用。若症状严重、持续或属于特殊人群，请咨询医生或药师。</p>
        </div>
      </section>

      <section class="instruction-card">
        <header><span>药品说明</span><small>以下信息来自当前药品资料，使用前仍应核对实物说明书</small></header>
        <div class="instruction-grid">
          <article v-for="section in instructionSections" :key="section.title">
            <h2>{{ section.title }}</h2>
            <p>{{ section.content || '暂无资料，请查看药品包装内说明书。' }}</p>
          </article>
        </div>
      </section>
    </template>
  </section>
</template>

<script src="./drug-detail/DrugDetailView.js"></script>

<style scoped lang="scss" src="./drug-detail/DrugDetailView.scss"></style>
