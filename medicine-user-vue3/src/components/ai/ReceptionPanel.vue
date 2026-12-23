<template>
  <section v-if="visible" class="reception" aria-label="订单与人工服务">
    <div class="tools">
      <button v-if="!conversation && (data.orderRead || data.channels?.length)" @click="emit('start')">新建服务会话</button>
      <button v-if="conversation && data.orderRead" :disabled="busy" @click="orders">查本人订单</button>
      <button v-if="data.directory || data.channels?.length" :disabled="busy" @click="toggle('directory')">人工服务</button>
      <button v-if="ticket && state !== 'AI_SERVING'" :disabled="busy" @click="toggle('ticket')">
        {{ names[ticket.target] }} · {{ states[state] || '待核对' }}
      </button>
      <button v-if="panel" :disabled="busy" @click="reset">收起</button>
    </div>
    <p v-if="error" role="alert">{{ error }} <button :disabled="busy" @click="refresh">重新查询</button></p>
    <div v-if="panel === 'orders'">
      <p>最近 20 笔订单 · 请选择一笔查看，摘要不会发送给 AI。</p>
      <select aria-label="选择本人订单" :value="order?.id || ''" @change="selectOrder($event.target.value)">
        <option value="">{{ choices.length ? '请选择订单' : '暂无可选订单' }}</option>
        <option v-for="item in choices" :key="item.id" :value="item.id">
          尾号 {{ item.suffix }} · {{ status[item.status] || '查看详情' }} · {{ item.updated }}
        </option>
      </select>
      <div v-if="order">
        <p>订单尾号 {{ order.suffix }} · {{ status[order.status] || '状态待核实' }} · {{ order.updated }} 更新</p>
        <p>{{ delivery[order.delivery] || '暂无配送进度，请查看订单详情' }}。无法核实骑手位置及到达时间。</p>
        <p>{{ order.refunded ? '平台已记录退款，到账情况请核对支付渠道。' : '暂无可核实的退款记录，请查看订单详情。' }}</p>
        <router-link :to="'/orders/' + order.id">查看这笔订单详情</router-link>
      </div>
      <router-link v-else to="/orders">查看全部订单</router-link>
    </div>
    <div v-if="panel === 'directory'">
      <p>查看渠道不会分享记录。打开外部入口后，是否接诊由服务方确认。</p>
      <div v-for="(name, role) in names" :key="role" v-entry-visible="available(role) || link(role) ? role : null" class="tools">
        <strong>{{ name }}</strong>
        <button v-if="available(role)" :disabled="active || busy" @click="conversation ? choose(role) : emit('start')">
          {{ conversation ? '申请接待' : '新建会话后可申请' }}
        </button>
        <a v-if="link(role)" :href="link(role)" target="_blank" rel="noopener noreferrer">打开{{ name }}入口 ↗</a>
        <span v-if="!available(role) && !link(role)">暂未开通</span>
      </div>
    </div>
    <form v-if="panel === 'confirm'" @submit.prevent="submit">
      <strong>接收方为{{ names[target] }} · {{ target === 'SUPPORT' ? '协助处理交易问题' : '提供用药咨询' }}</strong>
      <p>仅分享勾选的摘要，不附带订单和对话历史。请勿填写姓名、联系方式或地址。</p>
      <label><input v-model="share" type="checkbox" /> 同意向{{ names[target] }}分享以下摘要</label>
      <template v-if="share">
        <select v-if="target === 'SUPPORT'" v-model="summary" required aria-label="交易问题">
          <option value="">请选择交易问题</option>
          <option v-for="item in data.topics" :key="item">{{ item }}</option>
        </select>
        <textarea v-else v-model="summary" required maxlength="240" aria-label="药师摘要" placeholder="简述希望药师解答的问题"></textarea>
      </template>
      <div class="tools">
        <button class="primary" :disabled="busy || uncertain || (share && !summary.trim())">
          {{ busy ? '正在提交…' : share ? '确认分享并申请' : '不分享摘要，确认申请' }}
        </button>
        <button type="button" :disabled="busy" @click="toggle('directory')">仅查看渠道</button>
      </div>
    </form>
    <div v-if="panel === 'ticket' && ticket">
      <p v-if="state === 'QUEUING'">申请已受理，正在等待{{ names[ticket.target] }}领取。下方仍是 AI 对话。</p>
      <p v-if="state === 'HUMAN_SERVING'">已接入{{ names[ticket.target] }}，AI 已暂停。仅发送此处输入的消息。</p>
      <p v-if="state === 'COMPLETED'">本次接待已结束。恢复 AI 后不会带入人工聊天记录。</p>
      <p v-if="['CANCELLED', 'TIMEOUT'].includes(state)">本次申请{{ states[state] }}，可重新选择服务或查看<router-link to="/orders">我的订单</router-link>。</p>
      <p v-if="ticket.summary">已分享 · {{ ticket.summary }}</p>
      <div v-if="ticket.messages?.length" ref="log" role="log" class="log">
        <p v-for="line in ticket.messages" :key="line.id"><b>{{ line.actor === 'USER' ? '我' : names[ticket.target] }}</b> · {{ line.body }}</p>
      </div>
      <form v-if="state === 'HUMAN_SERVING'" @submit.prevent="act('MESSAGE', draft.trim())">
        <textarea v-model="draft" maxlength="500" :disabled="busy || uncertain" :placeholder="'发给' + names[ticket.target] + '，请勿填写个人身份信息'"></textarea>
        <button class="primary" :disabled="busy || uncertain || !draft.trim()">发送给{{ names[ticket.target] }}</button>
        <button type="button" :disabled="busy || uncertain" @click="act('END')">结束接待</button>
      </form>
      <button v-if="state === 'QUEUING'" :disabled="busy || uncertain" @click="act('CANCEL')">取消排队</button>
      <button v-if="state === 'COMPLETED'" :disabled="busy || uncertain" @click="act('RESUME')">继续 AI 对话</button>
    </div>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, nextTick, watch } from 'vue'
import http from '@/api/http'
import { verifiedEntry } from './serviceAction'
import { entryVisible as vEntryVisible } from './entryVisible'

const props = defineProps({ conversation: { type: Number, required: true } })
const emit = defineEmits(['change', 'start'])
const base = props.conversation ? '/user/agent/conversations/' + props.conversation : '/user/agent'
const names = { SUPPORT: '平台客服', PHARMACIST: '药师', CLINICIAN: '医师' }
const states = { QUEUING: '排队中', HUMAN_SERVING: '已接入', COMPLETED: '已结束', CANCELLED: '已取消', TIMEOUT: '排队超时' }
const status = { PENDING_PROCESSING: '待处理', PREPARING: '备货中', DELIVERING: '配送中', COMPLETED: '已完成',
  CANCELLED: '已取消', REFUNDED: '已退款', INVENTORY_RESERVING: '库存确认中', INVENTORY_EXCEPTION: '库存异常' }
const delivery = { WAITING_ACCEPT: '待骑手接单', WAITING_PICKUP: '待取货', DELIVERING: '配送中', COMPLETED: '已送达', EXCEPTION: '配送异常' }
const data = ref({})
const panel = ref('')
const busy = ref(false)
const error = ref('')
const uncertain = ref(false)
const choices = ref([])
const order = ref(null)
const target = ref('')
const share = ref(false)
const summary = ref('')
const draft = ref('')
const log = ref(null)
const ticket = computed(() => data.value.ticket)
const state = computed(() => ticket.value?.state)
const active = computed(() => ['QUEUING', 'HUMAN_SERVING', 'COMPLETED'].includes(state.value))
const visible = computed(() => data.value.orderRead || data.value.directory || data.value.channels?.length || ticket.value || error.value)
let timer, pending, disposed = false, reads = 0, selection = 0
function available(role) {
  return role !== 'CLINICIAN' && data.value.channels?.includes(role)
}
function link(role) {
  return verifiedEntry(data.value.links?.[role])
}
function reset() {
  selection++
  panel.value = target.value = summary.value = ''
  share.value = false
  choices.value = []
  order.value = null
  if (!uncertain.value) error.value = ''
}
function toggle(key) {
  const open = panel.value !== key
  reset()
  if (open) panel.value = key
}
function choose(role) {
  if (busy.value || !available(role)) return
  reset()
  if (active.value) { panel.value = 'ticket'; return }
  target.value = role
  panel.value = 'confirm'
}
async function orders() {
  reset()
  panel.value = 'orders'
  const seq = selection
  try {
    const result = await http.get(base + '/orders')
    if (seq === selection) choices.value = result.data
  } catch {
    if (seq === selection) error.value = '查询失败，请到我的订单查看。'
  }
}
async function selectOrder(value) {
  order.value = null
  error.value = ''
  const seq = ++selection
  if (!value) return
  try {
    const result = await http.get(base + '/orders', { params: { orderId: value } })
    if (seq !== selection) return
    if (String(result.data?.[0]?.id) !== value) throw new Error()
    order.value = result.data[0]
  } catch {
    if (seq === selection) error.value = '所选订单已失效或服务不可用，请查看全部订单。'
  }
}
defineExpose({ choose, orders })
function apply(value) {
  const before = state.value
  const oldId = ticket.value?.id
  data.value = value
  if (disposed) return
  if (oldId !== ticket.value?.id || state.value !== 'HUMAN_SERVING') draft.value = ''
  if (before !== state.value) {
    reset()
    if (active.value || (before && state.value !== 'AI_SERVING')) panel.value = 'ticket'
  }
  emit('change', value)
}
function matched(cmd) {
  return cmd.action === 'SUBMIT' ? ticket.value?.requestId === cmd.requestId
    : cmd.action === 'MESSAGE' ? ticket.value?.messages?.some(m => m.actor === 'USER' && m.requestId === cmd.requestId)
      : state.value === { CANCEL: 'CANCELLED', END: 'COMPLETED', RESUME: 'AI_SERVING' }[cmd.action]
}
async function refresh() {
  if (busy.value || disposed) return
  const seq = ++reads
  try {
    const result = await http.get(base + '/reception')
    if (disposed || seq !== reads) return
    apply(result.data)
    if (uncertain.value) {
      uncertain.value = false
      if (!pending || matched(pending)) {
        if (pending?.action === 'MESSAGE') draft.value = ''
        pending = null
        error.value = ''
      } else {
        error.value = '已重新查单，未找到本次回执，请核对状态后重试。'
      }
    }
  } catch {
    if (disposed || seq !== reads) return
    uncertain.value = true
    error.value = '暂时无法核实接待状态，请重新查询。'
  }
}
function submit() {
  act('SUBMIT', share.value ? summary.value.trim() : '', { confirmed: true, share: share.value, target: target.value,
    purpose: target.value === 'SUPPORT' ? 'TRADE_HELP' : 'MEDICATION_HELP' })
}
async function act(action, text = '', extra = {}) {
  if (busy.value || uncertain.value || disposed) return
  const payload = { action, text, ticketId: action === 'SUBMIT' ? null : ticket.value?.id, ...extra }
  const fingerprint = JSON.stringify(payload)
  if (pending?.fingerprint !== fingerprint) {
    const requestId = Array.from(crypto.getRandomValues(new Uint32Array(4)), n => n.toString(16).padStart(8, '0')).join('')
    pending = { fingerprint, action, requestId }
  }
  reads++
  busy.value = true
  error.value = ''
  try {
    const result = await http.post(base + '/reception', { ...payload, requestId: pending.requestId })
    apply(result.data)
    if (action === 'MESSAGE') draft.value = ''
    pending = null
  } catch (e) {
    if (e.status === 400) {
      pending = null
      error.value = e.message
    } else {
      uncertain.value = true
      error.value = '回执待确认，正在查单。'
    }
  } finally {
    busy.value = false
    if (uncertain.value || error.value) await refresh()
  }
}
watch(() => [panel.value, ticket.value?.messages?.at(-1)?.id], () => nextTick(() => {
  if (log.value) log.value.scrollTop = log.value.scrollHeight
}))
onMounted(() => {
  refresh()
  timer = setInterval(() => { if (active.value || uncertain.value) refresh() }, 4500)
})
onBeforeUnmount(() => { disposed = true; selection++; clearInterval(timer) })
</script>

<style scoped>
.reception { flex: 0 1 auto; max-height: 55%; overflow-y: auto; padding: 6px 14px; font-size: 13px; line-height: 1.55; color: #36564b; background: #fff; border-bottom: 1px solid #daeae4; overflow-wrap: anywhere; }
.tools { display: flex; align-items: center; flex-wrap: wrap; gap: 7px; }
.tools + .tools { margin-top: 6px; }
p { margin: 6px 0; }
button, a { display: inline-block; border: 1px solid #bfdfd3; padding: 5px 10px; color: #10694e; border-radius: 8px; background: #f5fcf9; font: inherit; cursor: pointer; text-decoration: none; }
button:hover, a:hover { background: #e1f4ec; }
button.primary { color: white; background: #127757; margin-right: 6px; }
button:disabled { opacity: .55; cursor: default; }
textarea, select { width: 100%; margin: 6px 0; padding: 7px; border-radius: 8px; font: inherit; color: inherit; border: 1px solid #bddccf; }
.log { max-height: 135px; overflow-y: auto; padding: 3px 12px; background: #eff8f4; border-radius: 10px; }
[role=alert] { color: #993e22; }
</style>
