<template>
  <section class="desk">
    <div class="heading">
      <h2>{{ role || '人工服务' }}接待</h2>
      <span v-if="role">{{ desk.accepting ? '受理新申请' : '仅处理存量' }}</span>
      <button :disabled="busy" @click="refresh()">刷新队列</button>
    </div>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div v-if="role" class="columns">
      <aside>
        <h3>我的接待与待领取</h3>
        <p v-if="!desk.tickets.length">当前没有待处理的接待单</p>
        <button v-for="row in desk.tickets" :key="row.id" class="ticket" :class="{ chosen: selected?.id === row.id }"
          :disabled="busy || uncertain" @click="select(row)">
          <b>#{{ row.id }} · {{ row.state === 'QUEUING' ? '领取' : '接待中' }}</b>
          <small>{{ row.created }}</small>
        </button>
      </aside>
      <article>
        <template v-if="selected">
          <h3>接待单 #{{ selected.id }}</h3>
          <p v-if="selected.state === 'HUMAN_SERVING'">用户摘要 · {{ selected.summary || '未分享' }}</p>
          <div ref="log" class="log" role="log">
            <p v-for="m in selected.messages" :key="m.id" :class="{ mine: m.actor === 'ADMIN' }">
              <strong>{{ m.actor === 'USER' ? '用户' : role }}</strong>{{ m.body }}
            </p>
          </div>
          <form v-if="selected.state === 'HUMAN_SERVING'" @submit.prevent="operate(selected.id, 'MESSAGE', draft.trim())">
            <textarea v-model="draft" maxlength="500" rows="3" :disabled="busy || uncertain"
              placeholder="回复用户，请勿索取个人身份和支付信息"></textarea>
            <div class="heading">
              <button class="primary" :disabled="busy || uncertain || !draft.trim()">发送消息</button>
              <button type="button" :disabled="busy || uncertain" @click="operate(selected.id, 'END')">结束接待</button>
            </div>
          </form>
        </template>
        <p v-else>{{ note || '领取后可查看用户同意分享的摘要和本次接待消息。' }}</p>
      </article>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import http from '@/api/http'

const path = '/admin/agent/reception'
const desk = ref({})
const selected = ref(null)
const busy = ref(false)
const draft = ref('')
const error = ref('')
const note = ref('')
const log = ref(null)
const uncertain = ref(false)
const role = computed(() => ({ SUPPORT: '平台客服', PHARMACIST: '药师' })[desk.value.target])
let timer, epoch = 0, pending, disposed = false

function show(ticket) {
  const live = ticket?.state === 'HUMAN_SERVING'
  if (!live || selected.value?.id !== ticket.id) draft.value = ''
  selected.value = live ? ticket : null
  note.value = ticket?.state === 'TIMEOUT' ? '该申请已超时。' : live ? '' : '接待已结束或状态已变化。'
}

async function refresh(id = selected.value?.id) {
  if (busy.value || disposed) return
  const seq = ++epoch
  try {
    const result = await http.get(path)
    if (disposed || seq !== epoch) return
    desk.value = result.data
    if (id) {
      const active = desk.value.tickets.find(t => t.id === id && t.state === 'HUMAN_SERVING')
      const ticket = active && (await http.get(path + '/' + id)).data
      if (disposed || seq !== epoch) return
      show(ticket)
      if (pending && ticket?.messages?.some(m => m.actor === 'ADMIN' && m.requestId === pending.requestId)) {
        draft.value = ''
        pending = null
      }
    }
    if (uncertain.value) {
      uncertain.value = false
      error.value = pending && draft.value ? '已查单，请核对上方消息后再重试。' : ''
    }
  } catch (e) {
    if (disposed || seq !== epoch) return
    uncertain.value = true
    error.value = e.message || '暂时无法核验接待权限，请刷新。'
    if (e.status === 400 || e.status === 401 || e.status === 403) {
      desk.value = {}
      show(null)
      pending = null
    }
  }
}
function select(row) {
  if (row.state === 'QUEUING') return operate(row.id, 'CLAIM')
  error.value = ''
  return refresh(row.id)
}
async function operate(ticketId, action, text = '') {
  if (busy.value || uncertain.value || disposed) return
  ++epoch
  busy.value = true
  error.value = ''
  if (!pending || pending.ticketId !== ticketId || pending.action !== action || pending.text !== text) {
    const requestId = Array.from(crypto.getRandomValues(new Uint32Array(4)), n => n.toString(16).padStart(8, '0')).join('')
    pending = { ticketId, action, text, requestId }
  }
  try {
    const response = await http.post(path + '/' + ticketId, pending)
    if (disposed) return
    show(response.data)
    pending = null
    draft.value = ''
  } catch (e) {
    uncertain.value = e.status !== 400
    error.value = uncertain.value ? '未收到回执，正在重新查单。' : e.message
    if (!uncertain.value) pending = null
  } finally {
    busy.value = false
    await refresh(uncertain.value ? ticketId : selected.value?.id)
  }
}
watch(() => selected.value?.messages?.at(-1)?.id, () => nextTick(() => {
  if (log.value) log.value.scrollTop = log.value.scrollHeight
}))
onMounted(() => {
  refresh()
  timer = setInterval(() => { if (role.value) refresh() }, 4500)
})
onBeforeUnmount(() => { disposed = true; clearInterval(timer) })
</script>

<style scoped>
.desk { max-width: 1150px; margin: auto; color: #253f53; }
.heading { display: flex; align-items: center; gap: 14px; }
.heading button:last-child { margin-left: auto; }
.heading span { font-size: 13px; color: #257d69; }
.columns { display: grid; grid-template-columns: minmax(210px, 28%) minmax(0, 1fr); gap: 18px; }
aside, article { background: #fff; padding: 22px; border: 1px solid #e2e9ef; border-radius: 12px; }
aside { max-height: 72vh; overflow-y: auto; }
h3 { margin: 0 0 18px; font-size: 16px; }
p { font-size: 14px; color: #526776; overflow-wrap: anywhere; }
button, textarea { background: white; border: 1px solid #cddce5; border-radius: 8px; padding: 10px 14px; color: #27455d; font: inherit; font-size: 14px; }
button { cursor: pointer; }
button:hover, .chosen { background: #eaf4ff; border-color: #66a4d6; }
button:disabled { cursor: default; opacity: .6; }
.primary { background: #246ab7; color: white; }
.ticket { display: flex; flex-wrap: wrap; gap: 4px; align-items: center; justify-content: space-between; width: 100%; margin-bottom: 9px; }
textarea { width: 100%; margin: 16px 0; }
.log { overflow-y: auto; height: 37vh; padding: 12px 18px; background: #f5f8fb; border-radius: 10px; }
.log strong { display: block; margin-bottom: 4px; color: #304966; }
.mine { text-align: right; color: #146758; }
.error { color: #af3428; }
@media (max-width: 900px) { .columns { grid-template-columns: 1fr; } aside { max-height: 26vh; } }
</style>
