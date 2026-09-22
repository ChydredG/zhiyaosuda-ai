<template>
  <section class="business-page">
    <div class="page-title">
      <div><h1>骑手管理</h1><p>维护平台配送人员及当前接单状态。</p></div>
      <el-button type="primary" @click="openDialog()">新增骑手</el-button>
    </div>
    <el-card shadow="never" class="filter-card">
      <el-input v-model="keyword" clearable placeholder="编号 / 姓名 / 手机号" @keyup.enter="loadRiders(1)" />
      <el-select v-model="status" clearable placeholder="全部状态" @change="loadRiders(1)">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="loadRiders(1)">查询</el-button>
    </el-card>
    <el-table v-loading="loading" :data="riders" stripe>
      <el-table-column prop="riderNo" label="骑手编号" min-width="180" />
      <el-table-column prop="name" label="姓名" width="140" />
      <el-table-column prop="phone" label="手机号" width="150" />
      <el-table-column label="状态" width="120"><template #default="scope"><el-tag :type="statusType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag></template></el-table-column>
      <el-table-column label="创建时间" min-width="180"><template #default="scope">{{ formatTime(scope.row.createTime) }}</template></el-table-column>
      <el-table-column label="操作" width="280">
        <template #default="scope">
          <el-button link type="primary" :disabled="scope.row.status === 'DELIVERING'" @click="openDialog(scope.row)">编辑</el-button>
          <el-dropdown v-if="scope.row.status !== 'DELIVERING'" @command="value => changeStatus(scope.row, value)">
            <el-button link type="primary">切换状态</el-button>
            <template #dropdown><el-dropdown-menu>
              <el-dropdown-item v-for="item in manualStatuses" :key="item.value" :command="item.value" :disabled="scope.row.status === item.value">{{ item.label }}</el-dropdown-item>
            </el-dropdown-menu></template>
          </el-dropdown>
          <span v-else class="busy-tip">配送中，完成订单后自动释放</span>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="current" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="loadRiders" />

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑骑手' : '新增骑手'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="姓名" prop="name"><el-input v-model="form.name" maxlength="50" /></el-form-item>
        <el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" maxlength="11" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
    </el-dialog>
  </section>
</template>

<script src="./rider/RiderView.js"></script>
<style scoped lang="scss" src="./rider/RiderView.scss"></style>
