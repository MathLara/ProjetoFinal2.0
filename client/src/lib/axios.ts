import axios from 'axios';

export const api = axios.create({
    baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
});

const storedToken = localStorage.getItem("token");

if (storedToken) {
  api.defaults.headers.common.Authorization = `Bearer ${JSON.parse(storedToken)}`;
}