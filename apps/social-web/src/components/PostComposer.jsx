import { useState } from 'react';
import { AlertCircle, Globe, Loader2, Lock, Send, UserCheck, Users } from 'lucide-react';
import { contentService } from '../services/contentService';
import { ApiClientError } from '../services/apiClient';
import './PostComposer.css';

const VISIBILITY_OPTIONS = [
  { value: 'PUBLIC', label: 'Công khai', Icon: Globe },
  { value: 'FRIENDS', label: 'Bạn bè', Icon: Users },
  { value: 'FOLLOWERS', label: 'Người theo dõi', Icon: UserCheck },
  { value: 'PRIVATE', label: 'Chỉ mình tôi', Icon: Lock }
];

export function PostComposer({ onCreated, placeholder = 'Bạn đang nghĩ gì?' }) {
  const [content, setContent] = useState('');
  const [visibility, setVisibility] = useState('PUBLIC');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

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
      const created = await contentService.createPost(trimmed, visibility);
      setContent('');
      if (onCreated) {
        onCreated(created);
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể đăng bài viết.');
    } finally {
      setSubmitting(false);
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

        {error && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={16} />
            <span>{error}</span>
          </div>
        )}

        <div className="post-composer-footer">
          <div className="post-composer-controls">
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
            <span>{submitting ? 'Đang đăng...' : 'Đăng bài'}</span>
          </button>
        </div>
      </form>
    </div>
  );
}
