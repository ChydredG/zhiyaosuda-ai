<template>
  <section v-loading="loading" class="manage-page">
    <div class="page-title"><div><h1>订单管理</h1><p>查看订单状态、指派骑手并处理模拟退款。</p></div></div>
    <el-card shadow="never" class="filter-card">
      <el-form inline @submit.prevent>
        <el-form-item><el-input v-model="query.keyword" clearable placeholder="订单号 / 收货人 / 手机号" @keyup.enter="search" /></el-form-item>
        <el-form-item><el-select v-model="query.status" clearable placeholder="全部状态"><el-option v-for="item in statuses" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item><el-button type="primary" @click="search">查询</el-button><el-button @click="reset">重置</el-button></el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="never">
      <el-table :data="page.records" row-key="id">
        <el-table-column prop="orderNo" label="订单号" min-width="190" />
        <el-table-column label="收货信息" min-width="190"><template #default="{ row }"><strong>{{ row.consignee }}</strong><br><small>{{ row.phone }} · {{ row.address }}</small></template></el-table-column>
        <el-table-column label="金额" width="110"><template #default="{ row }">￥{{ money(row.totalAmount) }}</template></el-table-column>
        <el-table-column label="订单状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
        <el-table-column label="配送" min-width="130"><template #default="{ row }">{{ deliveryLabel(row.deliveryStatus) }}<small v-if="row.riderId"><br>骑手 #{{ row.riderId }}</small></template></el-table-column>
        <el-table-column label="下单时间" width="155"><template #default="{ row }">{{ formatTime(row.orderTime) }}</template></el-table-column>
        <el-table-column label="操作" fixed="right" width="230"><template #default="{ row }"><el-button link type="primary" @click="showDetail(row)">详情</el-button><el-button v-if="row.status === 'PENDING_PROCESSING'" link type="warning" @click="prepare(row)">开始备货</el-button><el-button v-if="canAssign(row)" link type="success" @click="openAssign(row)">指派</el-button><el-button v-if="canRefund(row)" link type="danger" @click="refund(row)">退款</el-button></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.current" v-model:page-size="query.size" :total="page.total" layout="total, prev, pager, next" @current-change="load" />
    </el-card>

    <el-drawer v-model="detailVisible" title="订单详情" size="520px">
      <template v-if="selected"><el-descriptions :column="1" border><el-descriptions-item label="订单号">{{ selected.orderNo }}</el-descriptions-item><el-descriptions-item label="支付">{{ selected.payStatus === 'REFUNDED' ? '已退款' : '模拟付款成功' }}</el-descriptions-item><el-descriptions-item label="地址">{{ selected.consignee }} {{ selected.phone }}<br>{{ selected.address }}</el-descriptions-item><el-descriptions-item label="备注">{{ selected.remark || '无' }}</el-descriptions-item></el-descriptions><h3>商品明细</h3><div v-for="item in selected.items" :key="item.id" class="detail-line"><span>{{ item.drugName }} · {{ item.specification }} × {{ item.quantity }}</span><strong>￥{{ money(item.subtotalAmount) }}</strong></div><template v-if="selected.deliveryEvents?.length"><h3>配送轨迹</h3><div v-for="event in selected.deliveryEvents" :key="`${event.eventType}-${event.createTime}`" class="detail-line"><span>{{ eventLabel(event.eventType) }}<small v-if="event.reason"><br>{{ event.reason }}</small></span><strong>{{ formatTime(event.createTime) }}</strong></div></template></template>
    </el-drawer>
    <el-dialog v-model="assignVisible" title="指派骑手" width="460px"><el-select v-model="riderId" filterable placeholder="请选择可用骑手" style="width:100%"><el-option v-for="rider in riders" :key="rider.id" :label="`${rider.name} · ${rider.phone} · ${workLabel(rider.workStatus)}`" :value="rider.id" :disabled="rider.status !== 1 || rider.workStatus === 'OFFLINE'" /></el-select><template #footer><el-button @click="assignVisible=false">取消</el-button><el-button type="primary" :loading="saving" :disabled="!riderId" @click="assign">确认指派</el-button></template></el-dialog>
  </section>
</template>
<script src="./order-manage/OrderManageView.js"></script>
<style scoped lang="scss" src="./order-manage/OrderManageView.scss"></style>
