<template>
  <section v-loading="loading" class="rider-page">
    <div class="page-title"><div><h1>骑手管理</h1><p>维护骑手账号、联系方式和接单状态。</p></div><el-button type="primary" @click="openDialog()">新增骑手</el-button></div>
    <el-card shadow="never">
      <el-table :data="riders" row-key="id">
        <el-table-column prop="name" label="姓名" min-width="120" />
        <el-table-column prop="phone" label="手机号" min-width="150" />
        <el-table-column label="工作状态" width="120"><template #default="{ row }"><el-tag :type="workType(row.workStatus)">{{ workLabel(row.workStatus) }}</el-tag></template></el-table-column>
        <el-table-column label="账号状态" width="110"><template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template></el-table-column>
        <el-table-column label="最后登录" min-width="160"><template #default="{ row }">{{ formatTime(row.lastLoginTime) }}</template></el-table-column>
        <el-table-column label="操作" width="150"><template #default="{ row }"><el-button link type="primary" @click="openDialog(row)">编辑</el-button><el-button link type="danger" @click="remove(row)">删除</el-button></template></el-table-column>
      </el-table>
    </el-card>
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑骑手' : '新增骑手'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="姓名" prop="name"><el-input v-model="form.name" maxlength="50" /></el-form-item>
        <el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" maxlength="11" /></el-form-item>
        <el-form-item label="工作状态"><el-select v-model="form.workStatus" style="width:100%"><el-option label="可接单" value="AVAILABLE" /><el-option label="配送中" value="BUSY" /><el-option label="离线" value="OFFLINE" /></el-select></el-form-item>
        <el-form-item label="账号状态"><el-radio-group v-model="form.status"><el-radio-button :value="1">启用</el-radio-button><el-radio-button :value="0">禁用</el-radio-button></el-radio-group></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
    </el-dialog>
  </section>
</template>
<script src="./rider-manage/RiderManageView.js"></script>
