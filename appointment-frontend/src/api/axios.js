import axios from "axios";

const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || "http://localhost:8080/api" });

api.interceptors.request.use((cfg) => {
  const token = localStorage.getItem("token");
  if (token) cfg.headers.Authorization = `Bearer ${token}`;
  return cfg;
});

// expired / invalid token -> back to login (but not for failed login attempts)
api.interceptors.response.use(
  (r) => r,
  (e) => {
    if (e.response?.status === 401 && !e.config.url.includes("/auth/")) {
      localStorage.clear();
      window.location.href = "/login";
    }
    return Promise.reject(e);
  }
);

export const errMsg = (e) =>
  e.response?.data?.message || (e.request && !e.response ? "Cannot reach the server. Is the backend running?" : "Something went wrong");
export default api;
