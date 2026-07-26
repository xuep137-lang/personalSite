<template>
  <div class="editor-page">
    <input v-model="title" class="input-text editor-title" placeholder="文章标题" />
    <div class="editor-toolbar">
      <button class="btn-secondary" style="height:36px;padding:0 16px;font-size:14px;" @click="saveDraft">保存草稿</button>
      <button class="btn-primary" style="height:36px;padding:0 16px;font-size:14px;" @click="publish">发布</button>
    </div>
    <div ref="editorRef" class="quill-editor"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { blogApi } from '@/api/blog'
import 'quill/dist/quill.snow.css'

const route = useRoute()
const router = useRouter()
const title = ref('')
const editorRef = ref<HTMLElement>()
let quill: any = null
const editId = route.params.id as string | undefined

onMounted(async () => {
  const QModule = await import('quill')
  const Quill = (QModule.default || QModule) as any
  if (!editorRef.value) return
  quill = new Quill(editorRef.value, {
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
  const toolbar = quill.getModule('toolbar') as any
  if (toolbar) {
    toolbar.addHandler('image', () => {
      const input = document.createElement('input')
      input.type = 'file'; input.accept = 'image/*'
      input.onchange = async () => {
        const file = input.files?.[0]; if (!file) return
        try {
          const res = await blogApi.uploadImage(file)
          const url = res.data.data.url
          const range = quill!.getSelection()
          quill!.insertEmbed(range?.index || 0, 'image', url)
        } catch { alert('图片上传失败') }
      }
      input.click()
    })
  }
  if (editId) {
    const res = await blogApi.detail(Number(editId))
    const post = res.data.data
    title.value = post.title
    quill.root.innerHTML = post.content || ''
  }
})
onBeforeUnmount(() => { quill = null })

async function save(stat: number) {
  if (!title.value.trim()) { alert('请输入标题'); return }
  const content = quill?.root.innerHTML || ''
  const summary = quill?.getText().slice(0, 200).trim() || ''
  const data = { title: title.value, content, summary, coverUrl: '', status: stat }
  try {
    if (editId) { await blogApi.update(Number(editId), data) }
    else { const res = await blogApi.create(data); router.push(`/blog/${res.data.data.id}`) }
  } catch { alert('操作失败') }
}
function saveDraft() { save(0) }
function publish() { save(1) }
</script>

<style scoped>
.editor-page { max-width: 800px; margin: 0 auto; padding: var(--space-xxl) 0; }
.editor-title { font-size: var(--text-display-md) !important; font-weight: var(--weight-display) !important; height: auto !important; padding: var(--space-md) 0 !important; border: none !important; border-bottom: 1px solid var(--hairline) !important; border-radius: 0 !important; margin-bottom: var(--space-md); color: var(--ink); }
.editor-title:focus { border-bottom-color: var(--ink) !important; }
.editor-toolbar { display: flex; gap: var(--space-sm); justify-content: flex-end; margin-bottom: var(--space-sm); }
.quill-editor { min-height: 500px; font-size: var(--text-body); }
:deep(.ql-editor) { font-family: var(--font-body); font-size: var(--text-body); line-height: var(--lh-body); }
:deep(.ql-editor.ql-blank::before) { color: var(--muted); font-style: normal; }
:deep(.ql-toolbar) { border-color: var(--hairline) !important; border-radius: var(--radius-sm) var(--radius-sm) 0 0; }
:deep(.ql-container) { border-color: var(--hairline) !important; border-radius: 0 0 var(--radius-sm) var(--radius-sm); }
</style>
