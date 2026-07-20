<template>
  <div class="comment-section">
    <h3>评论 ({{ comments.length }})</h3>
    <div class="comment-input">
      <el-input v-model="newComment" type="textarea" :rows="3" placeholder="写下你的评论..." />
      <el-button type="primary" :loading="sending" :disabled="!auth.isLoggedIn" @click="submitComment">
        {{ auth.isLoggedIn ? '发表评论' : '请先登录' }}
      </el-button>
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
import { ElMessage } from 'element-plus'
import CommentItem from './CommentItem.vue'

const props = defineProps<{ postId: number }>()
const auth = useAuthStore()
const comments = ref<any[]>([])
const newComment = ref('')
const sending = ref(false)

async function loadComments() {
  const res = await commentApi.list(props.postId)
  comments.value = res.data.data
}

async function submitComment() {
  if (!newComment.value.trim()) return
  sending.value = true
  try {
    await commentApi.create(props.postId, { content: newComment.value })
    newComment.value = ''
    ElMessage.success('评论成功')
    await loadComments()
  } catch {
    ElMessage.error('评论失败')
  } finally {
    sending.value = false
  }
}

async function handleDelete(commentId: number) {
  try {
    await commentApi.delete(commentId)
    ElMessage.success('已删除')
    await loadComments()
  } catch {
    ElMessage.error('删除失败')
  }
}

onMounted(loadComments)
</script>

<style scoped>
.comment-section { margin-top: 32px; }
.comment-input { display: flex; flex-direction: column; gap: 8px; margin: 16px 0; align-items: flex-end; }
.comments-list { margin-top: 24px; }
</style>
