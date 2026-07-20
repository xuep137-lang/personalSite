<template>
  <div class="editor-page">
    <el-input v-model="title" placeholder="文章标题" class="title-input" size="large" />
    <div class="toolbar">
      <el-button @click="saveDraft">保存草稿</el-button>
      <el-button type="primary" @click="publish">发布</el-button>
    </div>
    <div ref="editorRef" class="quill-editor"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { blogApi } from '@/api/blog'
import { ElMessage } from 'element-plus'
import Quill from 'quill'
import 'quill/dist/quill.snow.css'

const route = useRoute()
const router = useRouter()

const title = ref('')
const editorRef = ref<HTMLElement>()
let quill: Quill | null = null
const editId = route.params.id as string | undefined

onMounted(async () => {
  quill = new Quill(editorRef.value!, {
    theme: 'snow',
    modules: {
      toolbar: [
        [{ header: [1, 2, 3, false] }], ['bold', 'italic', 'underline'],
        ['image', 'code-block'], [{ list: 'ordered' }, { list: 'bullet' }],
        ['link'], ['clean'],
      ],
    },
    placeholder: '开始写作...',
  })

  ;(quill.getModule('toolbar') as any).addHandler('image', () => {
    const input = document.createElement('input')
    input.type = 'file'; input.accept = 'image/*'
    input.onchange = async () => {
      const file = input.files?.[0]
      if (!file) return
      try {
        const res = await blogApi.uploadImage(file)
        const url = res.data.data.url
        const range = quill!.getSelection()
        quill!.insertEmbed(range?.index || 0, 'image', url)
      } catch {
        ElMessage.error('图片上传失败')
      }
    }
    input.click()
  })

  if (editId) {
    const res = await blogApi.detail(Number(editId))
    const post = res.data.data
    title.value = post.title
    quill.root.innerHTML = post.content || ''
  }
})

onBeforeUnmount(() => { quill = null })

async function save(stat: number) {
  if (!title.value.trim()) { ElMessage.warning('请输入标题'); return }
  const content = quill?.root.innerHTML || ''
  const summary = quill?.getText().slice(0, 200).trim() || ''
  const data = { title: title.value, content, summary, coverUrl: '', status: stat }
  try {
    if (editId) {
      await blogApi.update(Number(editId), data)
      ElMessage.success('更新成功')
    } else {
      const res = await blogApi.create(data)
      ElMessage.success('发布成功')
      router.push(`/blog/${res.data.data.id}`)
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

function saveDraft() { save(0) }
function publish() { save(1) }
</script>

<style scoped>
.editor-page { max-width: 900px; margin: 0 auto; }
.title-input { margin-bottom: 16px; }
.title-input :deep(.el-input__inner) { font-size: 24px; font-weight: 600; }
.toolbar { display: flex; gap: 8px; justify-content: flex-end; margin-bottom: 12px; }
.quill-editor { min-height: 500px; }
</style>
