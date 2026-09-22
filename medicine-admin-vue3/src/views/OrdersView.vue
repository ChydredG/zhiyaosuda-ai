<template>
  <section class="business-page">
    <div class="page-title">
      <div><h1>订单管理</h1><p>处理已模拟付款的订单、指派骑手并完成配送或退款。</p></div>
    </div>
    <el-card shadow="never" class="filter-card">
      <el-input v-model="keyword" clearable placeholder="订单号 / 收货人 / 手机号" @keyup.enter="loadOrders(1)" />
      <el-select v-model="status" clearable placeholder="全部状态" @change="loadOrders(1)">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="loadOrders(1)">查询</el-button>
    </el-card>

    <el-table v-loading="loading" :data="orders" row-key="id" stripe>
      <el-table-column type="expand">
        <template #default="scope">
          <div class="order-expand">
            <p><strong>收货地址：</strong>{{ scope.row.consignee }} · {{ scope.row.phone }} · {{ scope.row.addressSnapshot }}</p>
            <p v-if="scope.row.riderName"><strong>配送骑手：</strong>{{ scope.row.riderName }} · {{ scope.row.riderPhone }}</p>
            <p v-if="scope.row.userRemark"><strong>用户备注：</strong>{{ scope.row.userRemark }}</p>
            <p v-if="scope.row.refundReason"><strong>退款原因：</strong>{{ scope.row.refundReason }}</p>
            <el-table :data="scope.row.items" size="small">
              <el-table-column prop="drugName" label="药品" />
              <el-table-column prop="skuSpecification" label="规格" />
              <el-table-column prop="unitPrice" label="单价" width="100" />
              <el-table-column prop="quantity" label="数量" width="80" />
              <el-table-column prop="subtotalAmount" label="小计" width="110" />
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单号" min-width="210" />
      <el-table-column label="收货人" width="150"><template #default="scope">{{ scope.row.consignee }}<br><small>{{ scope.row.phone }}</small></template></el-table-column>
      <el-table-column label="金额" width="120"><template #default="scope">￥{{ money(scope.row.paidAmount) }}</template></el-table-column>
      <el-table-column label="支付" width="90"><template #default="scope"><el-tag type="success" size="small">{{ scope.row.payStatus === 'REFUNDED' ? '已退款' : '已付款' }}</el-tag></template></el-table-column>
      <el-table-column label="状态" width="110"><template #default="scope"><el-tag :type="statusType(scope.row.status)" size="small">{{ statusLabel(scope.row.status) }}</el-tag></template></el-table-column>
      <el-table-column label="下单时间" width="170"><template #default="scope">{{ formatTime(scope.row.orderTime) }}</template></el-table-column>
      <el-table-column label="操作" min-width="250" fixed="right">
        <template #default="scope">
          <el-button v-if="scope.row.status === 'PENDING_PROCESSING'" link type="primary" :loading="busyId === scope.row.id" @click="prepare(scope.row)">开始备货</el-button>
          <el-button v-if="scope.row.status === 'PREPARING'" link type="primary" @click="openAssign(scope.row)">指派骑手</el-button>
          <el-button v-if="scope.row.status === 'DELIVERING'" link type="success" :loading="busyId === scope.row.id" @click="complete(scope.row)">完成配送</el-button>
          <el-button v-if="canRefund(scope.row)" link type="danger" :loading="busyId === scope.row.id" @click="refund(scope.row)">退款</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="current" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="loadOrders" />

    <el-dialog v-model="assignVisible" title="指派配送骑手" width="480px">
      <el-select v-model="selectedRiderId" filterable placeholder="请选择当前可用骑手" class="full-width">
        <el-option v-for="rider in availableRiders" :key="rider.id" :label="`${rider.name} · ${rider.phone}`" :value="rider.id" />
      </el-select>
      <el-empty v-if="!availableRiders.length" description="暂无可用骑手" />
      <template #footer><el-button @click="assignVisible = false">取消</el-button><el-button type="primary" :disabled="!selectedRiderId" :loading="assigning" @click="assign">确认指派</el-button></template>
    </el-dialog>
  </section>
</template>

<script src="./orders/OrdersView.js"></script>
<style scoped lang="scss" src="./orders/OrdersView.scss"></style>
