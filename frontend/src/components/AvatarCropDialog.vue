<template>
  <el-dialog v-model="visible" title="裁剪头像" width="520px" @close="cleanup">
    <div class="crop-container">
      <img ref="imgRef" :src="imageUrl" class="crop-image" />
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="uploading" @click="handleCrop">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'
import _Cropper from 'cropperjs'
import 'cropperjs/dist/cropper.css'

const Cropper: typeof _Cropper = (_Cropper as any).default || _Cropper

const props = defineProps<{ modelValue: boolean; file: File | null }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void; (e: 'cropped', blob: Blob): void }>()

const visible = ref(props.modelValue)
watch(() => props.modelValue, v => { visible.value = v })
watch(visible, v => emit('update:modelValue', v))

const imgRef = ref<HTMLImageElement>()
const imageUrl = ref('')
const uploading = ref(false)
let cropper: InstanceType<typeof Cropper> | null = null

watch(() => props.file, async (file) => {
  if (!file) return
  imageUrl.value = URL.createObjectURL(file)
  await nextTick()
  if (imgRef.value) {
    cropper?.destroy()
    cropper = new Cropper(imgRef.value, { aspectRatio: 1, viewMode: 1, dragMode: 'move' })
  }
})

function cleanup() {
  cropper?.destroy()
  cropper = null
  if (imageUrl.value) URL.revokeObjectURL(imageUrl.value)
  imageUrl.value = ''
}

function handleCrop() {
  if (!cropper) return
  uploading.value = true
  const canvas = cropper.getCroppedCanvas({ width: 200, height: 200 })
  if (!canvas) { uploading.value = false; return }
  canvas.toBlob((blob: Blob | null) => {
    uploading.value = false
    if (blob) {
      emit('cropped', blob)
      visible.value = false
    }
  }, 'image/jpeg', 0.9)
}
</script>

<style scoped>
.crop-container { max-height: 400px; }
.crop-image { display: block; max-width: 100%; max-height: 400px; }
</style>
