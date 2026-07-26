import { onMounted, onUnmounted } from 'vue'
import { useMessageStore } from '@/stores/messages'

export function useWebSocket() {
  const store = useMessageStore()
  let ws: WebSocket | null = null
  let pingTimer: ReturnType<typeof setInterval> | null = null
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null
  let delay = 1000

  function connect() {
    const token = localStorage.getItem('accessToken')
    if (!token) return
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    ws = new WebSocket(`${protocol}//${window.location.host}/ws/messages?token=${token}`)

    ws.onopen = () => {
      delay = 1000
      pingTimer = setInterval(() => {
        if (ws?.readyState === WebSocket.OPEN) ws.send(JSON.stringify({ type: 'ping' }))
      }, 30000)
    }

    ws.onmessage = (e) => {
      try { store.handleWebSocketMessage(JSON.parse(e.data)) } catch {}
    }

    ws.onclose = () => {
      if (pingTimer) clearInterval(pingTimer)
      reconnectTimer = setTimeout(() => { delay = Math.min(delay * 1.5, 30000); connect() }, delay)
    }
  }

  function disconnect() {
    if (pingTimer) clearInterval(pingTimer)
    if (reconnectTimer) clearTimeout(reconnectTimer)
    ws?.close()
    ws = null
  }

  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') connect()
    else disconnect()
  })

  onMounted(() => connect())
  onUnmounted(() => disconnect())
}
