<script setup>
import { computed, watch, nextTick, ref } from "vue";
import { resolveImageUrl } from "../utils/imageUrl";
import { useAnimations } from "../composables/useAnimations";

const props = defineProps({
  visible: { type: Boolean, required: true },
  images: { type: Array, required: true },
  currentIndex: { type: Number, required: true }
});

const emit = defineEmits(["close", "prev", "next", "favorite", "download", "update:currentIndex"]);

const modalImage = computed(() => props.images[props.currentIndex] || null);
const imgUrl = computed(() => modalImage.value ? resolveImageUrl(modalImage.value) : "");
const hasPrev = computed(() => props.images.length > 1);
const hasNext = computed(() => props.images.length > 1);
const { modalOpen } = useAnimations();

watch(() => props.visible, async (v) => {
  if (v) { await nextTick(); modalOpen(".modal-card"); }
});
</script>

<template>
  <div v-if="visible && modalImage" class="modal-scrim" @click.self="emit('close')">
    <div class="modal-card modal-card-wide">
      <div class="modal-card-image">
        <img :src="imgUrl" :alt="modalImage.title" />
      </div>
      <div class="modal-card-meta">
        <h3 class="text-heading-lg">{{ modalImage.title }}</h3>
        <p class="text-body-md text-mute">{{ modalImage.description || "暂无描述" }}</p>
        <div v-if="(modalImage.tags || []).length" class="card-actions">
          <span v-for="tag in (modalImage.tags || [])" :key="tag.id || tag.name" class="tag-chip">{{ tag.name }}</span>
        </div>
        <div class="card-actions" style="margin-top: 8px">
          <button
            :class="['btn', modalImage.favorited ? 'btn-secondary' : 'btn-primary']"
            @click="emit('favorite', modalImage)"
          >
            {{ modalImage.favorited ? "取消收藏" : "收藏" }}
          </button>
          <button class="btn btn-primary" @click="emit('download', modalImage)">下载</button>
        </div>
        <div class="card-actions" style="margin-top: 8px">
          <button v-if="hasPrev" class="btn btn-secondary" @click="emit('prev')">上一张</button>
          <button v-if="hasNext" class="btn btn-secondary" @click="emit('next')">下一张</button>
          <button class="btn btn-tertiary" @click="emit('close')">关闭</button>
        </div>
        <p class="text-caption-sm text-mute" style="margin-top: 8px">
          下载: {{ modalImage.downloadCount || 0 }} &middot; 收藏: {{ modalImage.favoriteCount || 0 }}
        </p>
      </div>
    </div>
  </div>
</template>
