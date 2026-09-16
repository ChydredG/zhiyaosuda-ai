<template>
  <div class="app-shell">
    <header class="site-header">
      <div class="content-width header-content">
        <router-link to="/" class="brand">
          <span class="brand-mark">药</span>
          <span>智药速达</span>
        </router-link>
        <nav class="nav-links">
          <router-link to="/">首页</router-link>
          <button
            type="button"
            :class="{ active: isCartRoute }"
            :aria-current="isCartRoute ? 'page' : undefined"
            @click="openProtectedModule('购物车', '/cart')"
          >
            购物车{{ cart.kindCount ? ` (${cart.kindCount})` : '' }}
          </button>
          <button type="button" :class="{ active: isOrderRoute }" @click="openProtectedModule('我的订单', '/orders')">我的订单</button>
        </nav>
        <el-button
          v-if="!session.isLoggedIn"
          type="primary"
          plain
          round
          @click="session.requireLogin()"
        >
          登录 / 注册
        </el-button>
        <el-dropdown v-else trigger="click" @command="handleUserCommand">
          <button type="button" class="user-menu-button">
            <span class="user-avatar">{{ session.user.nickname?.slice(0, 1) || '用' }}</span>
            <span>{{ session.user.nickname || maskedPhone }}</span>
            <span>⌄</span>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="orders">我的订单</el-dropdown-item>
              <el-dropdown-item command="addresses">收货地址</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <main>
      <router-view />
    </main>

    <nav class="mobile-tabbar" aria-label="用户端主导航">
      <router-link to="/" exact-active-class="active">
        <span class="tab-icon" aria-hidden="true">⌂</span>
        <small>首页</small>
      </router-link>
      <router-link to="/agent">
        <span class="tab-icon ai-icon" aria-hidden="true">AI</span>
        <small>问药</small>
      </router-link>
      <button type="button" :class="{ active: isCartRoute }" @click="openProtectedModule('购物车', '/cart')">
        <span v-if="cart.kindCount" class="cart-badge">{{ cart.kindCount > 99 ? '99+' : cart.kindCount }}</span>
        <span class="tab-icon" aria-hidden="true">▣</span>
        <small>购物车</small>
      </button>
      <button type="button" :class="{ active: isProfileRoute }" @click="openProtectedModule('我的订单', '/orders')">
        <span class="tab-icon" aria-hidden="true">○</span>
        <small>订单</small>
      </button>
    </nav>

    <el-dialog
      v-model="session.loginDialogVisible"
      title="手机号快捷登录"
      width="440px"
      destroy-on-close
      class="login-dialog"
    >
      <div class="login-intro">
        <span class="login-logo">药</span>
        <div>
          <strong>登录智药速达</strong>
          <p>未注册手机号验证成功后将自动创建账号</p>
        </div>
      </div>
      <el-form label-position="top" @submit.prevent>
        <el-form-item label="手机号">
          <el-input
            v-model="loginForm.phone"
            maxlength="11"
            placeholder="请输入 11 位手机号"
            inputmode="numeric"
          />
        </el-form-item>
        <el-form-item label="验证码">
          <div class="code-input-row">
            <el-input
              v-model="loginForm.code"
              maxlength="6"
              placeholder="请输入 6 位验证码"
              inputmode="numeric"
              @keyup.enter="login"
            />
            <el-button :disabled="countdown > 0" :loading="sendingCode" @click="sendCode">
              {{ countdown > 0 ? `${countdown} 秒后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-button type="primary" class="login-submit" :loading="loggingIn" @click="login">
          登录 / 注册
        </el-button>
      </el-form>
      <p class="login-agreement">登录即表示你已阅读并同意用户服务协议与隐私政策</p>
    </el-dialog>
  </div>
</template>

<script src="./app/App.js"></script>

<style lang="scss" src="./app/App.scss"></style>
