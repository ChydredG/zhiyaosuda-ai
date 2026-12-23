import http from '@/api/http'

// 仅记录真实进入视口的可用入口，重绘不重复报送。不参与权限和接单判断。
const observed = new WeakMap()
function observe(el, binding) {
  const role = binding.value
  if (role === observed.get(el)?.role) return
  observed.get(el)?.observer.disconnect()
  observed.delete(el)
  if (!['SUPPORT', 'PHARMACIST', 'CLINICIAN'].includes(role) || typeof IntersectionObserver === 'undefined') return
  const observer = new IntersectionObserver(entries => {
    if (observed.get(el)?.observer !== observer || !entries.some(e => e.isIntersecting)) return
    observer.disconnect()
    http.post('/user/agent/reception/display', { target: role }).catch(() => {})
  })
  observed.set(el, { role, observer })
  observer.observe(el)
}

export const entryVisible = {
  mounted: observe,
  updated: observe,
  unmounted(el) {
    observed.get(el)?.observer.disconnect()
    observed.delete(el)
  }
}
