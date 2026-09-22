<template>
  <section v-loading="loading" class="content-width order-page">
    <header class="order-heading">
      <div><span>订单管理</span><h1>我的订单</h1><p>查看模拟付款、备货与骑手配送进度。</p></div>
      <el-select v-model="status" clearable placeholder="全部状态" @change="loadOrders(1)">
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
          <div class="order-status-tags">
            <el-tag type="success">{{ paymentLabel(order.payStatus) }}</el-tag>
            <el-tag :type="statusType(order.status)">{{ statusLabel(order.status) }}</el-tag>
          </div>
        </header>
        <div class="order-items">
          <div v-for="item in order.items" :key="item.id">
            <span><strong>{{ item.drugName }}</strong><small>{{ item.skuSpecification }} × {{ item.quantity }}</small></span>
            <b>￥{{ money(item.subtotalAmount) }}</b>
          </div>
        </div>
        <div class="delivery-info">
          <p><span>收货信息</span>{{ order.consignee }} · {{ order.phone }} · {{ order.addressSnapshot }}</p>
          <p v-if="order.riderName"><span>配送骑手</span>{{ order.riderName }} · {{ order.riderPhone }}</p>
          <p v-if="order.refundReason"><span>退款原因</span>{{ order.refundReason }}</p>
        </div>
        <footer>
          <span>共 {{ totalQuantity(order) }} 件，实付 <strong>￥{{ money(order.paidAmount) }}</strong></span>
          <el-button v-if="canRefund(order)" type="danger" plain :loading="busyId === order.id" @click="refund(order)">申请退款</el-button>
        </footer>
      </article>
    </div>

    <el-pagination
      v-if="total > pageSize"
      v-model:current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="prev, pager, next"
      class="order-pagination"
      @current-change="loadOrders"
    />
  </section>
</template>

<script src="./order/OrderView.js"></script>
<style scoped lang="scss" src="./order/OrderView.scss"></style>
