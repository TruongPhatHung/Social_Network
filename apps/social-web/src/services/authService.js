import { apiRequest } from './apiClient';

export const authService = {
  login(identifier, password) {
    return apiRequest('/api/v1/auth/login', {
      method: 'POST',
      auth: false,
      body: JSON.stringify({ identifier, password })
    });
  },

  register(email, username, password) {
    return apiRequest('/api/v1/auth/register', {
      method: 'POST',
      auth: false,
      body: JSON.stringify({ email, username, password })
    });
  },

  logout(refreshToken) {
    return apiRequest('/api/v1/auth/logout', {
      method: 'POST',
      body: JSON.stringify({ refreshToken })
    });
  }
};
