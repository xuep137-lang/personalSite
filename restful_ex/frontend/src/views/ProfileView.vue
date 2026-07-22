<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import api, { fetchMyImages, getUser, uploadMyImageFile } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";

const router = useRouter();
const me = getUser();
const myImages = ref([]);
const form = ref({ title: "", description: "", tags: [] });
const tagInput = ref("");
const selectedFile = ref(null);
const errorMessage = ref("");
const aiLoading = ref(false);

const loadMyImages = async () => {
  if (!me?.userId) return;
  const resp = await fetchMyImages(me.userId);
  myImages.value = resp.data || [];
};

const submitUpload = async () => {
  if (!me?.userId) return;
  if (!selectedFile.value) {
    errorMessage.value = "Please select an image file";
    return;
  }
  errorMessage.value = "";
  const payload = new FormData();
  payload.append("file", selectedFile.value);
  payload.append("title", form.value.title);
  payload.append("description", form.value.description);
  payload.append("tags", form.value.tags.join(","));
  await uploadMyImageFile(me.userId, payload);
  form.value = { title: "", description: "", tags: [] };
  tagInput.value = "";
  selectedFile.value = null;
  await loadMyImages();
};

const onFileChange = (event) => {
  selectedFile.value = event.target.files?.[0] || null;
};

const addTag = () => {
  const value = tagInput.value.trim();
  if (!value || form.value.tags.includes(value)) return;
  form.value.tags.push(value);
  tagInput.value = "";
};

const removeTag = (tag) => {
  form.value.tags = form.value.tags.filter((item) => item !== tag);
};

const autoTag = async () => {
  if (!selectedFile.value) return;
  aiLoading.value = true;
  try {
    const formData = new FormData();
    formData.append("file", selectedFile.value);
    const resp = await api.post("/images/auto-tag", formData, {
      headers: { "Content-Type": "multipart/form-data" }
    });
    const tags = resp.data.tags || [];
    for (const tag of tags) {
      if (!form.value.tags.includes(tag)) {
        form.value.tags.push(tag);
      }
    }
  } catch (e) {
    // silently ignore AI failures
  } finally {
    aiLoading.value = false;
  }
};

onMounted(async () => {
  if (!me?.userId) {
    router.push("/login");
    return;
  }
  await loadMyImages();
});
</script>

<template>
  <div class="page-content">
    <h2 class="text-heading-xl" style="margin-bottom: var(--space-lg);">
      {{ me?.nickname || me?.username }} 的个人主页
    </h2>

    <!-- Upload Form -->
    <section class="form-panel">
      <h3 class="text-heading-lg">上传图片</h3>
      <input v-model="form.title" class="input-text" placeholder="标题" />
      <input v-model="form.description" class="input-text" placeholder="描述" />
      <input type="file" accept="image/*" class="input-file" style="margin-bottom: var(--space-md);" @change="onFileChange" />
      <button type="button" class="btn btn-secondary" :disabled="!selectedFile || aiLoading" @click="autoTag" style="margin-bottom: var(--space-md);">
        {{ aiLoading ? 'AI识别中...' : '🤖 AI 识别标签' }}
      </button>

      <div class="form-row">
        <input
          v-model="tagInput"
          class="input-text"
          placeholder="添加标签..."
          @keyup.enter="addTag"
        />
        <button type="button" class="btn btn-secondary" @click="addTag">添加</button>
      </div>

      <div v-if="form.tags.length" class="card-actions" style="margin-bottom: var(--space-md);">
        <span
          v-for="tag in form.tags"
          :key="tag"
          class="tag-chip removable"
          @click="removeTag(tag)"
        >
          {{ tag }} &times;
        </span>
      </div>

      <button class="btn btn-primary" @click="submitUpload">提交</button>
      <p v-if="errorMessage" class="text-error text-body-sm" style="margin-top: var(--space-sm);">{{ errorMessage }}</p>
    </section>

    <!-- My Uploaded Images -->
    <section>
      <h3 class="text-heading-lg" style="margin-bottom: var(--space-lg);">我的上传</h3>
      <div v-if="myImages.length" class="image-grid">
        <article v-for="img in myImages" :key="img.id" class="pin-card">
          <img :src="resolveImageUrl(img)" :alt="img.title" loading="lazy" />
          <div class="pin-card-body">
            <h4>{{ img.title }}</h4>
            <p>{{ img.description || "暂无描述" }}</p>
            <div v-if="(img.tags || []).length" class="card-actions" style="margin-top: 4px;">
              <span v-for="tag in (img.tags || [])" :key="tag.id || tag.name" class="tag-chip">{{ tag.name }}</span>
            </div>
            <p class="text-caption-sm text-mute" style="margin-top: 6px;">
              下载: {{ img.downloadCount || 0 }}
            </p>
            <p class="text-caption-sm" style="margin-top: 4px;"
              :style="{ color: img.imageStatus === 'APPROVED' ? 'var(--color-success-deep)' : img.imageStatus === 'REJECTED' ? 'var(--color-error)' : '#b8860b' }">
              {{ img.imageStatus === 'APPROVED' ? '✅ 已通过' : img.imageStatus === 'REJECTED' ? '❌ 已拒绝' : '⏳ 审核中' }}
              <span v-if="img.imageStatus === 'REJECTED' && img.reviewReason" style="cursor: help;" :title="img.reviewReason">💬</span>
            </p>
          </div>
        </article>
      </div>
      <p v-else class="empty-text">暂无上传</p>
    </section>
  </div>
</template>
