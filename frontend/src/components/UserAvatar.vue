<template>
  <el-avatar
    :size="size"
    :src="validSrc"
    :style="{ backgroundColor: validSrc ? undefined : bgColor, fontSize: fontSize }"
  >
    {{ initial }}
  </el-avatar>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{
  username: string
  src?: string | null
  size?: number
}>(), {
  size: 40,
})

const validSrc = computed(() => props.src || undefined)

const initial = computed(() => {
  if (validSrc.value) return ''
  return (props.username || '?').charAt(0).toUpperCase()
})

const bgColor = computed(() => {
  let hash = 0
  for (let i = 0; i < (props.username || '').length; i++) {
    hash = props.username.charCodeAt(i) + ((hash << 5) - hash)
  }
  const hue = Math.abs(hash) % 360
  return `hsl(${hue}, 55%, 55%)`
})

const fontSize = computed(() => `${Math.max(props.size * 0.42, 12)}px`)
</script>
