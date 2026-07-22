<script setup>
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { nextTick } from "vue";
import { fetchFavoriteImages, getUser, markDownload, removeFavorite } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";
import { useAnimations } from "../composables/useAnimations";
import PinCard from "../components/PinCard.vue";
import MasonryGrid from "../components/MasonryGrid.vue";
import SkeletonGrid from "../components/SkeletonGrid.vue";
import ImagePreviewModal from "../components/ImagePreviewModal.vue";

const router = useRouter();
const me = getUser();
const { staggerCards } = useAnimations();
const images = ref([]);
const previewVisible = ref(false);
const previewIndex = ref(0);

const loading = ref(false);
const loadFavorites = async () => {
  if (!me?.userId) return router.push("/login");
  loading.value = true;
  try {
    const resp = await fetchFavoriteImages(me.userId);
    images.value = (resp.data || []).map((item) => ({ ...item, favorited: true }));
  } finally {
    loading.value = false;
  }
};

const cancelFavorite = async (img) => {
  if (!me?.userId) return;
  await removeFavorite(me.userId, img.id);
  images.value = images.value.filter((item) => item.id !== img.id);
  if (previewIndex.value >= images.value.length) {
    previewIndex.value = Math.max(0, images.value.length - 1);
  }
};

const openPreview = (id) => {
  const idx = images.value.findIndex((img) => img.id === id);
  if (idx >= 0) {
    previewIndex.value = idx;
    previewVisible.value = true;
  }
};

const closePreview = () => { previewVisible.value = false; };
const prevImage = () => { previewIndex.value = (previewIndex.value - 1 + images.value.length) % images.value.length; };
const nextImage = () => { previewIndex.value = (previewIndex.value + 1) % images.value.length; };

const downloadCurrent = async (modalImage) => {
  if (!modalImage) return;
  await markDownload(modalImage.id);
  modalImage.downloadCount = (modalImage.downloadCount || 0) + 1;
  const a = document.createElement("a");
  a.href = resolveImageUrl(modalImage);
  a.download = `${modalImage.title || "image"}.jpg`;
  a.click();
};

onMounted(async () => {
  await loadFavorites();
  await nextTick();
  staggerCards(".masonry-col .pin-card");
});
</script>

<template>
  <div class="page-content">
    <div class="section-header" style="padding-top: var(--space-xl);">
      <h2 class="text-heading-xl">我的收藏</h2>
    </div>

    <SkeletonGrid v-if="loading && !images.length" :count="4" />
    <div v-else-if="images.length">
      <MasonryGrid :items="images">
        <template #card="{ image: img }">
          <PinCard
            :image="img"
            @favorite="cancelFavorite"
            @preview="openPreview"
            @detail="(id) => router.push('/image/' + id)"
          />
        </template>
      </MasonryGrid>
    </div>
    <p v-else class="empty-text">暂无收藏，去探索吧！</p>

    <ImagePreviewModal
      :visible="previewVisible"
      :images="images"
      :currentIndex="previewIndex"
      @close="closePreview"
      @prev="prevImage"
      @next="nextImage"
      @favorite="cancelFavorite"
      @download="downloadCurrent"
    />
  </div>
</template>
