import { apiRequest } from './apiClient';

export const userService = {
  getMyProfile() {
    return apiRequest('/api/v1/users/me');
  },

  updateMyProfile(payload) {
    return apiRequest('/api/v1/users/me', {
      method: 'PATCH',
      body: JSON.stringify(payload)
    });
  },

  getMyPrivacy() {
    return apiRequest('/api/v1/users/me/privacy');
  },

  updateMyPrivacy(payload) {
    return apiRequest('/api/v1/users/me/privacy', {
      method: 'PATCH',
      body: JSON.stringify(payload)
    });
  },

  getProfileByIdentifier(identifier) {
    return apiRequest('/api/v1/users/' + encodeURIComponent(identifier));
  },

  getUserSummaries(userIds) {
    if (!userIds || userIds.length === 0) {
      return Promise.resolve([]);
    }
    return apiRequest('/api/v1/users/batch', {
      method: 'POST',
      body: JSON.stringify({ userIds })
    });
  },

  searchUsers(query, page = 0, size = 10) {
    const params = new URLSearchParams({
      q: query || '',
      page: String(page),
      size: String(size)
    });
    return apiRequest('/api/v1/users/search?' + params.toString());
  }
};
