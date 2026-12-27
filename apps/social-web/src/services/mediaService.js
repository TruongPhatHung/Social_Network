import { API_BASE_URL, apiRequest } from './apiClient';

export const mediaService = {
  uploadFile(file) {
    const formData = new FormData();
    formData.append('file', file);
    return apiRequest('/api/v1/media/upload', {
      method: 'POST',
      body: formData
    });
  },

  uploadFiles(files) {
    const list = Array.from(files || []);
    if (list.length === 0) return Promise.resolve([]);
    if (list.length === 1) {
      return this.uploadFile(list[0]).then((res) => [res]);
    }
    const formData = new FormData();
    for (const file of list) {
      formData.append('files', file);
    }
    return apiRequest('/api/v1/media/upload/batch', {
      method: 'POST',
      body: formData
    });
  },

  getMediaUrlById(mediaId) {
    if (!mediaId) return null;
    return API_BASE_URL + '/api/v1/media/files/by-id/' + encodeURIComponent(mediaId);
  },

  isVideoUrl(url) {
    if (typeof url !== 'string') return false;
    const clean = url.split('?')[0].toLowerCase();
    return (
      clean.endsWith('.mp4') ||
      clean.endsWith('.webm') ||
      clean.endsWith('.mov') ||
      clean.endsWith('.ogg')
    );
  }
};
