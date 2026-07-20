<template>
  <div class="comment-item" :style="{ marginLeft: depth > 0 ? '32px' : '0' }">
    <div class="comment-header">
      <span class="comment-user">{{ comment.username }}</span>
      <span class="comment-time">{{ timeAgo }}</span>
    </div>
    <p class="comment-content">{{ comment.content }}</p>
    <div class="comment-actions">
      <el-button link size="small" @click="replying = !replying">回复</el-button>
      <el-button v-if="canDelete" link size="small" type="danger" @click="$emit('delete', comment.id)">删除</el-button>
    </div>
    <div v-if="replying" class="reply-box">
      <el-input v-model="replyContent" placeholder="写下回复..." size="small" />
      <el-button size="small" type="primary" :loading="sending" @click="submitReply">发送</el-button>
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

const canDelete = computed(() =>
  props.currentUserId && props.comment.userId === props.currentUserId
)

const timeAgo = computed(() => {
  return new Date(props.comment.createdAt).toLocaleDateString('zh-CN')
})

async function submitReply() {
  if (!replyContent.value.trim()) return
  sending.value = true
  try {
    await commentApi.create(props.comment.postId, {
      parentId: props.comment.id,
      content: replyContent.value,
    })
    replyContent.value = ''
    replying.value = false
    emit('replied')
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.comment-item { margin-bottom: 12px; }
.comment-header { display: flex; gap: 8px; align-items: center; margin-bottom: 4px; }
.comment-user { font-weight: 600; font-size: 13px; }
.comment-time { font-size: 12px; color: #999; }
.comment-content { font-size: 14px; color: #333; }
.comment-actions { margin-top: 4px; }
.reply-box { display: flex; gap: 8px; margin-top: 8px; }
</style>
