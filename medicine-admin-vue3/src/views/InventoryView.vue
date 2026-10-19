<template>
  <section v-loading="loading" class="inventory-page">
    <div class="page-title"><div><h1>库存管理</h1><p>处理低库存预警，人工入库或出库并保留审计流水。</p></div><el-button type="primary" @click="openAdjust()">人工调整</el-button></div>
    <el-tabs v-model="activeTab" @tab-change="load">
      <el-tab-pane label="库存预警" name="warning">
        <el-card shadow="never">
          <el-table :data="warningPage.records" row-key="skuId">
            <el-table-column prop="skuCode" label="SKU编码" width="150" />
            <el-table-column label="药品"><template #default="{ row }"><strong>{{ row.drugName }}</strong><br><small>{{ row.specification }}</small></template></el-table-column>
            <el-table-column prop="stockQuantity" label="账面库存" width="100" />
            <el-table-column prop="lockedQuantity" label="锁定" width="80" />
            <el-table-column label="可用库存" width="100"><template #default="{ row }"><el-tag type="danger">{{ row.availableQuantity }}</el-tag></template></el-table-column>
            <el-table-column prop="warningThreshold" label="预警值" width="90" />
            <el-table-column label="操作" width="100"><template #default="{ row }"><el-button link type="primary" @click="openAdjust(row)">调整</el-button></template></el-table-column>
          </el-table>
          <el-pagination v-model:current-page="warningQuery.current" :page-size="warningQuery.size" :total="warningPage.total" layout="total, prev, pager, next" @current-change="loadWarnings" />
        </el-card>
      </el-tab-pane>
      <el-tab-pane label="库存流水" name="changes">
        <el-card shadow="never">
          <el-table :data="changePage.records" row-key="id">
            <el-table-column prop="createTime" label="时间" width="170"><template #default="{ row }">{{ formatTime(row.createTime) }}</template></el-table-column>
            <el-table-column label="药品"><template #default="{ row }"><strong>{{ row.drugName }}</strong><br><small>{{ row.skuCode || `SKU #${row.skuId}` }}</small></template></el-table-column>
            <el-table-column prop="changeType" label="类型" width="120"><template #default="{ row }">{{ typeLabel(row.changeType) }}</template></el-table-column>
            <el-table-column label="数量" width="100"><template #default="{ row }"><b :class="row.changeQuantity > 0 ? 'positive' : 'negative'">{{ row.changeQuantity > 0 ? '+' : '' }}{{ row.changeQuantity }}</b></template></el-table-column>
            <el-table-column prop="orderId" label="关联订单" width="110"><template #default="{ row }">{{ row.orderId || '--' }}</template></el-table-column>
            <el-table-column prop="reason" label="原因" min-width="180"><template #default="{ row }">{{ row.reason || '--' }}</template></el-table-column>
          </el-table>
          <el-pagination v-model:current-page="changeQuery.current" :page-size="changeQuery.size" :total="changePage.total" layout="total, prev, pager, next" @current-change="loadChanges" />
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="adjustVisible" title="人工调整库存" width="460px">
      <el-form label-position="top">
        <el-form-item label="SKU ID"><el-input-number v-model="form.skuId" :min="1" :controls="false" style="width:100%" /></el-form-item>
        <el-form-item label="调整类型"><el-radio-group v-model="form.operation"><el-radio-button value="IN">入库</el-radio-button><el-radio-button value="OUT">出库</el-radio-button></el-radio-group></el-form-item>
        <el-form-item label="数量"><el-input-number v-model="form.quantity" :min="1" :max="999999" style="width:100%" /></el-form-item>
        <el-form-item label="原因"><el-input v-model="form.reason" type="textarea" maxlength="500" show-word-limit placeholder="如：采购到货、盘点纠正、破损报废" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="adjustVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitAdjust">确认调整</el-button></template>
    </el-dialog>
  </section>
</template>

<script src="./inventory/InventoryView.js"></script>
<style scoped lang="scss" src="./inventory/InventoryView.scss"></style>
