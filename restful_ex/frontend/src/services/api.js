import axios from "axios";

const api = axios.create({
  baseURL: "/projects/image-share/api",
  timeout: 8000
});

// Request interceptor: attach JWT token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Response interceptor: handle 401
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem("token");
      localStorage.removeItem("imageShareUser");
      localStorage.removeItem("accessToken");
      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }
    return Promise.reject(error);
  }
);

export function getUser() {
  try {
    return JSON.parse(localStorage.getItem("imageShareUser") || "null");
  } catch {
    return null;
  }
}

export function getToken() {
  return localStorage.getItem("token");
}

export function isReviewer() {
  const user = getUser();
  return user?.role === "REVIEWER";
}

function getMainToken() {
  return localStorage.getItem("accessToken")
    || document.cookie.split("; ").find(r => r.startsWith("main_token="))?.split("=")[1]
    || ""
}

export const ssoLogin = () => {
  return api.post("/users/sso-login", null, {
    headers: { Authorization: `Bearer ${getMainToken()}` }
  });
};
export const loginUser = (payload) => api.post("/users/login", payload);
export const fetchImages = () => api.get("/images");
export const fetchImagePage = (params) => api.get("/images/page", { params });
export const fetchMyImages = (userId) => api.get(`/images/user/${userId}`);
export const fetchFavoriteImages = (userId) => api.get(`/users/${userId}/favorites`);
export const uploadMyImage = (userId, payload) => api.post(`/images/user/${userId}`, payload);
export const uploadMyImageFile = (userId, formData) =>
  api.post(`/images/user/${userId}/upload`, formData, {
    headers: { "Content-Type": "multipart/form-data" }
  });
export const addFavorite = (userId, imageId) => api.post(`/users/${userId}/favorites/${imageId}`);
export const removeFavorite = (userId, imageId) => api.delete(`/users/${userId}/favorites/${imageId}`);
export const markDownload = (imageId) => api.post(`/images/${imageId}/download`);

export default api;
