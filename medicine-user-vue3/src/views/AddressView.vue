<template>
  <section v-loading="loading" class="content-width address-page">
    <header class="address-heading">
      <div><span>配送信息</span><h1>收货地址</h1><p>维护下单时使用的联系人和配送地址。</p></div>
      <el-button type="primary" @click="openDialog()">新增地址</el-button>
    </header>

    <el-empty v-if="!loading && !addresses.length" description="还没有收货地址">
      <el-button type="primary" @click="openDialog()">添加第一个地址</el-button>
    </el-empty>

    <div v-else class="address-grid">
      <article v-for="address in addresses" :key="address.id" class="address-card" :class="{ default: address.isDefault === 1 }">
        <header>
          <div><strong>{{ address.consignee }}</strong><span>{{ maskPhone(address.phone) }}</span></div>
          <el-tag v-if="address.isDefault === 1" type="success" size="small">默认地址</el-tag>
          <el-tag v-else-if="address.label" type="info" size="small">{{ address.label }}</el-tag>
        </header>
        <p>{{ address.provinceName }} {{ address.cityName }} {{ address.districtName }}</p>
        <p class="address-detail">{{ address.detail }}</p>
        <footer>
          <el-button v-if="address.isDefault !== 1" link type="primary" :loading="busyId === address.id" @click="setDefault(address)">设为默认</el-button>
          <span v-else>订单将优先使用此地址</span>
          <div><el-button link @click="openDialog(address)">编辑</el-button><el-button link type="danger" :loading="busyId === address.id" @click="removeAddress(address)">删除</el-button></div>
        </footer>
      </article>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑收货地址' : '新增收货地址'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-row two-columns">
          <el-form-item label="收货人" prop="consignee"><el-input v-model="form.consignee" maxlength="50" placeholder="请输入收货人姓名" /></el-form-item>
          <el-form-item label="联系电话" prop="phone"><el-input v-model="form.phone" maxlength="11" inputmode="numeric" placeholder="请输入手机号" /></el-form-item>
        </div>
        <div class="form-row three-columns">
          <el-form-item label="省份" prop="provinceName"><el-input v-model="form.provinceName" maxlength="50" placeholder="如：广东省" /></el-form-item>
          <el-form-item label="城市" prop="cityName"><el-input v-model="form.cityName" maxlength="50" placeholder="如：深圳市" /></el-form-item>
          <el-form-item label="区县" prop="districtName"><el-input v-model="form.districtName" maxlength="50" placeholder="如：南山区" /></el-form-item>
        </div>
        <el-form-item label="详细地址" prop="detail"><el-input v-model="form.detail" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="街道、门牌号、小区和楼栋房间号" /></el-form-item>
        <div class="form-row two-columns">
          <el-form-item label="地址标签"><el-input v-model="form.label" maxlength="30" placeholder="如：家、公司" /></el-form-item>
          <el-form-item label="默认地址"><el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" active-text="设为默认" /></el-form-item>
        </div>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveAddress">保存地址</el-button></template>
    </el-dialog>
  </section>
</template>

<script src="./address/AddressView.js"></script>

<style scoped lang="scss" src="./address/AddressView.scss"></style>
