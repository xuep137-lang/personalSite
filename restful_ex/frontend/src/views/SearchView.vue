<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { nextTick } from "vue";
import { addFavorite, fetchImagePage, getUser, markDownload, removeFavorite } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";
import { useAnimations } from "../composables/useAnimations";
import PinCard from "../components/PinCard.vue";
import MasonryGrid from "../components/MasonryGrid.vue";
import SkeletonGrid from "../components/SkeletonGrid.vue";
import ImagePreviewModal from "../components/ImagePreviewModal.vue";

const route = useRoute();
const router = useRouter();
const me = getUser();
const { staggerCards, fadeInNewCards } = useAnimations();

const keyword = ref(route.query.keyword || "");
const images = ref([]);
const page = ref(1);
const pageSize = 20;
const total = ref(0);
const loading = ref(false);
const showSkeleton = ref(true);
const previewVisible = ref(false);
const previewIndex = ref(0);

const hasMore = computed(() => images.value.length < total.value);

const fetchPage = async (reset = false) => {
  if (loading.value) return;
  if (!reset && !hasMore.value && page.value !== 1) return;
  loading.value = true;
  const prevLen = images.value.length;
  try {
    const resp = await fetchImagePage({
      page: page.value,
      pageSize,
      keyword: keyword.value,
      userId: me?.userId || undefined
    });
    const records = resp.data.records || [];
    total.value = resp.data.total || 0;
    images.value = reset ? records : [...images.value, ...records];
    await nextTick();
    await new Promise(r => requestAnimationFrame(r));
    if (reset) {
      staggerCards(".masonry-col .pin-card");
    } else {
      fadeInNewCards(".masonry-col .pin-card", prevLen);
    }
  } finally {
    if (!reset) await new Promise(r => setTimeout(r, 600));
    loading.value = false;
    showSkeleton.value = false;
  }
};

const refreshList = async () => {
  page.value = 1;
  await fetchPage(true);
};

const loadMore = async () => {
  if (!hasMore.value || loading.value) return;
  page.value += 1;
  await fetchPage(false);
};

const onScroll = () => {
  const remain = document.documentElement.scrollHeight - (window.innerHeight + window.scrollY);
  if (remain < 180) loadMore();
};

const doSearch = async () => {
  const q = keyword.value.trim();
  if (!q) return;
  router.replace({ path: "/search", query: { keyword: q } });
  await refreshList();
};

const handleFavorite = async (img) => {
  if (!me?.userId) return router.push("/login");
  if (img.favorited) {
    await removeFavorite(me.userId, img.id);
    img.favorited = false;
    img.favoriteCount = Math.max(0, (img.favoriteCount || 0) - 1);
  } else {
    await addFavorite(me.userId, img.id);
    img.favorited = true;
    img.favoriteCount = (img.favoriteCount || 0) + 1;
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

watch(
  () => route.query.keyword,
  async (val) => {
    keyword.value = val || "";
    await refreshList();
  }
);

onMounted(async () => {
  await refreshList();
  window.addEventListener("scroll", onScroll);
});
import { ScrollTrigger } from "gsap/ScrollTrigger";

onBeforeUnmount(() => {
  window.removeEventListener("scroll", onScroll);
  ScrollTrigger.getAll().forEach(t => t.kill());
});
</script>

<template>
  <div>
    <!-- Filter Chips -->
    <div class="filter-strip">
      <button
        :class="['filter-chip', { active: !route.query.keyword }]"
        @click="router.push('/search'); keyword = '';"
      >
        全部
      </button>
      <button
        v-for="chip in ['美妆', '化妆', '时尚', '风格', '家居', '美食', '旅行', '艺术']"
        :key="chip"
        :class="['filter-chip', { active: route.query.keyword === chip.toLowerCase() }]"
        @click="router.push({ path: '/search', query: { keyword: chip.toLowerCase() } })"
      >
        {{ chip }}
      </button>
    </div>

    <!-- Search Bar -->
    <div class="search-bar-row" style="margin-bottom: var(--space-xl);">
      <input
        v-model="keyword"
        class="input-search"
        placeholder="搜索创意、时尚..."
        @keyup.enter="doSearch"
      />
      <button class="btn btn-primary" @click="doSearch">搜索</button>
    </div>

    <!-- Results Info -->
    <p v-if="route.query.keyword" class="text-body-sm-strong" style="margin-bottom: var(--space-lg); padding: 0 var(--space-xl);">
      "{{ route.query.keyword }}" 的搜索结果 &middot; 共 {{ total }} 条
    </p>

    <!-- Masonry Pin Grid -->
    <div style="padding: 0 var(--space-xl);">
      <SkeletonGrid v-if="showSkeleton" :count="8" />
      <MasonryGrid v-else :items="images">
        <template #card="{ image: img }">
          <PinCard
            :image="img"
            @favorite="handleFavorite"
            @preview="openPreview"
            @detail="(id) => router.push('/image/' + id)"
          />
        </template>
      </MasonryGrid>
    </div>

      <SkeletonGrid v-if="loading && images.length" :count="4" />
      <p v-if="!hasMore && images.length && !loading" class="loading-text">已显示全部结果</p>

    <ImagePreviewModal
      :visible="previewVisible"
      :images="images"
      :currentIndex="previewIndex"
      @close="closePreview"
      @prev="prevImage"
      @next="nextImage"
      @favorite="handleFavorite"
      @download="downloadCurrent"
    />
  </div>
</template>
