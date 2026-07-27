<template>
  <div :class="['bubble', msg.isMine ? 'bubble-mine' : 'bubble-other']">
    <UserAvatar v-if="!msg.isMine" :username="msg.fromUsername" :src="msg.fromAvatarUrl" :size="28" />
    <div :class="['bubble-content', msg.isMine ? 'bubble-content-mine' : 'bubble-content-other']">
      <span v-if="!msg.isMine" class="bubble-name">{{ msg.fromUsername }}</span>
      <p class="bubble-text">{{ msg.content }}</p>
      <span class="bubble-time">{{ formatTime(msg.createdAt) }}</span>
    </div>
    <UserAvatar v-if="msg.isMine" :username="msg.fromUsername" :src="msg.fromAvatarUrl" :size="28" />
  </div>
</template>

<script setup lang="ts">
import UserAvatar from '@/components/UserAvatar.vue'
defineProps<{ msg: any }>()
function formatTime(d: string) {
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
.bubble { display: flex; gap: 8px; align-items: flex-start; margin-bottom: var(--space-md); }
.bubble-mine { flex-direction: row-reverse; }
.bubble-content { max-width: 60%; }
.bubble-content-mine { text-align: right; }
.bubble-content-other { text-align: left; }
.bubble-name { font-size: 12px; color: var(--muted); display: block; margin-bottom: 2px; }
.bubble-text { display: inline-block; padding: 10px 14px; border-radius: var(--radius-md); font-size: var(--text-body); line-height: 1.5; white-space: pre-wrap; word-break: break-word; }
.bubble-content-mine .bubble-text { background: #2563eb; color: #fff; border-bottom-right-radius: 4px; }
.bubble-content-other .bubble-text { background: var(--surface-soft); color: var(--body); border: 1px solid var(--hairline); border-bottom-left-radius: 4px; }
.bubble-time { font-size: 11px; color: var(--muted); display: block; margin-top: 2px; }
</style>
