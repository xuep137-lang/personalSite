<template>
  <nav class="pagination" v-if="totalPages > 1">
    <button class="page-btn" :disabled="current === 1" @click="$emit('change', current - 1)">
      <svg width="16" height="16" viewBox="0 0 16 16"><path d="M10 4L6 8l4 4" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
    </button>
    <button v-for="p in pages" :key="p"
            class="page-btn" :class="{ active: p === current }"
            :disabled="p === '...'"
            @click="p !== '...' && $emit('change', p as number)">
      {{ p }}
    </button>
    <button class="page-btn" :disabled="current === totalPages" @click="$emit('change', current + 1)">
      <svg width="16" height="16" viewBox="0 0 16 16"><path d="M6 4l4 4-4 4" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
    </button>
  </nav>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ current: number; total: number; pageSize?: number }>()
defineEmits<{ change: [page: number] }>()

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / (props.pageSize || 10))))

const pages = computed(() => {
  const t = totalPages.value
  const c = props.current
  const range: (number | string)[] = []
  if (t <= 7) { for (let i = 1; i <= t; i++) range.push(i); return range }
  range.push(1)
  if (c > 3) range.push('...')
  for (let i = Math.max(2, c - 1); i <= Math.min(t - 1, c + 1); i++) range.push(i)
  if (c < t - 2) range.push('...')
  range.push(t)
  return range
})
</script>

<style scoped>
.pagination { display: flex; align-items: center; gap: 4px; }
.page-btn {
  min-width: 36px; height: 36px; display: flex; align-items: center; justify-content: center;
  border: 1px solid var(--hairline); border-radius: var(--radius-sm);
  background: var(--canvas); color: var(--body); font-size: 13px;
  cursor: pointer; transition: all 0.15s;
}
.page-btn:hover:not(:disabled) { border-color: var(--ink); color: var(--ink); }
.page-btn.active { background: var(--ink); color: var(--on-dark); border-color: var(--ink); }
.page-btn:disabled { opacity: 0.3; cursor: default; }
</style>
