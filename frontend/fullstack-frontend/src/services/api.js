import axios from 'axios';

const api = axios.create({
  baseURL: `${(process.env.REACT_APP_API_URL || 'http://localhost:8080').replace(/\/$/, '')}/api`,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      if (!['/login', '/register'].includes(window.location.pathname)) {
        window.location.assign('/login');
      }
    }
    return Promise.reject(error);
  },
);

export function getErrorMessage(error, fallback) {
  const fieldErrors = error.response?.data?.errors;
  if (fieldErrors && typeof fieldErrors === 'object') {
    const firstField = Object.values(fieldErrors)[0];
    if (firstField) return firstField;
  }
  return error.response?.data?.message || error.response?.data?.error || fallback;
}

export function getPageItems(data) {
  return Array.isArray(data) ? data : data?.content || [];
}

export default api;
