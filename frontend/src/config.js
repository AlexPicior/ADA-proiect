const runtimeApiUrl = window.REACT_APP_API_URL?.trim() || window.__ENV__?.REACT_APP_API_URL?.trim() || process.env.REACT_APP_API_URL?.trim() || 'http://localhost:8080';
export const apiBaseUrl = runtimeApiUrl.replace(/\/$/, '');
