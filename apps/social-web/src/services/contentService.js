import { apiRequest } from './apiClient';

export const contentService = {
  createPost(content, visibility = 'PUBLIC') {
    return apiRequest('/api/v1/posts', {
      method: 'POST',
      body: JSON.stringify({ content, visibility })
    });
  },

  updatePost(postId, payload) {
    return apiRequest('/api/v1/posts/' + encodeURIComponent(postId), {
      method: 'PATCH',
      body: JSON.stringify(payload)
    });
  },

  deletePost(postId) {
    return apiRequest('/api/v1/posts/' + encodeURIComponent(postId), {
      method: 'DELETE'
    });
  },

  getUserPosts(userId, page = 0, size = 10) {
    return apiRequest(
      '/api/v1/posts/user/' + encodeURIComponent(userId) + '?page=' + page + '&size=' + size
    );
  },

  getFeed(scope = 'following', page = 0, size = 10) {
    return apiRequest(
      '/api/v1/feed?scope=' + encodeURIComponent(scope) + '&page=' + page + '&size=' + size
    );
  },

  likePost(postId) {
    return apiRequest('/api/v1/posts/' + encodeURIComponent(postId) + '/like', {
      method: 'POST'
    });
  },

  unlikePost(postId) {
    return apiRequest('/api/v1/posts/' + encodeURIComponent(postId) + '/like', {
      method: 'DELETE'
    });
  },

  listComments(postId, page = 0, size = 20) {
    return apiRequest(
      '/api/v1/posts/' + encodeURIComponent(postId) + '/comments?page=' + page + '&size=' + size
    );
  },

  addComment(postId, content) {
    return apiRequest('/api/v1/posts/' + encodeURIComponent(postId) + '/comments', {
      method: 'POST',
      body: JSON.stringify({ content })
    });
  },

  deleteComment(postId, commentId) {
    return apiRequest(
      '/api/v1/posts/' + encodeURIComponent(postId) + '/comments/' + encodeURIComponent(commentId),
      { method: 'DELETE' }
    );
  }
};
