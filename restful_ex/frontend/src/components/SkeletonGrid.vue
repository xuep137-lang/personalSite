<script setup>
import { computed } from "vue";

const props = defineProps({
  count: { type: Number, default: 8 },
  cols: { type: Number, default: 4 }
});

const columns = computed(() => {
  const result = Array.from({ length: props.cols }, () => []);
  for (let i = 0; i < props.count; i++) {
    result[i % props.cols].push(i);
  }
  return result;
});

function randomHeight(i) {
  const heights = [180, 240, 300, 200, 260, 220, 280, 190];
  return heights[i % heights.length] + "px";
}
</script>

<template>
  <div class="masonry-grid">
    <div v-for="(col, ci) in columns" :key="ci" class="masonry-col">
      <div
        v-for="i in col"
        :key="i"
        class="pin-card skeleton"
        :style="{ height: randomHeight(i) }"
      />
    </div>
  </div>
</template>
