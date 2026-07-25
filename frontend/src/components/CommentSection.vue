<template>
  <div class="comment-section">
    <h3>评论 ({{ comments.length }})</h3>
    <div class="comment-input-area">
      <textarea v-model="newComment" class="input-text" rows="3" placeholder="写下你的评论..."></textarea>
      <button class="btn-primary" style="height:36px;padding:0 16px;font-size:14px;align-self:flex-end;" :disabled="sending||!auth.isLoggedIn" @click="submitComment">
        {{ auth.isLoggedIn ? '发表评论' : '请先登录' }}
      </button>
    </div>
    <div v-if="comments.length" class="comments-list">
      <CommentItem v-for="c in comments" :key="c.id" :comment="c" :depth="0"
                   :currentUserId="auth.user?.id || null"
                   @delete="handleDelete" @replied="loadComments" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { commentApi } from '@/api/comment'
import { useAuthStore } from '@/stores/auth'
import CommentItem from './CommentItem.vue'

const props = defineProps<{ postId: number }>()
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
.comment-section h3 { margin-bottom: var(--space-lg); }
.comment-input-area { display: flex; flex-direction: column; gap: var(--space-sm); margin-bottom: var(--space-xl); }
.comments-list { }
</style>
