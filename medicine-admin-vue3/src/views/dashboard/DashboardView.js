export default {
  name: 'DashboardView',
  setup() {
    const cards = [
      { label: '今日订单', value: '--' },
      { label: '在售药品', value: '--' },
      { label: '库存预警', value: '--' },
      { label: 'AI 会话', value: '--' }
    ]

    return { cards }
  }
}
