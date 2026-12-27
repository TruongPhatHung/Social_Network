import { useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  Globe,
  ImagePlus,
  Loader2,
  Lock,
  Send,
  UserCheck,
  Users,
  X
} from 'lucide-react';
import { contentService } from '../services/contentService';
import { mediaService } from '../services/mediaService';
import { ApiClientError } from '../services/apiClient';
import './PostComposer.css';

const VISIBILITY_OPTIONS = [
  { value: 'PUBLIC', label: 'Công khai', Icon: Globe },
  { value: 'FRIENDS', label: 'Bạn bè', Icon: Users },
  { value: 'FOLLOWERS', label: 'Người theo dõi', Icon: UserCheck },
  { value: 'PRIVATE', label: 'Chỉ mình tôi', Icon: Lock }
];

const MAX_FILES = 6;
const MAX_FILE_SIZE_MB = 20;

export function PostComposer({ onCreated, placeholder = 'Bạn đang nghĩ gì?' }) {
  const [content, setContent] = useState('');
  const [visibility, setVisibility] = useState('PUBLIC');
  const [mediaItems, setMediaItems] = useState([]);
  const [submitting, setSubmitting] = useState(false);
  const [submitStatus, setSubmitStatus] = useState('');
  const [error, setError] = useState(null);

  const fileInputRef = useRef(null);
  const mediaItemsRef = useRef([]);

  useEffect(() => {
    mediaItemsRef.current = mediaItems;
  }, [mediaItems]);

  useEffect(() => {
    return () => {
      for (const item of mediaItemsRef.current) {
        URL.revokeObjectURL(item.previewUrl);
      }
    };
  }, []);

  function handleSelectFiles(e) {
    const selected = Array.from(e.target.files || []);
    e.target.value = '';
    if (selected.length === 0) return;

    setError(null);

    if (mediaItems.length + selected.length > MAX_FILES) {
      setError('Chỉ được đính kèm tối đa ' + MAX_FILES + ' ảnh/video cho mỗi bài viết.');
      return;
    }

    const nextItems = [];
    for (const file of selected) {
      const isImage = file.type.startsWith('image/');
      const isVideo = file.type === 'video/mp4' || file.type === 'video/webm';
      if (!isImage && !isVideo) {
        setError('Chỉ hỗ trợ ảnh (JPG, PNG, WEBP, GIF) hoặc video (MP4, WEBM).');
        return;
      }
      if (file.size > MAX_FILE_SIZE_MB * 1024 * 1024) {
        setError('File "' + file.name + '" vượt quá giới hạn ' + MAX_FILE_SIZE_MB + 'MB.');
        return;
      }
      nextItems.push({
        id: file.name + '-' + file.size + '-' + Date.now() + '-' + Math.random(),
        file,
        isVideo,
        previewUrl: URL.createObjectURL(file)
      });
    }

    setMediaItems((prev) => [...prev, ...nextItems]);
  }

  function handleRemoveMedia(itemId) {
    setMediaItems((prev) => {
      const target = prev.find((item) => item.id === itemId);
      if (target) {
        URL.revokeObjectURL(target.previewUrl);
      }
      return prev.filter((item) => item.id !== itemId);
    });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const trimmed = content.trim();
    if (!trimmed) {
      setError('Vui lòng nhập nội dung bài viết.');
      return;
    }

    setSubmitting(true);
    setError(null);
    try {
      let mediaUrls = [];
      if (mediaItems.length > 0) {
        setSubmitStatus('Đang tải ' + mediaItems.length + ' tệp lên...');
        const uploaded = await mediaService.uploadFiles(mediaItems.map((m) => m.file));
        mediaUrls = uploaded.map((item) => item.url).filter(Boolean);
      }

      setSubmitStatus('Đang đăng bài...');
      const created = await contentService.createPost(trimmed, visibility, mediaUrls);

      for (const item of mediaItems) {
        URL.revokeObjectURL(item.previewUrl);
      }
      setContent('');
      setMediaItems([]);

      if (onCreated) {
        onCreated(created);
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể đăng bài viết.');
    } finally {
      setSubmitting(false);
      setSubmitStatus('');
    }
  }

  return (
    <div className="card post-composer-card">
      <form className="post-composer-form" onSubmit={handleSubmit}>
        <textarea
          className="textarea post-composer-textarea"
          rows={3}
          maxLength={5000}
          placeholder={placeholder}
          value={content}
          onChange={(e) => setContent(e.target.value)}
          disabled={submitting}
        />

        {mediaItems.length > 0 && (
          <div className="composer-media-grid">
            {mediaItems.map((item) => (
              <div key={item.id} className="composer-media-item">
                {item.isVideo ? (
                  <video src={item.previewUrl} className="composer-media-thumb" muted playsInline />
                ) : (
                  <img
                    src={item.previewUrl}
                    alt={item.file.name}
                    className="composer-media-thumb"
                  />
                )}
                {item.isVideo && <span className="composer-media-badge">VIDEO</span>}
                <button
                  type="button"
                  className="composer-media-remove"
                  title="Xóa tệp này"
                  disabled={submitting}
                  onClick={() => handleRemoveMedia(item.id)}
                >
                  <X size={14} />
                </button>
              </div>
            ))}
          </div>
        )}

        {error && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={16} />
            <span>{error}</span>
          </div>
        )}

        <div className="post-composer-footer">
          <div className="post-composer-controls">
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*,video/mp4,video/webm"
              multiple
              hidden
              onChange={handleSelectFiles}
            />
            <button
              type="button"
              className="btn btn-secondary composer-media-btn"
              disabled={submitting || mediaItems.length >= MAX_FILES}
              onClick={() => fileInputRef.current?.click()}
            >
              <ImagePlus size={16} />
              <span>Ảnh / Video</span>
              {mediaItems.length > 0 && (
                <span className="composer-media-count">({mediaItems.length}/{MAX_FILES})</span>
              )}
            </button>

            <label htmlFor="composer-visibility" className="sr-only">
              Quyền xem bài viết
            </label>
            <select
              id="composer-visibility"
              className="input post-composer-select"
              value={visibility}
              onChange={(e) => setVisibility(e.target.value)}
              disabled={submitting}
            >
              {VISIBILITY_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
            <span className="post-composer-counter">{content.length}/5000</span>
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            disabled={submitting || !content.trim()}
          >
            {submitting ? <Loader2 size={16} className="spin" /> : <Send size={16} />}
            <span>{submitting ? submitStatus || 'Đang đăng...' : 'Đăng bài'}</span>
          </button>
        </div>
      </form>
    </div>
  );
}
