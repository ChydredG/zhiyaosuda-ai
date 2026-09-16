export const demoOrders = [
  {
    id: 10001,
    orderNo: 'ZY202609150001',
    status: 'WAITING_PICKUP',
    storeName: '智药速达南山店',
    storeAddress: '深圳市南山区科技园科苑路 15 号',
    consignee: '陈女士',
    phone: '13800138000',
    address: '深圳市南山区粤海街道科兴科学园 B 栋 8 楼',
    distance: '3.2 km',
    deliveryFee: 8,
    expectedTime: '今天 14:30 前',
    remark: '到达后请先电话联系，不要放门口。',
    items: [{ name: '布洛芬缓释胶囊', specification: '0.3g×20粒', quantity: 1 }]
  },
  {
    id: 10002,
    orderNo: 'ZY202609150002',
    status: 'DELIVERING',
    storeName: '智药速达福田店',
    storeAddress: '深圳市福田区深南大道 2008 号',
    consignee: '李先生',
    phone: '13900139000',
    address: '深圳市福田区福田街道中心四路 1 号',
    distance: '1.8 km',
    deliveryFee: 7,
    expectedTime: '今天 14:10 前',
    remark: '',
    items: [{ name: '复方氨酚烷胺片', specification: '12片/盒', quantity: 1 }]
  },
  {
    id: 10003,
    orderNo: 'ZY202609140086',
    status: 'COMPLETED',
    storeName: '智药速达南山店',
    storeAddress: '深圳市南山区科技园科苑路 15 号',
    consignee: '王先生',
    phone: '13700137000',
    address: '深圳市南山区海德三道 15 号',
    distance: '4.5 km',
    deliveryFee: 10,
    expectedTime: '昨天 19:20',
    remark: '',
    items: [{ name: '蒙脱石散', specification: '3g×10袋', quantity: 2 }]
  }
]

export function readDemoOrders() {
  return JSON.parse(localStorage.getItem('medicine_rider_demo_orders') || JSON.stringify(demoOrders))
}

export function saveDemoOrders(orders) {
  localStorage.setItem('medicine_rider_demo_orders', JSON.stringify(orders))
}
