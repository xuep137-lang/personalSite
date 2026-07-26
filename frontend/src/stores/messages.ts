import { defineStore } from 'pinia'
import { ref } from 'vue'
import { messageApi } from '@/api/messages'

export const useMessageStore = defineStore('messages', () => {
  const conversations = ref<any[]>([])
  const currentMessages = ref<any[]>([])
  const unreadTotal = ref(0)
  const activeConversationId = ref<number | null>(null)

  async function loadConversations() {
    const res = await messageApi.conversations()
    conversations.value = res.data.data
    unreadTotal.value = conversations.value.reduce((s: number, c: any) => s + c.unreadCount, 0)
  }

  async function loadMessages(convId: number, page = 1) {
    activeConversationId.value = convId
    const res = await messageApi.messages(convId, page)
    currentMessages.value = res.data.data.records.reverse()
  }

  async function sendMessage(toUserId: number, content: string) {
    const res = await messageApi.send({ toUserId, content })
    currentMessages.value.push(res.data.data)
    return res.data.data
  }

  function handleWebSocketMessage(msg: any) {
    if (msg.type === 'new_message') {
      loadConversations()
      if (activeConversationId.value === msg.conversationId) {
        loadMessages(msg.conversationId)
      }
    }
  }

  async function markRead(convId: number) {
    await messageApi.markRead(convId)
    loadConversations()
  }

  return { conversations, currentMessages, unreadTotal, activeConversationId,
    loadConversations, loadMessages, sendMessage, handleWebSocketMessage, markRead }
})
