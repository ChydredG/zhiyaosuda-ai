<template>
  <el-dialog
    :model-value="modelValue"
    :title="drug?.spu?.tradeName || drug?.spu?.genericName || '药品详情'"
    width="min(920px, calc(100vw - 32px))"
    top="4vh"
    append-to-body
    destroy-on-close
    class="drug-detail-dialog"
    @update:model-value="value => $emit('update:modelValue', value)"
    @closed="resetDialog"
  >
    <div v-loading="loading" class="dialog-detail-body">
      <el-empty v-if="!loading && !drug" description="药品不存在或已下架" />

      <template v-if="drug">
        <section class="dialog-detail-hero">
          <div class="dialog-gallery">
            <div class="dialog-main-image">
              <el-image
                v-if="currentImage"
                :src="currentImage"
                :preview-src-list="visibleImageUrls"
                preview-teleported
                fit="contain"
              />
              <span v-else>暂无药品图片</span>
            </div>
            <div v-if="visibleImages.length > 1" class="dialog-thumbnails">
              <button
                v-for="image in visibleImages"
                :key="image.id"
                type="button"
                :class="{ active: currentImage === image.contentUrl }"
                @click="currentImage = image.contentUrl"
              >
                <el-image :src="image.contentUrl" fit="contain" />
              </button>
            </div>
            <div class="dialog-quantity">
              <div>
                <strong>购买数量</strong>
                <small v-if="selectedSku?.inStock">最多可选 {{ purchaseLimit }} 件</small>
                <small v-else>请先选择有库存的规格</small>
              </div>
              <el-input-number
                v-model="quantity"
                :min="purchaseMinimum"
                :max="purchaseLimit"
                :disabled="!canPurchase"
                controls-position="right"
                aria-label="购买数量"
              />
            </div>
          </div>

          <div class="dialog-purchase">
            <div class="dialog-tags">
              <span>{{ drug.spu.otcType === 'OTC_A' ? 'OTC 甲类' : 'OTC 乙类' }}</span>
              <span v-for="category in drug.categories" :key="category.id">{{ category.name }}</span>
            </div>
            <h2>{{ drug.spu.tradeName || drug.spu.genericName }}</h2>
            <p class="dialog-generic">{{ drug.spu.genericName }} · {{ drug.spu.dosageForm }}</p>
            <p class="dialog-indications">{{ drug.spu.indications || '请仔细阅读说明书并按说明使用' }}</p>

            <div class="dialog-price">
              <small>销售价</small>
              <strong>￥{{ selectedSku ? money(selectedSku.salePrice) : '--' }}</strong>
              <del v-if="selectedSku?.marketPrice">￥{{ money(selectedSku.marketPrice) }}</del>
            </div>

            <div class="dialog-sku-section">
              <label>选择规格</label>
              <div class="dialog-sku-options">
                <button
                  v-for="sku in drug.skus"
                  :key="sku.id"
                  type="button"
                  :class="{ active: selectedSkuId === sku.id, disabled: !sku.inStock }"
                  @click="selectSku(sku)"
                >
                  <strong>{{ sku.specification }}</strong>
                  <small>{{ sku.inStock ? `库存 ${sku.availableStock}` : '暂时缺货' }}</small>
                </button>
              </div>
            </div>

            <dl class="dialog-basic-info">
              <div><dt>生产企业</dt><dd>{{ drug.spu.manufacturer }}</dd></div>
              <div><dt>批准文号</dt><dd>{{ drug.spu.approvalNumber || '请查看包装说明' }}</dd></div>
              <div><dt>主要成分</dt><dd>{{ ingredientText }}</dd></div>
              <div><dt>储存条件</dt><dd>{{ drug.spu.storageCondition || '请按药品说明书储存' }}</dd></div>
            </dl>

            <el-button type="primary" size="large" :disabled="!canPurchase" @click="addToCart">
              {{ canPurchase ? '加入购物车' : '当前规格不可购买' }}
            </el-button>
          </div>
        </section>

        <section class="dialog-instructions">
          <div class="dialog-instruction-heading">
            <strong>药品说明</strong>
            <small>使用前仍应核对实物说明书</small>
          </div>
          <el-collapse>
            <el-collapse-item v-for="section in instructionSections" :key="section.title" :title="section.title" :name="section.title">
              <p>{{ section.content || '暂无资料，请查看药品包装内说明书。' }}</p>
            </el-collapse-item>
          </el-collapse>
        </section>
      </template>
    </div>
  </el-dialog>
</template>

<script src="./DrugDetailDialog.js"></script>

<style scoped lang="scss" src="./DrugDetailDialog.scss"></style>
