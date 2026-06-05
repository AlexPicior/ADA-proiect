import axios from 'axios';

const apiClient = axios.create();

apiClient.interceptors.request.use((config) => {
  const saved = localStorage.getItem('parkingUser');
  if (saved) {
    try {
      const user = JSON.parse(saved);
      if (user.token) {
        config.headers = config.headers || {};
        config.headers.Authorization = `Bearer ${user.token}`;
      }
    } catch (error) {
      // Ignore malformed saved user state
    }
  }
  return config;
});

apiClient.interceptors.response.use(
  response => response,
  (error) => {
    const status = error.response?.status;
    if (status === 401 || status === 403) {
      localStorage.removeItem('parkingUser');
      localStorage.removeItem('parkingRegion');
      window.location.replace('/');
    }
    return Promise.reject(error);
  }
);

export default apiClient;
