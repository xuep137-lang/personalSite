<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { nextTick } from "vue";
import { addFavorite, fetchImagePage, getUser, markDownload, removeFavorite } from "../services/api";
import { resolveImageUrl } from "../utils/imageUrl";
import { ScrollTrigger } from "gsap/ScrollTrigger";
import { useAnimations } from "../composables/useAnimations";
import PinCard from "../components/PinCard.vue";
import MasonryGrid from "../components/MasonryGrid.vue";
import SkeletonGrid from "../components/SkeletonGrid.vue";
import ImagePreviewModal from "../components/ImagePreviewModal.vue";

const router = useRouter();
const me = getUser();
const { heroEntrance, staggerCards, fadeInNewCards } = useAnimations();

const images = ref([]);
const keyword = ref("");
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const loading = ref(false);
const showSkeleton = ref(true);

const carouselOffset = ref(0);
const carouselTransition = ref(true);
const carouselPaused = ref(false);

const previewVisible = ref(false);
const previewIndex = ref(0);

let carouselTimer = null;

const carouselSource = computed(() => images.value.slice(0, 5));
const carouselCards = computed(() => {
  const base = carouselSource.value;
  if (base.length === 0) return [];
  return [...base, ...base.slice(0, Math.min(3, base.length))];
});
const carouselStyle = computed(() => ({
  transform: `translateX(-${carouselOffset.value * (100 / 3)}%)`,
  transition: carouselTransition.value ? "transform 600ms ease" : "none"
}));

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

const stepCarousel = () => {
  if (carouselPaused.value || carouselSource.value.length <= 1) return;
  carouselTransition.value = true;
  carouselOffset.value += 1;
  if (carouselOffset.value >= carouselSource.value.length) {
    setTimeout(() => {
      carouselTransition.value = false;
      carouselOffset.value = 0;
    }, 620);
  }
};

const searchNow = () => {
  const value = keyword.value.trim();
  if (!value) return;
  router.push({ path: "/search", query: { keyword: value } });
};

const handleFavorite = async (img) => {
  if (!me?.userId) {
    router.push("/login");
    return;
  }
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
  if (idx < 0) return;
  previewIndex.value = idx;
  previewVisible.value = true;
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
  heroEntrance(".hero-section");
  await refreshList();
  window.addEventListener("scroll", onScroll);
  carouselTimer = setInterval(stepCarousel, 2800);
});

onBeforeUnmount(() => {
  window.removeEventListener("scroll", onScroll);
  if (carouselTimer) clearInterval(carouselTimer);
  ScrollTrigger.getAll().forEach(t => t.kill());
});
</script>

<template>
  <div>
    <!-- Hero Section -->
    <section class="hero-section">
      <h1 class="text-display-xl">在 Pinterest 创造你热爱的生活</h1>
      <p class="text-body-md">发现食谱、家居灵感、时尚创意和更多</p>
    </section>

    <!-- Feature Carousel -->
    <section
      v-if="carouselSource.length"
      style="overflow: hidden; margin-bottom: var(--space-section); padding: 0 var(--space-xl);"
      @mouseenter="carouselPaused = true"
      @mouseleave="carouselPaused = false"
    >
      <div style="display: flex; align-items: center;" :style="carouselStyle">
        <div
          v-for="(img, idx) in carouselCards"
          :key="`${img.id}-${idx}`"
          style="min-width: calc(100% / 3); padding: var(--space-xs); position: relative; transition: all 500ms ease;"
          :style="{
            opacity: idx % (carouselSource.length || 1) === ((carouselOffset + 1) % (carouselSource.length || 1)) ? 1 : 0.75,
            transform: idx % (carouselSource.length || 1) === ((carouselOffset + 1) % (carouselSource.length || 1)) ? 'scale(1)' : 'scale(0.86)'
          }"
        >
          <img
            :src="resolveImageUrl(img)"
            :alt="img.title"
            style="width: 100%; height: 280px; object-fit: cover; border-radius: var(--rounded-md); display: block;"
          />
          <div
            style="position: absolute; left: 14px; right: 14px; bottom: 14px; color: #fff; border-radius: var(--rounded-md); padding: 30px 10px 10px; background: linear-gradient(180deg, rgba(0,0,0,0.05), rgba(0,0,0,0.72));"
          >
            <h4 style="margin: 0; font-size: 16px;">{{ img.title }}</h4>
            <p style="margin: 6px 0 0; font-size: 12px; opacity: 0.9;">{{ img.description || "发现灵感" }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- Search Row -->
    <section style="max-width: 640px; margin: 0 auto; padding: 0 var(--space-xl) var(--space-section);">
      <div class="search-bar-row">
        <input
          v-model="keyword"
          class="input-search"
          placeholder="搜索创意、时尚..."
          @keyup.enter="searchNow"
        />
        <button class="btn btn-primary" @click="searchNow">搜索</button>
      </div>
    </section>

    <!-- Masonry Pin Grid -->
    <section style="max-width: var(--content-max-width); margin: 0 auto; padding: 0 var(--space-xl);">
      <div class="section-header">
        <h2 class="text-heading-xl">将你喜爱的创意变为现实</h2>
      </div>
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

      <SkeletonGrid v-if="loading && images.length" :count="4" />
      <p v-if="!hasMore && images.length && !loading" class="loading-text">已显示全部图片</p>
    </section>

    <!-- Preview Modal -->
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
