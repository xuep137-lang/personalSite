import { ref, watchEffect } from "vue";

const theme = ref(localStorage.getItem("theme") || "light");

export function useTheme() {
  watchEffect(() => {
    document.documentElement.setAttribute("data-theme", theme.value);
    localStorage.setItem("theme", theme.value);
  });

  const toggle = () => {
    theme.value = theme.value === "light" ? "dark" : "light";
  };

  return { theme, toggle };
}
