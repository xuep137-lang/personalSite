<script setup>
import { computed, ref, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import PrimaryNav from "./components/PrimaryNav.vue";
import FooterSection from "./components/FooterSection.vue";

const router = useRouter();
const route = useRoute();

const currentUser = ref(readUser());

function readUser() {
  try {
    return JSON.parse(localStorage.getItem("currentUser") || "null");
  } catch {
    return null;
  }
}

watch(() => route.path, () => {
  currentUser.value = readUser();
});

const showFooter = computed(() => route.path !== "/login");

const onSearch = (keyword) => {
  router.push({ path: "/search", query: { keyword } });
};

const onLogout = () => {
  localStorage.removeItem("currentUser");
  localStorage.removeItem("token");
  localStorage.removeItem("accessToken");
  localStorage.removeItem("mainSiteToken");
  router.push("/login");
};
</script>

<template>
  <PrimaryNav :currentUser="currentUser" @search="onSearch" @logout="onLogout" />

  <main class="page-main">
    <router-view v-slot="{ Component }">
    <keep-alive :exclude="['ImageDetailView', 'LoginView']">
      <component :is="Component" />
    </keep-alive>
  </router-view>
  </main>

  <FooterSection v-if="showFooter" />
</template>
