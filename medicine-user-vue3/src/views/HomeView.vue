<template>
  <section class="content-width catalog-page">
    <div class="catalog-heading">
      <div>
        <span class="eyebrow">OTC 在线药房</span>
        <h1>常用药品，一站选购</h1>
        <p>仅展示非处方药。购买前请仔细阅读说明书，并按说明使用。</p>
      </div>
      <el-input v-model="keyword" clearable class="drug-search" placeholder="搜索药品名称、品牌或适用症">
        <template #prefix>⌕</template>
      </el-input>
    </div>

    <div class="catalog-layout">
      <aside class="category-sidebar">
        <div class="sidebar-title"><strong>药品分类</strong><span>{{ activeCategories.length }} 个分类</span></div>
        <button type="button" class="category-option" :class="{ active: selectedCategoryId === null }" @click="selectCategory(null)">
          <span class="category-icon">全</span>
          <span class="category-label"><strong>全部药品</strong><small>{{ selectedCategoryId === null ? `${total} 件商品` : '查看全部' }}</small></span>
          <span>›</span>
        </button>
        <transition-group name="category-tree" tag="div" class="category-tree-list">
          <button
            v-for="category in categoryRows"
            :key="category.id"
            type="button"
            class="category-option"
            :class="{ active: selectedCategoryId === category.id }"
            :style="{ paddingLeft: `${16 + category.depth * 18}px` }"
            :aria-expanded="category.hasChildren ? isCategoryExpanded(category.id) : undefined"
            @click="selectCategoryRow(category)"
          >
            <span class="category-icon">{{ category.name.slice(0, 1) }}</span>
            <span class="category-label">
              <strong>{{ category.name }}</strong>
              <small>{{ category.hasChildren ? '包含下级分类' : '查看分类药品' }}</small>
            </span>
            <span
              class="category-toggle"
              :class="{ 'has-children': category.hasChildren, expanded: isCategoryExpanded(category.id) }"
              aria-hidden="true"
            >{{ category.hasChildren ? '›' : '' }}</span>
          </button>
        </transition-group>
      </aside>

      <main v-loading="loading" class="product-area">
        <div class="product-toolbar">
          <div><h2>{{ selectedCategory?.name || '全部在售药品' }}</h2><span>共找到 {{ total }} 件商品</span></div>
          <el-select v-model="sortMode" class="sort-select" @change="changeSort">
            <el-option label="综合排序" value="default" />
            <el-option label="价格从低到高" value="priceAsc" />
            <el-option label="销量优先" value="salesDesc" />
          </el-select>
        </div>

        <div v-if="products.length" class="product-grid">
          <article v-for="product in products" :key="product.id" class="product-card" tabindex="0" @click="openDetail(product)" @keyup.enter="openDetail(product)">
            <div class="product-image-wrap">
              <el-image v-if="product.coverImageUrl" :src="product.coverImageUrl" fit="contain" class="product-image">
                <template #error><div class="product-image-empty">暂无图片</div></template>
              </el-image>
              <div v-else class="product-image-empty">暂无图片</div>
              <span class="otc-badge">{{ product.otcType === 'OTC_A' ? 'OTC 甲类' : 'OTC 乙类' }}</span>
              <span v-if="!product.inStock" class="stock-badge">暂时缺货</span>
            </div>
            <div class="product-info">
              <h3>{{ product.tradeName || product.genericName }}</h3>
              <p class="generic-name">{{ product.genericName }} · {{ product.dosageForm }}</p>
              <p class="indication">{{ product.indications || ingredientSummary(product.activeIngredients) }}</p>
              <div class="specification">{{ product.preferredSku?.specification || '暂无启用规格' }}</div>
              <div class="product-bottom">
                <div class="price-block">
                  <span v-if="product.preferredSku">¥</span><strong>{{ price(product) }}</strong><small>/{{ product.preferredSku?.packageUnit || '盒' }}</small>
                </div>
                <el-button type="primary" plain round @click.stop="openDetail(product)">选择规格</el-button>
              </div>
            </div>
          </article>
        </div>
        <el-empty v-else :description="loading ? '正在加载药品' : '当前分类暂无在售药品'" />
        <el-pagination
          v-if="total > 12"
          class="catalog-pagination"
          background
          layout="prev, pager, next"
          :current-page="currentPage"
          :page-size="12"
          :total="total"
          @current-change="changePage"
        />
      </main>
    </div>

    <transition name="chat-panel">
      <div v-if="chatOpen" class="ai-chat-layer" @click.self="closeAiChat">
      <section class="ai-chat-card">
        <header>
          <div class="ai-avatar">AI</div>
          <div class="chat-title-copy">
            <strong>智药助手</strong>
            <span class="chat-heading-subtitle">帮你整理需求并筛选 OTC 药品</span>
            <span class="chat-current-conversation">{{ currentConversationTitle }}</span>
          </div>
          <button
            type="button"
            class="chat-conversation-toggle"
            aria-controls="chat-conversation-panel"
            :aria-expanded="conversationPanelOpen"
            @click="toggleConversationPanel"
          >
            <span aria-hidden="true">☰</span>
            会话
          </button>
          <button type="button" class="chat-close-button" aria-label="关闭聊天框" @click="closeAiChat">×</button>
        </header>
        <div class="chat-workspace">
          <button
            v-if="conversationPanelOpen"
            type="button"
            class="chat-sidebar-backdrop"
            aria-label="关闭会话列表"
            @click="conversationPanelOpen = false"
          ></button>
          <aside
            id="chat-conversation-panel"
            v-loading="conversationLoading"
            class="chat-sidebar"
            :class="{ open: conversationPanelOpen }"
          >
            <button
              type="button"
              class="new-conversation-button"
              :disabled="chatSending || chatLoading || conversationLoading"
              @click="createConversation"
            >
              <span aria-hidden="true">＋</span>
              新对话
            </button>
            <div class="chat-conversation-list">
              <button
                v-for="conversation in chatConversations"
                :key="conversation.id"
                type="button"
                class="chat-conversation-item"
                :class="{ active: conversation.id === currentConversationId }"
                :disabled="cancelling || chatLoading"
                @click="changeConversation(conversation.id)"
              >
                <span>{{ conversation.title || '新对话' }}</span>
                <small>会话 #{{ conversation.id }}</small>
              </button>
              <p v-if="!conversationLoading && !chatConversations.length" class="chat-conversation-empty">
                暂无会话
              </p>
            </div>
          </aside>
          <div class="chat-main">
            <reception-panel v-if="currentConversationId || (!chatLoading && !conversationLoading && !chatSending)"
              :key="currentConversationId || 0" ref="reception" :conversation="currentConversationId || 0"
              @change="receptionChanged" @start="startService" />
            <div ref="chatMessagesRef" v-loading="chatLoading" class="chat-messages">
              <div
                v-for="message in messages"
                :key="message.id || message.localId"
                class="chat-message"
                :class="[message.role, { error: message.error, streaming: message.streaming }]"
              >
                <figure v-if="message.citation" class="chat-citation">
                  <strong>{{ message.citation.title }}</strong>
                  <blockquote>{{ message.citation.text }}</blockquote>
                  <figcaption>来源 · {{ message.citation.source }} · 版本 {{ message.citation.revision }}</figcaption>
                </figure>
                <div v-else-if="message.role === 'assistant'" class="chat-message-content" v-html="messageHtml(message)"></div>
                <div v-else class="chat-message-content">{{ message.content }}</div>
                <button
                  v-if="!paused && message.error && message.retryable"
                  type="button"
                  class="chat-retry-button"
                  :disabled="chatSending"
                  @click="retryMessage(message)"
                >
                  重新尝试
                </button>
                <div v-for="(question, index) in message.missingQuestions" :key="index" class="chat-message-content">
                  {{ question }}
                </div>
                <div v-if="message.serviceAction" v-entry-visible="displayedRole(message.serviceAction)" class="chat-service">
                  <template v-if="message.serviceAction.kind === 'CHOOSE'">
                    <button
                      v-for="label in message.serviceAction.labels"
                      :key="label"
                      type="button"
                      :disabled="chatSending || chatLoading"
                      @click="chooseService(label)"
                    >{{ label }}</button>
                  </template>
                  <router-link v-else-if="message.serviceAction.kind === 'NAVIGATE'" :to="message.serviceAction.to">
                    {{ message.serviceAction.label }}
                  </router-link>
                  <template v-else-if="message.serviceAction.href">
                    <a :href="message.serviceAction.href" target="_blank" rel="noopener noreferrer">
                      打开{{ message.serviceAction.label }}入口 ↗
                    </a>
                    <small>将在新页面打开，不会自动发送聊天记录。</small>
                  </template>
                  <small v-else-if="message.serviceAction.label === '医师' || !channels.includes(message.serviceAction.label === '药师' ? 'PHARMACIST' : 'SUPPORT')">
                    {{ message.serviceAction.label }}入口暂未开通
                  </small>
                  <button v-if="message.serviceAction.kind === 'CONTACT' && message.serviceAction.label !== '医师' &&
                    channels.includes(message.serviceAction.label === '药师' ? 'PHARMACIST' : 'SUPPORT') && !paused"
                    type="button" @click="reception?.choose(message.serviceAction.label === '药师' ? 'PHARMACIST' : 'SUPPORT')">
                    申请{{ message.serviceAction.label }}接待
                  </button>
                  <button v-if="orderRead && (message.serviceAction.to === '/orders' || message.serviceAction.label === '平台客服')"
                    type="button" @click="reception?.orders()">选择本人订单</button>
                </div>
                <div v-if="message.recommendations?.length" class="chat-recommendations">
                  <ai-drug-recommendation-card
                    v-for="item in message.recommendations"
                    :key="`${item.spuId}-${item.skuId || 0}`"
                    :recommendation="item"
                    @select="openRecommendation"
                  />
                </div>
              </div>
              <div v-if="pendingTasks.length" class="chat-tasks" aria-label="待处理事项">
                <strong>还有这些事项</strong>
                <div v-for="task in pendingTasks" :key="task.id" class="chat-task">
                  <span>{{ task.label }}</span>
                  <button type="button" :aria-label="'继续' + task.label" :disabled="chatSending || chatLoading"
                    @click="handleTask(task, true)">继续</button>
                  <button type="button" :aria-label="'放弃' + task.label" :disabled="chatSending || chatLoading"
                    @click="handleTask(task, false)">放弃</button>
                </div>
              </div>
              <div v-if="chatSending && chatStreamingStatus" class="chat-message assistant pending" role="status">
                {{ chatStreamingStatus }}
                <button v-if="canCancel" type="button" class="chat-cancel" :disabled="cancelling"
                  @click="cancelRound">取消本次请求</button>
              </div>
            </div>
            <div class="chat-notice">AI 建议仅供参考，不能替代医生或药师。</div>
            <div v-if="!paused" class="chat-composer">
              <el-input
                ref="chatInputRef"
                v-model="chatInput"
                type="textarea"
                resize="none"
                :autosize="{ minRows: 1, maxRows: 4 }"
                maxlength="2000"
                :disabled="chatSending || chatLoading || conversationLoading"
                placeholder="描述你的症状或用药需求…"
                @keydown="handleChatKeydown"
              />
              <el-button type="primary" circle :disabled="chatLoading || conversationLoading" :loading="chatSending" aria-label="发送消息" @click="sendMessage">➤</el-button>
            </div>
          </div>
        </div>
      </section>
      </div>
    </transition>
    <button v-if="!chatOpen" type="button" class="ai-floating-button" aria-label="打开 AI 用药助手" @click="openAiChat">
      <span>AI</span><small>问药</small>
    </button>
    <drug-detail-dialog
      v-model="detailDialogOpen"
      :spu-id="detailSpuId"
      :initial-sku-id="detailSkuId"
    />
  </section>
</template>

<script src="./home/HomeView.js"></script>

<style scoped lang="scss" src="./home/HomeView.scss"></style>
