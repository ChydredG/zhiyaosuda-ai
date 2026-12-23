const roles = new Map([
  ['SUPPORT', '平台客服'],
  ['PHARMACIST', '药师'],
  ['CLINICIAN', '医师']
])
const pages = new Map([
  ['CART', { label: '查看购物车', to: '/cart' }],
  ['ORDERS', { label: '查看我的订单', to: '/orders' }]
])

// 不复制后端对象。仅接受 Java 已审核的动作及对应的状态组合。
export function serviceAction(message) {
  const body = message?.structuredContent
  const action = body?.serviceAction
  if (action?.version !== 1 || message.role !== 'ASSISTANT' || body.riskLevel !== 'CAUTION' ||
      body.needHumanHandoff !== false || !Array.isArray(body.recommendations) || body.recommendations.length ||
      !Array.isArray(body.missingQuestions)) return null
  if (action.kind === 'CHOOSE' && message.safetyStatus === 'ASK' && body.missingQuestions.length === 1) {
    return { kind: 'CHOOSE', labels: [...roles.values()] }
  }
  if (action.kind === 'NAVIGATE' && action.target === 'ORDERS' && message.safetyStatus === 'ASK' &&
      body.missingQuestions.length === 1) return { kind: 'NAVIGATE', ...pages.get('ORDERS') }
  if (message.safetyStatus !== 'INFO' || body.missingQuestions.length) return null
  if (action.kind === 'NAVIGATE' && pages.has(action.target)) {
    return { kind: 'NAVIGATE', ...pages.get(action.target) }
  }
  if (action.kind !== 'CONTACT' || !roles.has(action.target)) return null
  const label = roles.get(action.target)
  if (action.available === false) return { kind: 'CONTACT', label }
  if (action.available !== true || typeof action.url !== 'string') return null
  const href = verifiedEntry(action.url)
  return href ? { kind: 'CONTACT', label, href } : null
}

export function verifiedEntry(value) {
  if (typeof value !== 'string') return null
  try {
    const url = new URL(value)
    if (url.protocol !== 'https:' || url.username || url.password || url.hash) return null
    return url.href
  } catch {
    return null
  }
}
