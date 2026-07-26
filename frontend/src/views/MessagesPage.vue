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
        <div v-if="store.conversations.length === 0" class="conv-empty">
          <p class="text-muted">暂无会话</p>
        </div>
      </div>
    </div>
    <div class="msg-chat">
      <div v-if="!store.activeConversationId" class="chat-empty">
        <p class="text-muted">选择一个会话开始聊天</p>
      </div>
      <template v-else>
        <div class="chat-messages" ref="chatRef">
          <MessageBubble v-for="m in store.currentMessages" :key="m.id" :msg="m" />
        </div>
        <div class="chat-input">
          <textarea v-model="inputText" class="input-text" rows="2" placeholder="输入消息... (Enter 发送, Shift+Enter 换行)"
                    @keydown.enter.exact.prevent="doSend"></textarea>
          <button class="btn-primary" style="height:44px;padding:0 20px;" @click="doSend">发送</button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'
import { useMessageStore } from '@/stores/messages'
import { useWebSocket } from '@/composables/useWebSocket'
import UserAvatar from '@/components/UserAvatar.vue'
import MessageBubble from '@/components/MessageBubble.vue'

useWebSocket()
const store = useMessageStore()
const inputText = ref('')
const chatRef = ref<HTMLElement>()

store.loadConversations()

async function selectConv(c: any) {
  await store.loadMessages(c.conversationId)
  store.markRead(c.conversationId)
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

async function doSend() {
  if (!inputText.value.trim() || !store.activeConversationId) return
  const conv = store.conversations.find(c => c.conversationId === store.activeConversationId)
  if (!conv) return
  await store.sendMessage(conv.otherUserId, inputText.value.trim())
  inputText.value = ''
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

watch(() => store.currentMessages.length, () => {
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
})

function formatTime(d: string | null) {
  if (!d) return ''
  return new Date(d).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.messages-page { display: flex; height: calc(100vh - 64px - 48px); max-width: 1000px; margin: 0 auto; }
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
.chat-empty { flex: 1; display: flex; align-items: center; justify-content: center; }
.chat-messages { flex: 1; overflow-y: auto; padding: var(--space-lg); }
.chat-input { display: flex; gap: var(--space-sm); padding: var(--space-md); border-top: 1px solid var(--hairline); align-items: flex-end; background: var(--canvas); }
.chat-input textarea { flex: 1; }
</style>
