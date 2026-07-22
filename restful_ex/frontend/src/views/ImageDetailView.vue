<script setup>
import { onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import api, { getUser } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";
import MasonryGrid from "../components/MasonryGrid.vue";

const route = useRoute();
const router = useRouter();
const me = getUser();
const image = ref(null);
const comments = ref([]);
const related = ref([]);
const newComment = ref("");
const replyTo = ref(null);
const replyContent = ref("");

const loadImage = async () => {
  const resp = await api.get(`/images/${route.params.id}`);
  image.value = resp.data;
};

const loadComments = async () => {
  const resp = await api.get(`/images/${route.params.id}/comments`);
  comments.value = resp.data;
};

const loadRelated = async () => {
  const resp = await api.get(`/images/${route.params.id}/related`);
  related.value = resp.data;
};

const postComment = async () => {
  if (!newComment.value.trim()) return;
  await api.post(`/images/${route.params.id}/comment`, { content: newComment.value.trim() });
  newComment.value = "";
  await loadComments();
};

const postReply = async (parentId) => {
  if (!replyContent.value.trim()) return;
  await api.post(`/images/${route.params.id}/comment`, {
    content: replyContent.value.trim(),
    parentId
  });
  replyTo.value = null;
  replyContent.value = "";
  await loadComments();
};

const deleteComment = async (commentId) => {
  await api.delete(`/images/comment/${commentId}`);
  await loadComments();
};

const goDetail = (imageId) => {
  window.location.href = `/image/${imageId}`;
};

function formatTime(t) {
  if (!t) return "";
  return new Date(t).toLocaleString("zh-CN", { month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" });
}

onMounted(async () => {
  await Promise.all([loadImage(), loadComments(), loadRelated()]);
});
</script>

<template>
  <div class="page-content">
    <button class="btn btn-secondary" @click="router.back()" style="margin-bottom: var(--space-sm);">← 返回</button>
    <!-- Top section: image + comments -->
    <div class="detail-layout">
      <!-- Left: Image -->
      <div class="detail-image">
        <img v-if="image" :src="resolveImageUrl(image)" :alt="image.title" class="detail-image-main" />
        <h2 class="text-heading-xl" style="margin-top: var(--space-lg);">{{ image?.title }}</h2>
        <p class="text-body-md text-mute">{{ image?.description || "暂无描述" }}</p>
        <div v-if="image?.tags?.length" class="card-actions" style="margin-top: var(--space-sm);">
          <span v-for="tag in image.tags" :key="tag.id || tag.name" class="tag-chip">{{ tag.name }}</span>
        </div>
      </div>

      <!-- Right: Comments Panel -->
      <div class="detail-comments">
        <div class="detail-comments-header">
          <h3 class="text-heading-lg" style="margin: 0;">评论 {{ comments.length ? '(' + comments.length + ')' : '' }}</h3>
        </div>

        <!-- Comment input -->
        <div v-if="me" class="comment-input-wrap">
          <textarea v-model="newComment" placeholder="分享你的想法..."></textarea>
          <div class="comment-input-actions">
            <span class="text-caption-sm text-mute">{{ newComment.length }} / 500</span>
            <button class="btn btn-primary" style="font-size: 12px; padding: 6px 14px; height: 32px;" @click="postComment" :disabled="!newComment.trim()">发表</button>
          </div>
        </div>
        <p v-else class="comment-login-hint">登录后即可发表评论</p>

        <!-- Comment list -->
        <div class="detail-comments-list">
          <div v-if="!comments.length" class="comment-empty">暂无评论，来说点什么吧</div>

          <div v-for="c in comments" :key="c.commentId" class="comment-item">
            <!-- Parent comment -->
            <div class="comment-header">
              <div class="comment-avatar">{{ (c.nickname || c.username).charAt(0) }}</div>
              <span class="comment-username">{{ c.nickname || c.username }}</span>
              <span class="comment-time">{{ formatTime(c.createTime) }}</span>
            </div>
            <p class="comment-content">{{ c.content }}</p>
            <div class="comment-actions">
              <button v-if="me" class="comment-action-btn" @click="replyTo = (replyTo === c.commentId ? null : c.commentId)">回复</button>
              <button v-if="me && me.userId === c.userId" class="comment-action-btn" @click="deleteComment(c.commentId)">删除</button>
            </div>

            <!-- Reply input -->
            <div v-if="replyTo === c.commentId" class="comment-input-wrap" style="margin-top: var(--space-sm);">
              <textarea v-model="replyContent" placeholder="回复 {{ c.nickname || c.username }}..."></textarea>
              <div class="comment-input-actions">
                <button class="btn btn-tertiary" style="font-size: 12px; padding: 4px 10px; height: auto;" @click="replyTo = null">取消</button>
                <button class="btn btn-primary" style="font-size: 12px; padding: 6px 14px; height: 32px;" @click="postReply(c.commentId)" :disabled="!replyContent.trim()">回复</button>
              </div>
            </div>

            <!-- Nested replies -->
            <div v-if="c.replies && c.replies.length" class="comment-replies">
              <div v-for="r in c.replies" :key="r.commentId" class="comment-reply-item">
                <div class="comment-header">
                  <div class="comment-avatar">{{ (r.nickname || r.username).charAt(0) }}</div>
                  <span class="comment-username">{{ r.nickname || r.username }}</span>
                  <span class="comment-time">{{ formatTime(r.createTime) }}</span>
                </div>
                <p class="comment-content">{{ r.content }}</p>
                <div class="comment-actions">
                  <button v-if="me && me.userId === r.userId" class="comment-action-btn" @click="deleteComment(r.commentId)">删除</button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Bottom: Related images -->
    <section>
      <h2 class="text-heading-xl" style="margin-bottom: var(--space-xl);">相关推荐</h2>
      <MasonryGrid :items="related">
        <template #card="{ image: img }">
          <article class="pin-card" @click="goDetail(img.id)">
            <img :src="resolveImageUrl(img)" :alt="img.title" loading="lazy" />
            <div class="pin-card-body">
              <h4>{{ img.title }}</h4>
            </div>
          </article>
        </template>
      </MasonryGrid>
    </section>
  </div>
</template>
