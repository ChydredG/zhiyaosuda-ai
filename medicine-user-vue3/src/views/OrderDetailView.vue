<template>
  <section v-loading="loading" class="content-width order-detail-page">
    <el-page-header content="订单详情" @back="$router.push('/orders')" />
    <template v-if="order">
      <header class="summary-card">
        <div><small>订单号</small><h1>{{ order.orderNo }}</h1><p>{{ formatTime(order.orderTime) }}</p></div>
        <div class="summary-actions">
          <el-tag size="large" :type="statusType(order.status)">{{ statusLabel(order.status) }}</el-tag>
          <el-button v-if="canCancel" type="danger" plain :loading="cancelling" @click="cancelOrder">取消订单</el-button>
        </div>
      </header>
      <el-card shadow="never">
        <template #header><strong>商品明细</strong></template>
        <div v-for="item in order.items" :key="item.id || item.skuId" class="item-row">
          <span>{{ item.drugName }} · {{ item.specification }}</span><span>× {{ item.quantity }}</span><strong>￥{{ money(item.subtotalAmount) }}</strong>
        </div>
        <div class="amount-row"><span>商品 ￥{{ money(order.itemAmount) }} / 配送 ￥{{ money(order.deliveryFee) }}</span><strong>合计 ￥{{ money(order.totalAmount) }}</strong></div>
      </el-card>
      <el-card shadow="never">
        <template #header><strong>收货信息</strong></template>
        <p>{{ order.consignee }} / {{ order.phone }}</p><p>{{ order.address }}</p><p v-if="order.remark">备注：{{ order.remark }}</p>
      </el-card>
      <el-card v-if="order.deliveryEvents?.length" shadow="never">
        <template #header><strong>订单进度</strong></template>
        <el-timeline>
          <el-timeline-item v-for="(event, index) in order.deliveryEvents" :key="index" :timestamp="formatTime(event.createTime)">
            {{ eventLabel(event.eventType) }}<span v-if="event.reason">：{{ event.reason }}</span>
          </el-timeline-item>
        </el-timeline>
      </el-card>
      <el-alert v-if="order.cancelReason" :title="`取消原因：${order.cancelReason}`" type="info" :closable="false" />
      <el-alert v-if="order.refundReason" :title="`退款信息：${order.refundReason}`" type="success" :closable="false" />
    </template>
  </section>
</template>

<script src="./order-detail/OrderDetailView.js"></script>
<style scoped lang="scss" src="./order-detail/OrderDetailView.scss"></style>
