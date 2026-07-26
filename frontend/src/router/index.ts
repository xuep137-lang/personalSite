import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/HomePage.vue') },
    { path: '/blog/:id', name: 'blog-detail', component: () => import('@/views/BlogDetailPage.vue') },
    { path: '/editor', name: 'editor-new', component: () => import('@/views/BlogEditorPage.vue'), meta: { requiresAuth: true } },
    { path: '/editor/:id', name: 'editor-edit', component: () => import('@/views/BlogEditorPage.vue'), meta: { requiresAuth: true } },
    { path: '/user/:id', name: 'user-profile', component: () => import('@/views/UserProfilePage.vue') },
    { path: '/login', name: 'login', component: () => import('@/views/LoginPage.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterPage.vue') },
    { path: '/projects', name: 'projects', component: () => import('@/views/ProjectsPage.vue') },
    { path: '/messages', name: 'messages', component: () => import('@/views/MessagesPage.vue'), meta: { requiresAuth: true } },
    { path: '/messages/:conversationId', name: 'messages-conv', component: () => import('@/views/MessagesPage.vue'), meta: { requiresAuth: true } },
  ],
})

export default router
