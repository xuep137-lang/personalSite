<script setup>
import { ref } from "vue";
import { resolveImageUrl } from "../utils/imageUrl";
import gsap from "gsap";

const props = defineProps({
  image: { type: Object, required: true },
  showActions: { type: Boolean, default: true },
  showTags: { type: Boolean, default: true }
});

const emit = defineEmits(["favorite", "preview", "detail"]);

const imgUrl = resolveImageUrl(props.image);
const imgStyle = ref({});
const cardRef = ref(null);
let clickTimer = null;

if (props.image.width && props.image.height) {
  const w = props.image.width;
  const h = props.image.height;
  imgStyle.value = { aspectRatio: `${w}/${h}`, background: '#e5e5e0' };
}

const onEnter = () => gsap.to(cardRef.value, { scale: 1.02, duration: 0.25, ease: "power2.out" });
const onLeave = () => gsap.to(cardRef.value, { scale: 1, duration: 0.25, ease: "power2.out" });

const onClick = () => {
  if (clickTimer) {
    clearTimeout(clickTimer);
    clickTimer = null;
    emit("detail", props.image.id);
  } else {
    clickTimer = setTimeout(() => {
      clickTimer = null;
      emit("preview", props.image.id);
    }, 300);
  }
};
</script>

<template>
  <article ref="cardRef" class="pin-card" @click="onClick" @mouseenter="onEnter" @mouseleave="onLeave">
    <img :src="imgUrl" :alt="image.title" :style="imgStyle" />
    <div class="pin-card-body">
      <h4>{{ image.title }}</h4>
      <p>{{ image.description || "暂无描述" }}</p>
      <div v-if="showTags && (image.tags || []).length" class="card-actions" style="margin-bottom: 8px">
        <span v-for="tag in (image.tags || [])" :key="tag.id || tag.name" class="tag-chip">{{ tag.name }}</span>
      </div>
      <div v-if="showActions" class="card-actions">
        <button
          :class="['btn', image.favorited ? 'btn-secondary' : 'btn-primary']"
          @click.stop="emit('favorite', image)"
        >
          {{ image.favorited ? "已收藏" : "收藏" }}
        </button>
        <span class="text-mute" style="font-size: 14px">&hearts; {{ image.favoriteCount || 0 }}</span>
      </div>
    </div>
  </article>
</template>
