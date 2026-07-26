<template>
  <Teleport to="body">
    <div v-if="visible" class="crop-overlay" @click.self="close">
      <div class="crop-modal">
        <h3 class="crop-title">裁剪头像</h3>
        <div class="crop-wrapper">
          <canvas ref="canvasRef" class="crop-canvas" @mousedown="onMouseDown" />
        </div>
        <div class="crop-footer">
          <button class="btn-secondary" style="height:36px;padding:0 20px;font-size:14px;" @click="close">取消</button>
          <button class="btn-primary" style="height:36px;padding:0 20px;font-size:14px;" :disabled="uploading" @click="handleCrop">{{ uploading ? '处理中...' : '确认' }}</button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, watch, nextTick, onUnmounted } from 'vue'

const props = defineProps<{ modelValue: boolean; file: File | null }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void; (e: 'cropped', blob: Blob): void }>()

const visible = ref(props.modelValue)
watch(() => props.modelValue, v => { visible.value = v })
watch(visible, v => emit('update:modelValue', v))

const canvasRef = ref<HTMLCanvasElement>()
const imageUrl = ref('')
const uploading = ref(false)

let img = new Image()
let dragging = false
let dragStartX = 0; let dragStartY = 0
let dragStartCropX = 0; let dragStartCropY = 0
let cropX = 50; let cropY = 50; let cropSize = 200

function getCanvasPos(e: MouseEvent) {
  const rect = canvasRef.value!.getBoundingClientRect()
  return { x: e.clientX - rect.left, y: e.clientY - rect.top }
}

function onMouseDown(e: MouseEvent) {
  const pos = getCanvasPos(e)
  if (pos.x >= cropX && pos.x <= cropX + cropSize && pos.y >= cropY && pos.y <= cropY + cropSize) {
    dragging = true
    dragStartX = pos.x; dragStartY = pos.y
    dragStartCropX = cropX; dragStartCropY = cropY
    window.addEventListener('mousemove', onMouseMove)
    window.addEventListener('mouseup', onMouseUp)
  }
}

function onMouseMove(e: MouseEvent) {
  if (!dragging) return
  const pos = getCanvasPos(e)
  cropX = Math.max(0, Math.min(dragStartCropX + pos.x - dragStartX, canvasRef.value!.width - cropSize))
  cropY = Math.max(0, Math.min(dragStartCropY + pos.y - dragStartY, canvasRef.value!.height - cropSize))
  draw()
}

function onMouseUp() {
  dragging = false
  window.removeEventListener('mousemove', onMouseMove)
  window.removeEventListener('mouseup', onMouseUp)
}

onUnmounted(() => {
  window.removeEventListener('mousemove', onMouseMove)
  window.removeEventListener('mouseup', onMouseUp)
})

watch(() => props.file, async (file) => {
  if (!file) return
  imageUrl.value = URL.createObjectURL(file)
  await nextTick()
  img = new Image()
  img.onload = () => draw()
  img.src = imageUrl.value
})

function draw() {
  const canvas = canvasRef.value
  if (!canvas || !img.width) return
  const maxW = 460
  const scale = Math.min(1, maxW / img.width)
  canvas.width = img.width * scale
  canvas.height = img.height * scale
  cropSize = Math.min(200, canvas.width, canvas.height)
  cropX = Math.max(0, Math.min(cropX, canvas.width - cropSize))
  cropY = Math.max(0, Math.min(cropY, canvas.height - cropSize))
  const ctx = canvas.getContext('2d')!
  ctx.clearRect(0, 0, canvas.width, canvas.height)
  ctx.drawImage(img, 0, 0, canvas.width, canvas.height)
  ctx.fillStyle = 'rgba(0,0,0,0.5)'
  ctx.fillRect(0, 0, canvas.width, cropY)
  ctx.fillRect(0, cropY + cropSize, canvas.width, canvas.height - cropY - cropSize)
  ctx.fillRect(0, cropY, cropX, cropSize)
  ctx.fillRect(cropX + cropSize, cropY, canvas.width - cropX - cropSize, cropSize)
  ctx.strokeStyle = '#fff'
  ctx.lineWidth = 2
  ctx.strokeRect(cropX, cropY, cropSize, cropSize)
}

function close() {
  onMouseUp()
  if (imageUrl.value) URL.revokeObjectURL(imageUrl.value)
  imageUrl.value = ''
  img = new Image()
  visible.value = false
}

function handleCrop() {
  const canvas = canvasRef.value
  if (!canvas || !img.width) return
  uploading.value = true
  const out = document.createElement('canvas')
  out.width = 200; out.height = 200
  const scale = img.width / canvas.width
  const ctx = out.getContext('2d')!
  ctx.drawImage(img, cropX * scale, cropY * scale, cropSize * scale, cropSize * scale, 0, 0, 200, 200)
  out.toBlob((blob) => {
    uploading.value = false
    if (blob) { emit('cropped', blob); visible.value = false }
  }, 'image/jpeg', 0.9)
}

</script>

<style scoped>
.crop-overlay {
  position: fixed; inset: 0; z-index: 2000;
  background: rgba(0,0,0,0.5); display: flex;
  align-items: center; justify-content: center;
}
.crop-modal {
  background: var(--canvas); border-radius: var(--radius-lg);
  padding: var(--space-xl); width: 520px; max-width: 90vw;
  box-shadow: 0 8px 32px rgba(0,0,0,0.2);
}
.crop-title { font-size: var(--text-title-sm); margin-bottom: var(--space-lg); color: var(--ink); }
.crop-wrapper { text-align: center; }
.crop-canvas { max-width: 100%; cursor: move; border-radius: 4px; }
.crop-footer { display: flex; gap: var(--space-sm); justify-content: flex-end; margin-top: var(--space-lg); }
</style>
