<template>
  <section v-loading="loading" class="content-width order-page">
    <header class="order-heading">
      <div><span>订单中心</span><h1>我的订单</h1><p>查看付款、备货和配送进度。</p></div>
      <el-select v-model="status" clearable placeholder="全部状态" @change="loadOrders">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
    </header>
    <el-empty v-if="!loading && !orders.length" description="暂无订单">
      <el-button type="primary" @click="$router.push('/')">去选购药品</el-button>
    </el-empty>
    <div v-else class="order-list">
      <article v-for="order in orders" :key="order.id" class="order-card">
        <header>
          <div><strong>订单 {{ order.orderNo }}</strong><small>{{ formatTime(order.orderTime) }}</small></div>
          <div><el-tag :type="statusType(order.status)">{{ statusLabel(order.status) }}</el-tag><el-tag type="success">{{ payLabel(order.payStatus) }}</el-tag></div>
        </header>
        <div class="order-items">
          <div v-for="item in order.items" :key="item.id || item.skuId">
            <span>{{ item.drugName }} · {{ item.specification }}</span><span>× {{ item.quantity }}</span><strong>￥{{ money(item.subtotalAmount) }}</strong>
          </div>
        </div>
        <div class="delivery-block">
          <p><strong>{{ order.consignee }}</strong> {{ maskPhone(order.phone) }}</p>
          <p>{{ order.address }}</p>
          <p v-if="order.deliveryStatus">配送进度：{{ deliveryLabel(order.deliveryStatus) }}</p>
          <p v-if="order.refundReason">退款原因：{{ order.refundReason }}</p>
        </div>
        <footer>
          <el-button text type="primary" @click="$router.push(`/orders/${order.id}`)">查看详情</el-button>
          <span>配送费 ￥{{ money(order.deliveryFee) }}</span>
          <strong>{{ order.payStatus === 'REFUNDED' ? '已退款' : '实付' }} ￥{{ money(order.totalAmount) }}</strong>
        </footer>
      </article>
    </div>
    <el-pagination v-if="total > pageSize" class="order-pagination" background layout="prev, pager, next"
      :current-page="current" :page-size="pageSize" :total="total" @current-change="changePage" />
  </section>
</template>

<script src="./order-list/OrderListView.js"></script>
<style scoped lang="scss" src="./order-list/OrderListView.scss"></style>
