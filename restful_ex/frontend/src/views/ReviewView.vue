<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import api, { getUser, isReviewer } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";

const router = useRouter();
const me = getUser();
const images = ref([]);
const loading = ref(false);
const rejectReason = ref("");
const rejectingId = ref(null);

const loadPending = async () => {
  if (!isReviewer()) {
    router.push("/home");
    return;
  }
  loading.value = true;
  try {
    const resp = await api.get("/review/pending", { params: { page: 1, pageSize: 50 } });
    images.value = resp.data.records || [];
  } finally {
    loading.value = false;
  }
};

const approve = async (imageId) => {
  await api.post(`/review/${imageId}/approve`);
  images.value = images.value.filter((img) => img.id !== imageId);
};

const openReject = (imageId) => {
  rejectingId.value = imageId;
  rejectReason.value = "";
};

const confirmReject = async () => {
  if (!rejectReason.value.trim()) return;
  await api.post(`/review/${rejectingId.value}/reject`, { reason: rejectReason.value.trim() });
  images.value = images.value.filter((img) => img.id !== rejectingId.value);
  rejectingId.value = null;
};

onMounted(loadPending);
</script>

<template>
  <div class="page-content">
    <h2 class="text-heading-xl" style="margin-bottom: var(--space-xl);">图片审核</h2>
    <p class="text-body-sm text-mute" style="margin-bottom: var(--space-lg);">待审核: {{ images.length }} 张</p>

    <div class="image-grid">
      <article v-for="img in images" :key="img.id" class="pin-card">
        <img :src="resolveImageUrl(img)" :alt="img.title" loading="lazy" />
        <div class="pin-card-body">
          <h4>{{ img.title }}</h4>
          <p>{{ img.description || "暂无描述" }}</p>
          <div class="card-actions" style="justify-content: space-between;">
            <button class="btn btn-primary" @click="approve(img.id)">通过</button>
            <button class="btn btn-secondary" @click="openReject(img.id)">拒绝</button>
          </div>
        </div>
      </article>
    </div>

    <p v-if="!images.length && !loading" class="empty-text">暂无待审核图片</p>

    <!-- Reject modal -->
    <div v-if="rejectingId" class="modal-scrim" @click.self="rejectingId = null">
      <div class="modal-card">
        <h3 class="text-heading-lg" style="margin-bottom: var(--space-lg);">拒绝理由</h3>
        <textarea v-model="rejectReason" class="input-text" placeholder="请输入拒绝理由..."
          style="height: 100px; resize: vertical; margin-bottom: var(--space-md);"></textarea>
        <div class="card-actions" style="justify-content: flex-end; gap: var(--space-sm);">
          <button class="btn btn-secondary" @click="rejectingId = null">取消</button>
          <button class="btn btn-primary" @click="confirmReject">确认拒绝</button>
        </div>
      </div>
    </div>
  </div>
</template>
