<script setup>
import { onMounted, ref } from "vue";
import { useRouter, useRoute } from "vue-router";
import { ssoLogin, getUser } from "../services/api";
import { useAnimations } from "../composables/useAnimations";

const router = useRouter();
const route = useRoute();
const { heroEntrance, fadeUp } = useAnimations();
const status = ref("loading"); // loading | logged-in | need-login
const username = ref("");
const errorMessage = ref("");

onMounted(() => {
  heroEntrance(".hero-section");
  fadeUp(".modal-card");
  checkAuth();
});

async function checkAuth() {
  errorMessage.value = "";

  // 1. Already have a restful_ex token → go directly
  const localToken = localStorage.getItem("token");
  if (localToken) {
    router.push("/home");
    return;
  }

  // 2. Check for main site token in URL param or stored separately
  let mainToken = route.query.token;
  if (!mainToken) {
    mainToken = localStorage.getItem("mainSiteToken");
  }

  if (mainToken) {
    try {
      localStorage.setItem("mainSiteToken", mainToken);
      const resp = await ssoLogin();
      localStorage.setItem("token", resp.data.token);
      localStorage.setItem("currentUser", JSON.stringify(resp.data.user));
      status.value = "logged-in";
      username.value = resp.data.user.username;
    } catch (err) {
      localStorage.removeItem("mainSiteToken");
      status.value = "need-login";
      errorMessage.value = "SSO 登录失败，请尝试手动登录主站";
    }
    return;
  }

  // 3. Read main site token from localStorage (same origin, via Nginx in production)
  const mainSiteAccessToken = localStorage.getItem("accessToken");
  if (mainSiteAccessToken) {
    localStorage.setItem("mainSiteToken", mainSiteAccessToken);
    try {
      const resp = await ssoLogin();
      localStorage.setItem("token", resp.data.token);
      localStorage.setItem("currentUser", JSON.stringify(resp.data.user));
      status.value = "logged-in";
      username.value = resp.data.user.username;
      return;
    } catch (err) {
      localStorage.removeItem("mainSiteToken");
      status.value = "need-login";
      errorMessage.value = "SSO 登录失败，请先登录主站";
    }
    return;
  }

  status.value = "need-login";
}

async function handleContinue() {
  const token = localStorage.getItem("mainSiteToken");
  if (!token) { checkAuth(); return; }
  try {
    const resp = await ssoLogin();
    localStorage.setItem("token", resp.data.token);
    localStorage.setItem("currentUser", JSON.stringify(resp.data.user));
    router.push("/home");
  } catch {
    errorMessage.value = "登录失败";
  }
}

function goToMainLogin() {
  window.location.href = "/login?redirect=" + encodeURIComponent("/projects/image-share/");
}
</script>

<template>
  <div class="hero-section">
    <h1 class="text-display-xl">图片分享平台</h1>
    <p class="text-body-md">发现、分享、收藏精彩图片</p>
  </div>

  <div style="display: flex; justify-content: center; padding: 0 var(--space-xl) var(--space-section);">
    <div class="modal-card" style="position: relative; z-index: 1; border: 1px solid var(--color-hairline);">
      <!-- Loading -->
      <div v-if="status === 'loading'" style="text-align:center; padding:20px;">
        <p class="text-body-md">正在验证登录状态...</p>
      </div>

      <!-- Logged in: Continue as -->
      <div v-else-if="status === 'logged-in'" style="text-align:center;">
        <h2 class="text-heading-lg" style="margin-bottom: var(--space-lg);">欢迎回来</h2>
        <div class="continue-card" style="margin-bottom: var(--space-lg);">
          <div class="avatar-circle">{{ username.charAt(0).toUpperCase() }}</div>
          <span class="text-body-lg" style="font-weight:600;">{{ username }}</span>
        </div>
        <button class="btn btn-primary" style="width: 100%; margin-bottom: var(--space-md);" @click="handleContinue">
          继续以 {{ username }} 身份访问
        </button>
        <p class="switch-link" @click="status = 'need-login'">
          不是 {{ username }}？切换其他账号
        </p>
      </div>

      <!-- Need Login -->
      <div v-else style="text-align:center;">
        <h2 class="text-heading-lg" style="margin-bottom: var(--space-md);">需要登录</h2>
        <p class="text-body-md" style="color: #666; margin-bottom: var(--space-xl);">
          图片分享平台使用主站账号登录
        </p>
        <button class="btn btn-primary" style="width: 100%; margin-bottom: var(--space-md);" @click="goToMainLogin">
          前往主站登录
        </button>
        <p class="text-body-sm" style="color: #999;">
          登录后返回此页面即可自动完成认证
        </p>
      </div>

      <p v-if="errorMessage" class="text-error text-body-sm" style="text-align: center; margin-top: var(--space-md);">
        {{ errorMessage }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.continue-card {
  display: flex; align-items: center; gap: 12px; justify-content: center;
}
.avatar-circle {
  width: 48px; height: 48px; border-radius: 50%;
  background: hsl(220, 55%, 55%); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px; font-weight: 700;
}
.switch-link {
  font-size: 13px; color: #999; cursor: pointer;
}
.switch-link:hover { color: var(--color-primary); }
</style>
