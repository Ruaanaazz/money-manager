const base = (import.meta.env.VITE_API_URL || '/api/v1.0').replace(/\/$/, '');
const key = 'money-manager.session';

export const getToken = () => sessionStorage.getItem(key);
export function setToken(token) {
  if (token) sessionStorage.setItem(key, token);
  else sessionStorage.removeItem(key);
}

export async function api(path, { method = 'GET', body, guest = false, binary = false, signal } = {}) {
  const headers = {};
  const token = guest ? null : getToken();
  if (token) headers.Authorization = 'Bearer ' + token;
  if (body && !(body instanceof FormData)) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(body);
  }
  let response;
  try {
    response = await fetch(base + path, { method, body, headers, signal });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new Error('Could not reach the server. Check your connection and try again.');
  }
  if (!response.ok) {
    if (response.status === 401 && !guest) {
      setToken(null);
      window.dispatchEvent(new Event('session-expired'));
    }
    const problem = await response.json().catch(() => ({}));
    const error = new Error(problem.detail || (response.status === 401 ? 'Sign in again.' : 'The request failed. Please try again.'));
    error.fields = problem.errors;
    throw error;
  }
  if (response.status === 204) return;
  return binary ? response.blob() : response.json();
}

export function query(values) {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== '' && value != null) params.set(key, value);
  }
  const result = params.toString();
  return result ? '?' + result : '';
}

export const currencyCode = import.meta.env.VITE_CURRENCY || 'INR';
const formatter = new Intl.NumberFormat(currencyCode === 'INR' ? 'en-IN' : 'en', {
  style: 'currency', currency: currencyCode, minimumFractionDigits: 2,
});
export const money = (value) => formatter.format(value);
export const dateLabel = (date) => new Date(date + 'T00:00:00').toLocaleDateString('en-GB', {
  day: 'numeric', month: 'short', year: 'numeric',
});
export function today() {
  const date = new Date();
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
}
