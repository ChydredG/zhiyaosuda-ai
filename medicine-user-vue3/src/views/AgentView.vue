<template>
  <section class="content-width page-section agent-layout">
    <aside class="conversation-panel">
      <h3>咨询记录</h3>
      <el-empty :image-size="72" description="暂无会话" />
    </aside>
    <div class="chat-panel">
      <div class="chat-title">
        <div>
          <h1>AI 用药助手</h1>
          <p>描述症状后，Agent 将先追问和风险分级，再查询可售 OTC 药品。</p>
        </div>
        <el-tag type="warning">仅供演示</el-tag>
      </div>
      <div class="message-area">
        <el-alert
          title="AI 生成内容仅供信息参考，不能替代医生诊断或药师建议。"
          type="warning"
          show-icon
          :closable="false"
        />
        <el-empty description="等待接入 medicine-agent" />
      </div>
      <div class="composer">
        <el-input
          v-model="message"
          type="textarea"
          :rows="3"
          maxlength="2000"
          show-word-limit
          placeholder="例如：鼻塞、流鼻涕一天了，没有发烧……"
        />
        <el-button type="primary" disabled>发送</el-button>
      </div>
    </div>
    <aside class="recommendation-panel">
      <h3>候选药品</h3>
      <el-empty :image-size="72" description="完成安全检查后显示" />
    </aside>
  </section>
</template>

<script src="./agent/AgentView.js"></script>

<style scoped lang="scss" src="./agent/AgentView.scss"></style>
