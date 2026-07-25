<template>
  <div class="avatar" :style="{ width: size + 'px', height: size + 'px', backgroundColor: bgColor, fontSize: fontSize }">
    <img v-if="validSrc" :src="validSrc" class="avatar-img" />
    <span v-else class="avatar-initial">{{ initial }}</span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{ username: string; src?: string | null; size?: number }>(), { size: 40 })

const validSrc = computed(() => props.src || undefined)
const initial = computed(() => (props.username || '?').charAt(0).toUpperCase())

const bgColor = computed(() => {
  let hash = 0
  for (let i = 0; i < (props.username || '').length; i++) { hash = props.username.charCodeAt(i) + ((hash << 5) - hash) }
  return `hsl(${Math.abs(hash) % 360}, 55%, 55%)`
})

const fontSize = computed(() => `${Math.max(props.size * 0.42, 12)}px`)
</script>

<style scoped>
.avatar {
  border-radius: 50%; overflow: hidden; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-weight: var(--weight-title); user-select: none;
}
.avatar-img { width: 100%; height: 100%; object-fit: cover; }
.avatar-initial { line-height: 1; }
</style>
