import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  Check,
  ChevronLeft,
  ChevronRight,
  Globe,
  Heart,
  ImagePlus,
  Loader2,
  Lock,
  MessageCircle,
  Pencil,
  Send,
  Trash2,
  UserCheck,
  Users,
  X
} from 'lucide-react';
import { contentService } from '../services/contentService';
import { userService } from '../services/userService';
import { mediaService } from '../services/mediaService';
import { ApiClientError } from '../services/apiClient';
import { UserAvatar } from './UserAvatar';
import './PostCard.css';

const VISIBILITY_META = {
  PUBLIC: { label: 'Công khai', Icon: Globe },
  FRIENDS: { label: 'Bạn bè', Icon: Users },
  FOLLOWERS: { label: 'Người theo dõi', Icon: UserCheck },
  PRIVATE: { label: 'Chỉ mình tôi', Icon: Lock }
};

const MAX_EDIT_MEDIA = 6;
const MAX_FILE_SIZE_MB = 20;

function formatDateTime(iso) {
  if (!iso) return '';
  try {
    return new Date(iso).toLocaleString('vi-VN', {
      hour: '2-digit',
      minute: '2-digit',
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    });
  } catch {
    return '';
  }
}

export function PostCard({ post, author, userMap = {}, onUpdated, onDeleted }) {
  const [liking, setLiking] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [editing, setEditing] = useState(false);
  const [editContent, setEditContent] = useState(post.content);
  const [editVisibility, setEditVisibility] = useState(post.visibility);
  const [editMediaUrls, setEditMediaUrls] = useState([]);
  const [newEditMedia, setNewEditMedia] = useState([]);
  const [savingEdit, setSavingEdit] = useState(false);
  const [error, setError] = useState(null);

  const editFileInputRef = useRef(null);
  const newEditMediaRef = useRef([]);

  // Lightbox state
  const [lightboxIndex, setLightboxIndex] = useState(null);

  // Comments state
  const [commentsOpen, setCommentsOpen] = useState(false);
  const [commentsLoaded, setCommentsLoaded] = useState(false);
  const [commentsLoading, setCommentsLoading] = useState(false);
  const [comments, setComments] = useState([]);
  const [commentsPage, setCommentsPage] = useState(0);
  const [commentsHasNext, setCommentsHasNext] = useState(false);
  const [commentAuthors, setCommentAuthors] = useState({});
  const [newComment, setNewComment] = useState('');
  const [sendingComment, setSendingComment] = useState(false);
  const [deletingCommentId, setDeletingCommentId] = useState(null);

  const displayName = author?.displayName || 'Người dùng #' + post.authorId.slice(0, 8);
  const handle = author?.username ? '@' + author.username : post.authorId.slice(0, 8);
  const profilePath = '/users/' + encodeURIComponent(author?.username || post.authorId);

  const visInfo = VISIBILITY_META[post.visibility] || VISIBILITY_META.PUBLIC;
  const VisIcon = visInfo.Icon;
  const isEdited = post.updatedAt && post.createdAt && post.updatedAt !== post.createdAt;

  const mediaUrls = Array.isArray(post.mediaUrls) ? post.mediaUrls.filter(Boolean) : [];
  const imageUrls = mediaUrls.filter((u) => !mediaService.isVideoUrl(u));
  const visibleMedia = mediaUrls.slice(0, 4);
  const extraMediaCount = Math.max(mediaUrls.length - 4, 0);

  useEffect(() => {
    newEditMediaRef.current = newEditMedia;
  }, [newEditMedia]);

  useEffect(() => {
    return () => {
      for (const item of newEditMediaRef.current) {
        URL.revokeObjectURL(item.previewUrl);
      }
    };
  }, []);

  useEffect(() => {
    if (lightboxIndex === null) return;
    function onKeyDown(e) {
      if (e.key === 'Escape') {
        setLightboxIndex(null);
      } else if (e.key === 'ArrowRight' && imageUrls.length > 1) {
        setLightboxIndex((idx) => (idx + 1) % imageUrls.length);
      } else if (e.key === 'ArrowLeft' && imageUrls.length > 1) {
        setLightboxIndex((idx) => (idx - 1 + imageUrls.length) % imageUrls.length);
      }
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [lightboxIndex, imageUrls.length]);

  function clearNewEditMedia() {
    for (const item of newEditMediaRef.current) {
      URL.revokeObjectURL(item.previewUrl);
    }
    setNewEditMedia([]);
  }

  function handleStartEdit() {
    setEditContent(post.content);
    setEditVisibility(post.visibility);
    setEditMediaUrls(Array.isArray(post.mediaUrls) ? post.mediaUrls.filter(Boolean) : []);
    clearNewEditMedia();
    setError(null);
    setEditing(true);
  }

  function handleCancelEdit() {
    clearNewEditMedia();
    setEditing(false);
    setError(null);
  }

  function handleSelectEditMedia(e) {
    const selected = Array.from(e.target.files || []);
    e.target.value = '';
    if (selected.length === 0) return;

    setError(null);
    const totalCount = editMediaUrls.length + newEditMedia.length + selected.length;
    if (totalCount > MAX_EDIT_MEDIA) {
      setError('Chỉ được đính kèm tối đa ' + MAX_EDIT_MEDIA + ' ảnh/video cho mỗi bài viết.');
      return;
    }

    const added = [];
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
      added.push({
        id: file.name + '-' + file.size + '-' + Date.now() + '-' + Math.random(),
        file,
        isVideo,
        previewUrl: URL.createObjectURL(file)
      });
    }

    setNewEditMedia((prev) => [...prev, ...added]);
  }

  function handleRemoveExistingEditMedia(index) {
    setEditMediaUrls((prev) => prev.filter((_, i) => i !== index));
  }

  function handleRemoveNewEditMedia(itemId) {
    setNewEditMedia((prev) => {
      const target = prev.find((item) => item.id === itemId);
      if (target) {
        URL.revokeObjectURL(target.previewUrl);
      }
      return prev.filter((item) => item.id !== itemId);
    });
  }

  async function resolveCommentAuthors(items) {
    const missingIds = Array.from(
      new Set(
        items
          .map((c) => c.authorId)
          .filter((uid) => uid && !userMap[uid] && !commentAuthors[uid])
      )
    );
    if (missingIds.length === 0) return;

    const summaries = await userService.getUserSummaries(missingIds).catch(() => []);
    if (summaries && summaries.length > 0) {
      setCommentAuthors((prev) => {
        const next = { ...prev };
        for (const s of summaries) {
          next[s.userId] = s;
        }
        return next;
      });
    }
  }

  async function loadComments(page = 0, append = false) {
    setCommentsLoading(true);
    setError(null);
    try {
      const res = await contentService.listComments(post.id, page, 10);
      const items = res.items || [];
      setComments((prev) => (append ? [...prev, ...items] : items));
      setCommentsPage(res.page || 0);
      setCommentsHasNext(Boolean(res.hasNext));
      setCommentsLoaded(true);
      await resolveCommentAuthors(items);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tải bình luận.');
    } finally {
      setCommentsLoading(false);
    }
  }

  function handleToggleComments() {
    const nextOpen = !commentsOpen;
    setCommentsOpen(nextOpen);
    if (nextOpen && !commentsLoaded) {
      loadComments(0, false);
    }
  }

  async function handleToggleLike() {
    setLiking(true);
    setError(null);
    try {
      const updated = post.likedByMe
        ? await contentService.unlikePost(post.id)
        : await contentService.likePost(post.id);
      if (onUpdated) onUpdated(updated);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể cập nhật lượt thích.');
    } finally {
      setLiking(false);
    }
  }

  async function handleSaveEdit(e) {
    e.preventDefault();
    const trimmed = editContent.trim();
    if (!trimmed) {
      setError('Nội dung bài viết không được để trống.');
      return;
    }
    setSavingEdit(true);
    setError(null);
    try {
      let uploadedUrls = [];
      if (newEditMedia.length > 0) {
        const uploaded = await mediaService.uploadFiles(newEditMedia.map((m) => m.file));
        uploadedUrls = uploaded.map((item) => item.url).filter(Boolean);
      }

      const finalMediaUrls = [...editMediaUrls, ...uploadedUrls];
      const updated = await contentService.updatePost(post.id, {
        content: trimmed,
        visibility: editVisibility,
        mediaUrls: finalMediaUrls
      });
      clearNewEditMedia();
      setEditing(false);
      if (onUpdated) onUpdated(updated);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể cập nhật bài viết.');
    } finally {
      setSavingEdit(false);
    }
  }

  async function handleDeletePost() {
    if (!window.confirm('Bạn có chắc muốn xóa bài viết này?')) return;
    setDeleting(true);
    setError(null);
    try {
      await contentService.deletePost(post.id);
      if (onDeleted) onDeleted(post.id);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể xóa bài viết.');
      setDeleting(false);
    }
  }

  async function handleAddComment(e) {
    e.preventDefault();
    const trimmed = newComment.trim();
    if (!trimmed) return;

    setSendingComment(true);
    setError(null);
    try {
      const created = await contentService.addComment(post.id, trimmed);
      setNewComment('');
      setComments((prev) => [...prev, created]);
      setCommentsLoaded(true);
      await resolveCommentAuthors([created]);
      if (onUpdated) {
        onUpdated({ ...post, commentCount: (post.commentCount || 0) + 1 });
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể gửi bình luận.');
    } finally {
      setSendingComment(false);
    }
  }

  async function handleDeleteComment(commentId) {
    setDeletingCommentId(commentId);
    setError(null);
    try {
      await contentService.deleteComment(post.id, commentId);
      setComments((prev) => prev.filter((c) => c.id !== commentId));
      if (onUpdated) {
        onUpdated({ ...post, commentCount: Math.max((post.commentCount || 1) - 1, 0) });
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể xóa bình luận.');
    } finally {
      setDeletingCommentId(null);
    }
  }

  function getCommentAuthor(uid) {
    return userMap[uid] || commentAuthors[uid] || null;
  }

  function openImageLightbox(url) {
    const idx = imageUrls.indexOf(url);
    if (idx >= 0) {
      setLightboxIndex(idx);
    }
  }

  const editMediaCount = editMediaUrls.length + newEditMedia.length;

  return (
    <article className="card post-card">
      <div className="post-card-header">
        <Link to={profilePath} className="post-author-link">
          <UserAvatar
            name={displayName}
            avatarMediaId={author?.avatarMediaId}
            size="md"
          />
          <div className="post-author-meta">
            <div className="post-author-name">{displayName}</div>
            <div className="post-author-sub">
              <span>{handle}</span>
              <span>·</span>
              <span>{formatDateTime(post.createdAt)}</span>
              {isEdited && <span>(đã chỉnh sửa)</span>}
            </div>
          </div>
        </Link>

        <div className="post-header-right">
          <span className="post-visibility-pill" title={visInfo.label}>
            <VisIcon size={13} />
            <span>{visInfo.label}</span>
          </span>

          {post.editable && !editing && (
            <div className="post-owner-actions">
              <button
                type="button"
                className="post-icon-btn"
                title="Chỉnh sửa bài viết"
                onClick={handleStartEdit}
              >
                <Pencil size={15} />
              </button>
              <button
                type="button"
                className="post-icon-btn post-icon-btn-danger"
                title="Xóa bài viết"
                disabled={deleting}
                onClick={handleDeletePost}
              >
                {deleting ? <Loader2 size={15} className="spin" /> : <Trash2 size={15} />}
              </button>
            </div>
          )}
        </div>
      </div>

      {error && (
        <div className="alert alert-error post-card-alert" role="alert">
          <AlertCircle size={16} />
          <span>{error}</span>
        </div>
      )}

      {editing ? (
        <form className="post-edit-form" onSubmit={handleSaveEdit}>
          <textarea
            className="textarea"
            rows={3}
            maxLength={5000}
            value={editContent}
            onChange={(e) => setEditContent(e.target.value)}
            disabled={savingEdit}
          />

          {editMediaCount > 0 && (
            <div className="post-edit-media-grid">
              {editMediaUrls.map((url, idx) => {
                const isVideo = mediaService.isVideoUrl(url);
                return (
                  <div key={'old-' + url + '-' + idx} className="post-edit-media-item">
                    {isVideo ? (
                      <video src={url} className="post-edit-media-thumb" muted playsInline />
                    ) : (
                      <img src={url} alt={'Tệp ' + (idx + 1)} className="post-edit-media-thumb" />
                    )}
                    {isVideo && <span className="post-edit-media-badge">VIDEO</span>}
                    <button
                      type="button"
                      className="post-edit-media-remove"
                      title="Gỡ tệp này"
                      disabled={savingEdit}
                      onClick={() => handleRemoveExistingEditMedia(idx)}
                    >
                      <X size={13} />
                    </button>
                  </div>
                );
              })}

              {newEditMedia.map((item) => (
                <div key={item.id} className="post-edit-media-item">
                  {item.isVideo ? (
                    <video src={item.previewUrl} className="post-edit-media-thumb" muted playsInline />
                  ) : (
                    <img
                      src={item.previewUrl}
                      alt={item.file.name}
                      className="post-edit-media-thumb"
                    />
                  )}
                  <span className="post-edit-media-badge">
                    {item.isVideo ? 'VIDEO MỚI' : 'MỚI'}
                  </span>
                  <button
                    type="button"
                    className="post-edit-media-remove"
                    title="Gỡ tệp mới này"
                    disabled={savingEdit}
                    onClick={() => handleRemoveNewEditMedia(item.id)}
                  >
                    <X size={13} />
                  </button>
                </div>
              ))}
            </div>
          )}

          <div className="post-edit-footer">
            <div className="post-edit-left-controls">
              <input
                ref={editFileInputRef}
                type="file"
                accept="image/*,video/mp4,video/webm"
                multiple
                hidden
                onChange={handleSelectEditMedia}
              />
              <button
                type="button"
                className="btn btn-secondary"
                disabled={savingEdit || editMediaCount >= MAX_EDIT_MEDIA}
                onClick={() => editFileInputRef.current?.click()}
              >
                <ImagePlus size={15} />
                <span>Ảnh / Video ({editMediaCount}/{MAX_EDIT_MEDIA})</span>
              </button>

              <select
                className="input post-edit-select"
                value={editVisibility}
                onChange={(e) => setEditVisibility(e.target.value)}
                disabled={savingEdit}
              >
                <option value="PUBLIC">Công khai</option>
                <option value="FRIENDS">Bạn bè</option>
                <option value="FOLLOWERS">Người theo dõi</option>
                <option value="PRIVATE">Chỉ mình tôi</option>
              </select>
            </div>

            <div className="post-edit-buttons">
              <button
                type="button"
                className="btn btn-secondary"
                disabled={savingEdit}
                onClick={handleCancelEdit}
              >
                <X size={15} />
                <span>Hủy</span>
              </button>
              <button type="submit" className="btn btn-primary" disabled={savingEdit}>
                {savingEdit ? <Loader2 size={15} className="spin" /> : <Check size={15} />}
                <span>{savingEdit ? 'Đang lưu...' : 'Lưu'}</span>
              </button>
            </div>
          </div>
        </form>
      ) : (
        <>
          <p className="post-content">{post.content}</p>

          {visibleMedia.length > 0 && (
            <div className={'post-media-grid media-count-' + visibleMedia.length}>
              {visibleMedia.map((url, idx) => {
                const isVideo = mediaService.isVideoUrl(url);
                const showExtraOverlay = idx === 3 && extraMediaCount > 0;
                return (
                  <div key={url + '-' + idx} className="post-media-cell">
                    {isVideo ? (
                      <video
                        className="post-media-video"
                        src={url}
                        controls
                        preload="metadata"
                      />
                    ) : (
                      <button
                        type="button"
                        className="post-media-img-btn"
                        onClick={() => openImageLightbox(url)}
                        aria-label={'Xem ảnh ' + (idx + 1)}
                      >
                        <img
                          className="post-media-img"
                          src={url}
                          alt={'Ảnh bài viết ' + (idx + 1)}
                          loading="lazy"
                        />
                        {showExtraOverlay && (
                          <span className="post-media-more-overlay">+{extraMediaCount}</span>
                        )}
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </>
      )}

      <div className="post-actions-bar">
        <button
          type="button"
          className={'post-action-btn' + (post.likedByMe ? ' liked' : '')}
          disabled={liking}
          onClick={handleToggleLike}
        >
          <Heart size={17} fill={post.likedByMe ? 'currentColor' : 'none'} />
          <span>{post.likedByMe ? 'Đã thích' : 'Thích'}</span>
          <span className="post-action-count">{post.likeCount}</span>
        </button>

        <button
          type="button"
          className={'post-action-btn' + (commentsOpen ? ' active' : '')}
          onClick={handleToggleComments}
        >
          <MessageCircle size={17} />
          <span>Bình luận</span>
          <span className="post-action-count">{post.commentCount}</span>
        </button>
      </div>

      {commentsOpen && (
        <div className="post-comments-section">
          <form className="post-comment-form" onSubmit={handleAddComment}>
            <input
              className="input post-comment-input"
              placeholder="Viết bình luận..."
              maxLength={2000}
              value={newComment}
              onChange={(e) => setNewComment(e.target.value)}
              disabled={sendingComment}
            />
            <button
              type="submit"
              className="btn btn-primary"
              disabled={sendingComment || !newComment.trim()}
            >
              {sendingComment ? <Loader2 size={15} className="spin" /> : <Send size={15} />}
              <span>Gửi</span>
            </button>
          </form>

          {commentsLoading && !commentsLoaded ? (
            <div className="post-comments-loading">
              <Loader2 size={16} className="spin" />
              <span>Đang tải bình luận...</span>
            </div>
          ) : comments.length === 0 ? (
            <p className="post-comments-empty">Chưa có bình luận nào. Hãy là người đầu tiên!</p>
          ) : (
            <ul className="post-comments-list">
              {comments.map((c) => {
                const ca = getCommentAuthor(c.authorId);
                const cName = ca?.displayName || 'Người dùng #' + c.authorId.slice(0, 8);
                const cPath = '/users/' + encodeURIComponent(ca?.username || c.authorId);
                return (
                  <li key={c.id} className="post-comment-item">
                    <UserAvatar
                      name={cName}
                      avatarMediaId={ca?.avatarMediaId}
                      size="sm"
                    />
                    <div className="post-comment-body">
                      <div className="post-comment-head">
                        <Link to={cPath} className="post-comment-author">
                          {cName}
                        </Link>
                        <span className="post-comment-time">{formatDateTime(c.createdAt)}</span>
                      </div>
                      <div className="post-comment-text">{c.content}</div>
                    </div>
                    {c.deletable && (
                      <button
                        type="button"
                        className="post-icon-btn post-icon-btn-danger"
                        title="Xóa bình luận"
                        disabled={deletingCommentId === c.id}
                        onClick={() => handleDeleteComment(c.id)}
                      >
                        {deletingCommentId === c.id ? (
                          <Loader2 size={14} className="spin" />
                        ) : (
                          <Trash2 size={14} />
                        )}
                      </button>
                    )}
                  </li>
                );
              })}
            </ul>
          )}

          {commentsHasNext && (
            <button
              type="button"
              className="btn btn-secondary post-load-more-comments"
              disabled={commentsLoading}
              onClick={() => loadComments(commentsPage + 1, true)}
            >
              {commentsLoading ? 'Đang tải...' : 'Xem thêm bình luận'}
            </button>
          )}
        </div>
      )}

      {lightboxIndex !== null && imageUrls[lightboxIndex] && (
        <div
          className="media-lightbox"
          role="dialog"
          aria-modal="true"
          onClick={() => setLightboxIndex(null)}
        >
          <button
            type="button"
            className="media-lightbox-close"
            aria-label="Đóng"
            onClick={() => setLightboxIndex(null)}
          >
            <X size={24} />
          </button>

          {imageUrls.length > 1 && (
            <button
              type="button"
              className="media-lightbox-nav media-lightbox-prev"
              aria-label="Ảnh trước"
              onClick={(e) => {
                e.stopPropagation();
                setLightboxIndex((idx) => (idx - 1 + imageUrls.length) % imageUrls.length);
              }}
            >
              <ChevronLeft size={28} />
            </button>
          )}

          <img
            src={imageUrls[lightboxIndex]}
            alt={'Ảnh phóng to ' + (lightboxIndex + 1)}
            className="media-lightbox-img"
            onClick={(e) => e.stopPropagation()}
          />

          {imageUrls.length > 1 && (
            <button
              type="button"
              className="media-lightbox-nav media-lightbox-next"
              aria-label="Ảnh sau"
              onClick={(e) => {
                e.stopPropagation();
                setLightboxIndex((idx) => (idx + 1) % imageUrls.length);
              }}
            >
              <ChevronRight size={28} />
            </button>
          )}

          {imageUrls.length > 1 && (
            <div className="media-lightbox-counter">
              {lightboxIndex + 1} / {imageUrls.length}
            </div>
          )}
        </div>
      )}
    </article>
  );
}
