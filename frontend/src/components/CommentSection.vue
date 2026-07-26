<template>
  <div class="comment-section">
    <h3 class="comment-count">评论 ({{ comments.length }})</h3>
    <div class="comment-input-area" v-if="auth.isLoggedIn">
      <div class="input-row">
        <UserAvatar :username="auth.user?.username || '?'" :src="auth.user?.avatarUrl" :size="36" />
        <textarea v-model="newComment" class="input-text" rows="2" placeholder="写下你的评论..."></textarea>
      </div>
      <button class="btn-primary" style="height:36px;padding:0 16px;font-size:14px;align-self:flex-end;" :disabled="sending" @click="submitComment">
        发表评论
      </button>
    </div>
    <div v-else class="comment-login-hint">
      <router-link to="/login" class="btn-text">登录</router-link> 后参与评论
    </div>

    <div v-if="comments.length" class="comments-list">
      <CommentItem v-for="c in comments" :key="c.id" :comment="c" :depth="0"
                   :currentUserId="auth.user?.id || null"
                   @delete="handleDelete" @replied="loadComments" />
    </div>
    <div v-else class="comment-empty">
      <p class="text-muted" style="text-align:center;padding:var(--space-xl);">暂无评论，来说两句吧</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { commentApi } from '@/api/comment'
import { useAuthStore } from '@/stores/auth'
import CommentItem from './CommentItem.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const props = defineProps<{ postId: number; authorId?: number }>()
const auth = useAuthStore()
const comments = ref<any[]>([])
const newComment = ref('')
const sending = ref(false)

async function loadComments() { const res = await commentApi.list(props.postId); comments.value = res.data.data }
async function submitComment() {
  if (!newComment.value.trim()) return
  sending.value = true
  try { await commentApi.create(props.postId, { content: newComment.value }); newComment.value = ''; await loadComments() }
  catch { alert('评论失败') }
  finally { sending.value = false }
}
async function handleDelete(commentId: number) {
  try { await commentApi.delete(commentId); await loadComments() } catch { alert('删除失败') }
}
onMounted(loadComments)
</script>

<style scoped>
.comment-section { }
.comment-count { font-size: var(--text-title-sm); margin-bottom: var(--space-lg); color: var(--ink); }
.comment-input-area { display: flex; flex-direction: column; gap: var(--space-sm); margin-bottom: var(--space-xl); }
.input-row { display: flex; gap: var(--space-sm); align-items: flex-start; }
.input-row .input-text { flex: 1; }
.comment-login-hint { margin-bottom: var(--space-xl); padding: var(--space-md); background: var(--surface-soft); border-radius: var(--radius-sm); text-align: center; font-size: 13px; color: var(--muted); }
.comment-empty { }
.comments-list { }
</style>
