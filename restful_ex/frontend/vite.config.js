import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  base: "/projects/image-share/",
  server: {
    port: 5174,
    proxy: {
      "/projects/image-share/api": {
        target: "http://localhost:8081",
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/projects\/image-share\/api/, "/api"),
      },
    },
  },
});
