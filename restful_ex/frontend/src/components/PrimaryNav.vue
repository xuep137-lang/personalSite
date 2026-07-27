<script setup>
import { computed, ref } from "vue";
import { useRouter, useRoute } from "vue-router";
import { useTheme } from "../composables/useTheme";

const router = useRouter();
const route = useRoute();

const props = defineProps({
  currentUser: { type: Object, default: null }
});

const emit = defineEmits(["search", "logout"]);

const searchQuery = ref("");

const isLoggedIn = computed(() => !!props.currentUser?.userId);
const isLoginPage = computed(() => route.path === "/login");
const { theme, toggle: toggleTheme } = useTheme();
const isReviewer = computed(() => props.currentUser?.role === "REVIEWER");

const doSearch = () => {
  const q = searchQuery.value.trim();
  if (!q) return;
  emit("search", q);
};

const goHome = () => router.push("/home");
const goBackToMain = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("imageShareUser");
  window.location.href = "/";
};
const goLogin = () => router.push("/login");
const goFavorites = () => router.push("/favorites");
const goProfile = () => router.push("/profile");
const goReview = () => router.push("/review");
const handleLogout = () => emit("logout");
</script>

<template>
  <nav class="primary-nav">
    <a class="primary-nav-brand" href="/home" @click.prevent="goHome">图片分享</a>

    <div v-if="!isLoginPage" class="primary-nav-links">
      <a class="primary-nav-link" href="/home" @click.prevent="goHome">探索</a>
      <a class="primary-nav-link" href="/" @click.prevent="goBackToMain">← 返回主站</a>
    </div>

    <div v-if="!isLoginPage" class="primary-nav-search">
      <input
        v-model="searchQuery"
        class="input-search"
        placeholder="搜索创意、时尚..."
        @keyup.enter="doSearch"
      />
    </div>

    <div class="primary-nav-actions">
      <template v-if="isLoggedIn">
        <a class="primary-nav-link" href="/favorites" @click.prevent="goFavorites">收藏</a>
        <a v-if="isReviewer" class="primary-nav-link" href="/review" @click.prevent="goReview">审核</a>
        <a class="primary-nav-link" href="/profile" @click.prevent="goProfile">个人主页</a>
        <button class="btn btn-secondary" @click="handleLogout">退出</button>
      </template>
      <button class="btn-icon-circular" @click="toggleTheme" :title="theme === 'light' ? '深色模式' : '浅色模式'" style="margin-left: 4px;">
        {{ theme === 'light' ? '🌙' : '☀️' }}
      </button>
    </div>
  </nav>
</template>
