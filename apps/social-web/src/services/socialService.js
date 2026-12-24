import { apiRequest } from './apiClient';

export const socialService = {
  // Ket ban
  sendFriendRequest(targetUserId) {
    return apiRequest('/api/v1/social/friends/requests/' + encodeURIComponent(targetUserId), {
      method: 'POST'
    });
  },

  acceptFriendRequest(requestId) {
    return apiRequest('/api/v1/social/friends/requests/' + encodeURIComponent(requestId) + '/accept', {
      method: 'POST'
    });
  },

  rejectFriendRequest(requestId) {
    return apiRequest('/api/v1/social/friends/requests/' + encodeURIComponent(requestId) + '/reject', {
      method: 'POST'
    });
  },

  cancelFriendRequest(requestId) {
    return apiRequest('/api/v1/social/friends/requests/' + encodeURIComponent(requestId), {
      method: 'DELETE'
    });
  },

  unfriend(targetUserId) {
    return apiRequest('/api/v1/social/friends/' + encodeURIComponent(targetUserId), {
      method: 'DELETE'
    });
  },

  listMyFriends() {
    return apiRequest('/api/v1/social/friends');
  },

  listIncomingRequests() {
    return apiRequest('/api/v1/social/friends/requests/incoming');
  },

  listOutgoingRequests() {
    return apiRequest('/api/v1/social/friends/requests/outgoing');
  },

  // Theo doi
  follow(targetUserId) {
    return apiRequest('/api/v1/social/follows/' + encodeURIComponent(targetUserId), {
      method: 'POST'
    });
  },

  unfollow(targetUserId) {
    return apiRequest('/api/v1/social/follows/' + encodeURIComponent(targetUserId), {
      method: 'DELETE'
    });
  },

  listMyFollowers() {
    return apiRequest('/api/v1/social/follows/followers');
  },

  listMyFollowing() {
    return apiRequest('/api/v1/social/follows/following');
  },

  // Chan
  block(targetUserId) {
    return apiRequest('/api/v1/social/blocks/' + encodeURIComponent(targetUserId), {
      method: 'POST'
    });
  },

  unblock(targetUserId) {
    return apiRequest('/api/v1/social/blocks/' + encodeURIComponent(targetUserId), {
      method: 'DELETE'
    });
  },

  listMyBlocks() {
    return apiRequest('/api/v1/social/blocks');
  },

  // Quan he & thong ke
  getRelationship(targetUserId) {
    return apiRequest('/api/v1/social/relationships/' + encodeURIComponent(targetUserId));
  },

  getStats(userId) {
    return apiRequest('/api/v1/social/stats/' + encodeURIComponent(userId));
  }
};
