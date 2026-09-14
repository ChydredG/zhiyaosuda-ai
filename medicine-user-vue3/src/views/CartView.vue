<template>
  <section v-loading="loading" class="content-width cart-page">
    <header class="page-heading">
      <div><span>我的购物车</span><h1>确认药品与规格</h1><p>价格和库存会在提交订单时再次校验。</p></div>
      <el-button v-if="cart.invalidCount" type="danger" plain :loading="clearing" @click="clearInvalid">清除失效商品（{{ cart.invalidCount }}）</el-button>
    </header>

    <el-empty v-if="!loading && !cart.items.length" description="购物车还是空的">
      <el-button type="primary" @click="$router.push('/')">去选购药品</el-button>
    </el-empty>

    <div v-else class="cart-layout">
      <main class="cart-list">
        <article v-for="item in cart.items" :key="item.id" class="cart-item" :class="{ invalid: !item.valid }">
          <el-checkbox :model-value="item.selected" :disabled="!item.valid || busyId === item.id" @change="selected => updateSelected(item, selected)" />
          <button type="button" class="cart-image" @click="openDrug(item)">
            <el-image v-if="item.coverImageUrl" :src="item.coverImageUrl" fit="contain"><template #error><span>暂无图片</span></template></el-image>
            <span v-else>暂无图片</span>
          </button>
          <div class="cart-copy">
            <h2>{{ item.drugName }}</h2>
            <p>{{ item.genericName || '该商品资料已失效' }}</p>
            <span>{{ item.specification }}<template v-if="item.packageUnit"> / {{ item.packageUnit }}</template></span>
            <el-tag v-if="!item.valid" type="danger" size="small">{{ item.invalidReason }}</el-tag>
            <small v-else>可售库存 {{ item.availableStock }} 件</small>
          </div>
          <div class="cart-purchase-controls">
            <div class="cart-price">
              <small>单价</small>
              <strong>￥{{ money(item.salePrice) }}</strong>
            </div>
            <div class="cart-quantity">
              <small>数量</small>
              <el-input-number
                :model-value="item.quantity"
                :min="item.minPurchaseQuantity"
                :max="Math.max(item.minPurchaseQuantity, Math.min(item.maxPurchaseQuantity, item.availableStock || item.maxPurchaseQuantity))"
                :disabled="!item.valid || busyId === item.id"
                size="small"
                controls-position="right"
                @change="quantity => updateQuantity(item, quantity)"
              />
            </div>
            <div class="line-total">
              <small>合计</small>
              <strong>￥{{ money(Number(item.salePrice) * item.quantity) }}</strong>
            </div>
          </div>
          <el-button link type="danger" :loading="busyId === item.id" @click="removeItem(item)">删除</el-button>
        </article>
      </main>

      <aside class="cart-summary">
        <h2>结算明细</h2>
        <div><span>购物车商品</span><strong>{{ cart.itemCount }} 件</strong></div>
        <div><span>已选商品</span><strong>{{ cart.selectedCount }} 件</strong></div>
        <div class="summary-total"><span>商品合计</span><strong>¥{{ money(cart.selectedAmount) }}</strong></div>
        <el-button type="primary" size="large" :disabled="!cart.selectedCount" @click="checkout">去结算</el-button>
        <el-button plain @click="$router.push('/addresses')">管理收货地址</el-button>
        <p>非处方药也应按说明合理使用，下单前请确认规格和数量。</p>
      </aside>
    </div>
  </section>
</template>

<script src="./cart/CartView.js"></script>

<style scoped lang="scss" src="./cart/CartView.scss"></style>
