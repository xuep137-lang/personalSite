<script setup>
import { computed, onMounted, onUnmounted, ref } from "vue";

const props = defineProps({
  items: { type: Array, required: true }
});

const windowWidth = ref(window.innerWidth);

function onResize() { windowWidth.value = window.innerWidth; }
onMounted(() => window.addEventListener("resize", onResize));
onUnmounted(() => window.removeEventListener("resize", onResize));

const cols = computed(() => {
  if (windowWidth.value < 480) return 1;
  if (windowWidth.value < 768) return 2;
  if (windowWidth.value < 1024) return 3;
  return 4;
});

const columns = computed(() => {
  const n = cols.value;
  const result = Array.from({ length: n }, () => []);
  props.items.forEach((item, i) => {
    result[i % n].push(item);
  });
  return result;
});
</script>

<template>
  <div class="masonry-grid">
    <div v-for="(col, ci) in columns" :key="ci" class="masonry-col">
      <slot name="card" v-for="item in col" :key="item.id" :image="item" />
    </div>
  </div>
</template>
