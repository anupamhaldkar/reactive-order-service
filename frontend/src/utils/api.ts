/**
 * Centralized API utility to handle requests and global logic (like 401s)
 */

export const API_BASE_URL = ''; // Leave empty for relative URLs (proxy)

export async function apiFetch(endpoint: string, options: RequestInit = {}) {
  const token = localStorage.getItem('token');
  
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { 'Authorization': `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  // Handle 401 Unauthorized (Session Expired)
  // Skip for login requests to avoid false positives on wrong credentials
  if (response.status === 401 && !endpoint.includes('/api/auth/login')) {
    if (localStorage.getItem('token')) {
      localStorage.removeItem('token');
      localStorage.removeItem('username');
      localStorage.removeItem('role');
      
      window.dispatchEvent(new CustomEvent('auth-expired', { 
        detail: { message: 'Your session has expired. Please log in again.' } 
      }));
      
      // Optional: redirect to login
      // window.location.href = '/login';
    }
  }

  return response;
}
