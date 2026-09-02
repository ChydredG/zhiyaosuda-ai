<template>
  <main class="login-page">
    <section class="login-intro">
      <div class="brand-mark">药</div>
      <p class="eyebrow">AI OTC MEDICINE DELIVERY</p>
      <h1>智药速达<br />管理工作台</h1>
      <p class="intro-copy">安全维护药品分类、商品资料、规格库存与展示图片。</p>
      <div class="security-note"><span>✓</span>管理接口已启用身份校验</div>
    </section>
    <section class="login-panel">
      <el-card shadow="never" class="login-card">
        <div class="login-heading">
          <span>管理员登录</span>
          <h2>欢迎回来</h2>
          <p>请输入管理员账户和密码进入管理端</p>
        </div>
        <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" label-position="top" @submit.prevent="submitLogin">
          <el-form-item label="管理员账户" prop="username">
            <el-input v-model.trim="loginForm.username" size="large" maxlength="50" autocomplete="username" placeholder="请输入管理员账户" @keyup.enter="submitLogin" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="loginForm.password" size="large" type="password" maxlength="100" autocomplete="current-password" placeholder="请输入密码" show-password @keyup.enter="submitLogin" />
          </el-form-item>
          <el-button class="login-button" type="primary" size="large" native-type="submit" :loading="submitting" @click="submitLogin">登录管理端</el-button>
        </el-form>
        <p class="login-tip">为保障后台数据安全，请勿在公共设备保存登录状态。</p>
      </el-card>
    </section>
  </main>
</template>

<script src="./login/LoginView.js"></script>

<style scoped lang="scss" src="./login/LoginView.scss"></style>
