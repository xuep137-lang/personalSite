<template>
  <div class="messages-page">
    <div class="msg-sidebar">
      <h3>私信</h3>
      <div class="conv-list">
        <div v-for="c in store.conversations" :key="c.conversationId"
             :class="['conv-item', { active: store.activeConversationId === c.conversationId }]"
             @click="selectConv(c)">
          <UserAvatar :username="c.otherUsername" :src="c.otherAvatarUrl" :size="40" />
          <div class="conv-info">
            <div class="conv-top">
              <span class="conv-name">{{ c.otherUsername }}</span>
              <span class="conv-time">{{ formatTime(c.lastMessageAt) }}</span>
            </div>
            <div class="conv-bottom">
              <span class="conv-last">{{ c.lastMessage }}</span>
              <span v-if="c.unreadCount > 0" class="conv-badge">{{ c.unreadCount > 99 ? '99+' : c.unreadCount }}</span>
            </div>
          </div>
        </div>
        <div v-if="store.conversations.length === 0 && !newChatTarget" class="conv-empty">
          <p class="text-muted">暂无会话</p>
        </div>
      </div>
    </div>
    <div class="msg-chat">
      <div v-if="!store.activeConversationId && !newChatTarget" class="chat-empty">
        <p class="text-muted">选择一个会话开始聊天</p>
      </div>
      <template v-else>
        <div class="chat-header" v-if="newChatTarget">
          <span>给 <strong>{{ newChatTarget.name }}</strong> 发消息</span>
        </div>
        <div class="chat-messages" ref="chatRef">
          <MessageBubble v-for="m in store.currentMessages" :key="m.id" :msg="m" />
        </div>
        <div class="chat-input">
          <textarea v-model="inputText" class="input-text" rows="2"
                    :placeholder="newChatTarget ? `给 ${newChatTarget.name} 发消息...` : '输入消息... (Enter 发送, Shift+Enter 换行)'"
                    @keydown.enter.exact.prevent="doSend"></textarea>
          <button class="btn-primary" style="height:44px;padding:0 20px;" @click="doSend">发送</button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, nextTick, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useMessageStore } from '@/stores/messages'
import { useWebSocket } from '@/composables/useWebSocket'
import UserAvatar from '@/components/UserAvatar.vue'
import MessageBubble from '@/components/MessageBubble.vue'

const route = useRoute()
useWebSocket()
const store = useMessageStore()
const inputText = ref('')
const chatRef = ref<HTMLElement>()
const newChatTarget = ref<{ id: number; name: string } | null>(null)

store.loadConversations()

onMounted(() => {
  const to = route.query.to as string
  const uid = route.query.uid as string
  if (to && uid) {
    // Check if conversation already exists
    const existing = store.conversations.find(c => c.otherUserId === Number(uid))
    if (existing) {
      selectConv(existing)
    } else {
      newChatTarget.value = { id: Number(uid), name: to }
    }
  }
})

async function selectConv(c: any) {
  newChatTarget.value = null
  await store.loadMessages(c.conversationId)
  store.markRead(c.conversationId)
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

async function doSend() {
  const text = inputText.value.trim()
  if (!text) return

  if (newChatTarget.value) {
    // First message — creates conversation
    await store.sendMessage(newChatTarget.value.id, text)
    await store.loadConversations()
    const conv = store.conversations.find(c => c.otherUserId === newChatTarget.value!.id)
    newChatTarget.value = null
    if (conv) {
      await store.loadMessages(conv.conversationId)
      store.activeConversationId = conv.conversationId
    }
  } else if (store.activeConversationId) {
    const conv = store.conversations.find(c => c.conversationId === store.activeConversationId)
    if (!conv) return
    await store.sendMessage(conv.otherUserId, text)
  } else return

  inputText.value = ''
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

watch(() => store.currentMessages.length, () => {
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
})

function formatTime(d: string | null) {
  if (!d) return ''
  const date = new Date(d)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const min = String(date.getMinutes()).padStart(2, '0')
  return `${y}/${m}/${day} ${h}:${min}`
}
</script>

<style scoped>
.messages-page { display: flex; height: calc(100vh - 64px - 48px); }
.msg-sidebar { width: 280px; border-right: 1px solid var(--hairline); display: flex; flex-direction: column; background: var(--canvas); }
.msg-sidebar h3 { padding: var(--space-lg); border-bottom: 1px solid var(--hairline); font-size: var(--text-title-sm); }
.conv-list { flex: 1; overflow-y: auto; }
.conv-item { display: flex; gap: var(--space-sm); padding: var(--space-md) var(--space-lg); cursor: pointer; border-bottom: 1px solid var(--hairline); transition: background 0.15s; }
.conv-item:hover, .conv-item.active { background: var(--surface-soft); }
.conv-info { flex: 1; min-width: 0; }
.conv-top { display: flex; justify-content: space-between; margin-bottom: 2px; }
.conv-name { font-weight: 600; font-size: 14px; color: var(--ink); }
.conv-time { font-size: 11px; color: var(--muted); }
.conv-bottom { display: flex; justify-content: space-between; align-items: center; }
.conv-last { font-size: 13px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 160px; }
.conv-badge { background: var(--coral); color: #fff; font-size: 11px; font-weight: 600; min-width: 18px; height: 18px; border-radius: 9px; display: flex; align-items: center; justify-content: center; padding: 0 5px; }
.conv-empty { padding: var(--space-xl); text-align: center; }

.msg-chat { flex: 1; display: flex; flex-direction: column; background: var(--surface-soft); }
.chat-header { padding: var(--space-md) var(--space-lg); background: var(--canvas); border-bottom: 1px solid var(--hairline); font-size: 14px; color: var(--body); }
.chat-empty { flex: 1; display: flex; align-items: center; justify-content: center; }
.chat-messages { flex: 1; overflow-y: auto; padding: var(--space-lg); }
.chat-input { display: flex; gap: var(--space-sm); padding: var(--space-md); border-top: 1px solid var(--hairline); align-items: flex-end; background: var(--canvas); }
.chat-input textarea { flex: 1; }
</style>
