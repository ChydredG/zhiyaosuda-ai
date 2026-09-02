import { ref } from 'vue'

export default {
  name: 'AgentView',
  setup() {
    const message = ref('')
    return { message }
  }
}
