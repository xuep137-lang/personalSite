<template>
  <el-dialog v-model="visible" title="裁剪头像" width="520px" @close="cleanup">
    <div class="crop-wrapper">
      <canvas ref="canvasRef" class="crop-canvas" @mousedown="onMouseDown" @mousemove="onMouseMove" @mouseup="onMouseUp" />
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="uploading" @click="handleCrop">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'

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
let startX = 0; let startY = 0
let cropX = 50; let cropY = 50; let cropSize = 200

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
  cropX = (canvas.width - cropSize) / 2
  cropY = (canvas.height - cropSize) / 2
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

function onMouseDown(e: MouseEvent) {
  dragging = true
  startX = e.offsetX; startY = e.offsetY
}

function onMouseMove(e: MouseEvent) {
  if (!dragging) return
  cropX = Math.max(0, Math.min(cropX + e.offsetX - startX, canvasRef.value!.width - cropSize))
  cropY = Math.max(0, Math.min(cropY + e.offsetY - startY, canvasRef.value!.height - cropSize))
  startX = e.offsetX; startY = e.offsetY
  draw()
}

function onMouseUp() { dragging = false }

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

function cleanup() {
  dragging = false
  if (imageUrl.value) URL.revokeObjectURL(imageUrl.value)
  imageUrl.value = ''
  img = new Image()
}
</script>

<style scoped>
.crop-wrapper { text-align: center; }
.crop-canvas { max-width: 100%; cursor: move; border-radius: 4px; }
</style>
