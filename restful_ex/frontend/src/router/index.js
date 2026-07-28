import { createRouter, createWebHistory } from "vue-router";
import LoginView from "../views/LoginView.vue";
import HomeView from "../views/HomeView.vue";
import ProfileView from "../views/ProfileView.vue";
import SearchView from "../views/SearchView.vue";
import FavoritesView from "../views/FavoritesView.vue";
import ImageDetailView from "../views/ImageDetailView.vue";
import ReviewView from "../views/ReviewView.vue";

const routes = [
  { path: "/", redirect: "/login" },
  { path: "/login", component: LoginView },
  { path: "/home", component: HomeView, meta: { requiresAuth: true } },
  { path: "/profile", component: ProfileView, meta: { requiresAuth: true } },
  { path: "/search", component: SearchView, meta: { requiresAuth: true } },
  { path: "/favorites", component: FavoritesView, meta: { requiresAuth: true } },
  { path: "/image/:id", component: ImageDetailView, meta: { requiresAuth: true } },
  { path: "/review", component: ReviewView, meta: { requiresAuth: true } }
];

const router = createRouter({
  history: createWebHistory("/projects/image-share/"),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition;
    return { top: 0 };
  }
});

function getMainToken() {
  return localStorage.getItem("accessToken")
    || document.cookie.split("; ").find(r => r.startsWith("main_token="))?.split("=")[1]
    || null
}

router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth) {
    const token = localStorage.getItem("token");
    const mainToken = getMainToken();
    if (!token || !mainToken) {
      localStorage.removeItem("token");
      localStorage.removeItem("imageShareUser");
      document.cookie = "main_token=; path=/; max-age=0";
      document.cookie = "main_token=; domain=.fuvanin.me; path=/; max-age=0";
      next("/login");
      return;
    }
  }
  next();
});

export default router;
