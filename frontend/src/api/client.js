import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const url = config.url || '';
  const isPublicAuth = url.includes('/auth/login') || url.includes('/auth/register');
  const token = localStorage.getItem('token');
  if (token && !isPublicAuth) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

function attachBudgetError(err) {
  const data = err.response?.data;
  if (err.response?.status !== 409 || !data?.warnings) {
    return null;
  }
  const budgetErr = new Error(data.message || 'Budget exceeded');
  budgetErr.budgetInfo = {
    code: data.code,
    scenario: data.scenario,
    warnings: data.warnings || [],
    overageAmount: data.overageAmount,
    loanAvailable: data.loanAvailable,
    loanCreditLimit: data.loanCreditLimit,
    loanOutstanding: data.loanOutstanding,
    loanLimitSet: data.loanLimitSet,
    message: data.message,
  };
  return budgetErr;
}

api.interceptors.response.use(
  (r) => r,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      const path = window.location.pathname;
      if (!path.includes('/login') && !path.includes('/register')) {
        window.location.href = '/login';
      }
    }
    const budgetErr = attachBudgetError(err);
    if (budgetErr) {
      return Promise.reject(budgetErr);
    }
    const message = err.response?.data?.message || err.message || 'Request failed';
    return Promise.reject(new Error(message));
  }
);

export default api;

/** Download a file from a protected API endpoint (e.g. CSV export). */
export async function downloadFile(path, filename) {
  const token = localStorage.getItem('token');
  const res = await fetch(`/api${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (res.status === 401) {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.location.href = '/login';
    return;
  }
  if (!res.ok) {
    let message = 'Download failed';
    try {
      const data = await res.json();
      message = data.message || message;
    } catch {
      // not JSON
    }
    throw new Error(message);
  }
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}
