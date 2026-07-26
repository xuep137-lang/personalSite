<template>
  <div class="comment-item" :style="{ marginLeft: depth > 0 ? '24px' : '0' }">
    <div class="comment-body">
      <router-link :to="`/user/${comment.userId}`" class="comment-avatar-link">
        <UserAvatar :username="comment.username" :src="comment.avatarUrl" :size="depth === 0 ? 32 : 28" />
      </router-link>
      <div class="comment-main">
        <div class="comment-header">
          <router-link :to="`/user/${comment.userId}`" class="comment-user">{{ comment.username }}</router-link>
          <span class="comment-time">{{ formatDate(comment.createdAt) }}</span>
        </div>
        <p class="comment-content">{{ comment.content }}</p>
        <div class="comment-actions">
          <button v-if="auth.isLoggedIn" class="btn-text" style="font-size:12px;" @click="replying = !replying">
            回复
          </button>
          <button v-if="canDelete" class="btn-text" style="font-size:12px;color:var(--coral);" @click="$emit('delete', comment.id)">删除</button>
          <button v-if="hasReplies" class="btn-text" style="font-size:12px;" @click="collapsed = !collapsed">
            {{ collapsed ? `展开 ${comment.replies.length} 条回复` : '收起回复' }}
          </button>
        </div>

        <div v-if="replying" class="reply-box">
          <input v-model="replyContent" class="input-text" placeholder="写下回复..." style="height:34px;font-size:13px;" />
          <button class="btn-primary" style="height:34px;padding:0 12px;font-size:12px;" :disabled="sending" @click="submitReply">发送</button>
          <button class="btn-text" style="font-size:12px;" @click="replying = false">取消</button>
        </div>
      </div>
    </div>

    <div v-if="hasReplies && collapsed" class="collapsed-hint" @click="collapsed = false">
      展开 {{ comment.replies.length }} 条回复
    </div>

    <template v-if="hasReplies && !collapsed">
      <CommentItem v-for="reply in comment.replies" :key="reply.id" :comment="reply" :depth="depth + 1"
                   :currentUserId="currentUserId" @delete="$emit('delete', $event)" @replied="$emit('replied')" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { commentApi } from '@/api/comment'
import { useAuthStore } from '@/stores/auth'
import UserAvatar from '@/components/UserAvatar.vue'

const props = defineProps<{ comment: any; depth: number; currentUserId: number | null }>()
const emit = defineEmits<{ (e: 'delete', id: number): void; (e: 'replied'): void }>()

const auth = useAuthStore()
const replying = ref(false)
const replyContent = ref('')
const sending = ref(false)
const collapsed = ref(false)

const hasReplies = computed(() => props.comment.replies && props.comment.replies.length > 0)
const canDelete = computed(() => props.currentUserId && props.comment.userId === props.currentUserId)

function formatDate(d: any) { return new Date(d).toLocaleDateString('zh-CN') }

async function submitReply() {
  if (!replyContent.value.trim()) return
  sending.value = true
  try {
    await commentApi.create(props.comment.postId, { parentId: props.comment.id, content: replyContent.value })
    replyContent.value = ''; replying.value = false; collapsed.value = false
    emit('replied')
  } finally { sending.value = false }
}
</script>

<style scoped>
.comment-item { margin-bottom: var(--space-md); }
.comment-body { display: flex; gap: var(--space-sm); }
.comment-avatar-link { flex-shrink: 0; text-decoration: none; }
.comment-main { flex: 1; min-width: 0; }
.comment-header { display: flex; gap: 8px; align-items: center; margin-bottom: 2px; }
.comment-user { font-weight: 600; font-size: 13px; color: var(--ink); text-decoration: none; }
.comment-user:hover { color: var(--link); }
.comment-time { font-size: 11px; color: var(--muted); }
.comment-content { font-size: var(--text-body); color: var(--body); line-height: 1.6; white-space: pre-wrap; word-break: break-word; }
.comment-actions { margin-top: 4px; display: flex; gap: 8px; align-items: center; }
.reply-box { display: flex; gap: var(--space-sm); margin-top: var(--space-sm); align-items: center; }
.reply-box .input-text { flex: 1; }
.collapsed-hint { margin-top: 4px; margin-left: 44px; font-size: 12px; color: var(--link); cursor: pointer; padding: 4px 0; }
.collapsed-hint:hover { color: var(--link-active); }
</style>
