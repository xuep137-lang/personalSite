<template>
  <div class="comment-item" :style="{ marginLeft: depth > 0 ? '32px' : '0' }">
    <div class="comment-header">
      <span class="comment-user">{{ comment.username }}</span>
      <span class="comment-time">{{ formatDate(comment.createdAt) }}</span>
    </div>
    <p class="comment-content">{{ comment.content }}</p>
    <div class="comment-actions">
      <button class="btn-text" @click="replying = !replying" style="font-size:13px;">回复</button>
      <button v-if="canDelete" class="btn-text" @click="$emit('delete', comment.id)" style="font-size:13px;color:var(--coral);">删除</button>
    </div>
    <div v-if="replying" class="reply-box">
      <input v-model="replyContent" class="input-text" placeholder="写下回复..." style="height:36px;" />
      <button class="btn-primary" style="height:36px;padding:0 12px;font-size:13px;" :disabled="sending" @click="submitReply">发送</button>
    </div>
    <CommentItem v-for="reply in comment.replies" :key="reply.id" :comment="reply" :depth="depth + 1"
                 :currentUserId="currentUserId" @delete="$emit('delete', $event)" @replied="$emit('replied')" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { commentApi } from '@/api/comment'
const props = defineProps<{ comment: any; depth: number; currentUserId: number | null }>()
const emit = defineEmits(['delete', 'replied'])
const replying = ref(false)
const replyContent = ref('')
const sending = ref(false)
const canDelete = computed(() => props.currentUserId && props.comment.userId === props.currentUserId)
function formatDate(d: any) { return new Date(d).toLocaleDateString('zh-CN') }
async function submitReply() {
  if (!replyContent.value.trim()) return
  sending.value = true
  try { await commentApi.create(props.comment.postId, { parentId: props.comment.id, content: replyContent.value }); replyContent.value = ''; replying.value = false; emit('replied') }
  finally { sending.value = false }
}
</script>

<style scoped>
.comment-item { margin-bottom: var(--space-md); }
.comment-header { display: flex; gap: 8px; align-items: center; margin-bottom: 4px; }
.comment-user { font-weight: var(--weight-title); font-size: 13px; color: var(--ink); }
.comment-time { font-size: 12px; color: var(--muted); }
.comment-content { font-size: var(--text-body); color: var(--body); line-height: var(--lh-body); }
.comment-actions { margin-top: 4px; }
.reply-box { display: flex; gap: var(--space-sm); margin-top: var(--space-sm); align-items: center; }
</style>
