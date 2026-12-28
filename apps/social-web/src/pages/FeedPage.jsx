import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Compass, Loader2, RefreshCw, Users } from 'lucide-react';
import { contentService } from '../services/contentService';
import { userService } from '../services/userService';
import { ApiClientError } from '../services/apiClient';
import { useAuthStore } from '../stores/authStore';
import { PostComposer } from '../components/PostComposer';
import { PostCard } from '../components/PostCard';
import './FeedPage.css';

function mergeUniquePosts(prev, incoming) {
  const seen = new Set(prev.map((p) => p.id));
  const merged = [...prev];
  for (const item of incoming) {
    if (!seen.has(item.id)) {
      seen.add(item.id);
      merged.push(item);
    }
  }
  return merged;
}

export function FeedPage() {
  const { accountId, username, profile: myProfile } = useAuthStore();

  const [scope, setScope] = useState('following');
  const [posts, setPosts] = useState([]);
  const [userMap, setUserMap] = useState({});
  const [nextCursor, setNextCursor] = useState(null);
  const [hasNext, setHasNext] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState(null);

  const hydrateAuthors = useCallback(async (items) => {
    const ids = Array.from(new Set((items || []).map((p) => p.authorId).filter(Boolean)));
    if (ids.length === 0) return;

    const summaries = await userService.getUserSummaries(ids).catch(() => []);
    if (summaries && summaries.length > 0) {
      setUserMap((prev) => {
        const next = { ...prev };
        for (const s of summaries) {
          next[s.userId] = s;
        }
        return next;
      });
    }
  }, []);

  const loadFeed = useCallback(
    async (targetScope, cursor = null, append = false) => {
      if (append) {
        setLoadingMore(true);
      } else {
        setLoading(true);
      }
      setError(null);

      try {
        const res = await contentService.getFeed(targetScope, cursor, 10);
        const items = res.items || [];
        setPosts((prev) => (append ? mergeUniquePosts(prev, items) : items));
        setNextCursor(res.nextCursor || null);
        setHasNext(Boolean(res.hasNext && res.nextCursor));
        await hydrateAuthors(items);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải bảng tin.');
      } finally {
        setLoading(false);
        setLoadingMore(false);
      }
    },
    [hydrateAuthors]
  );

  useEffect(() => {
    setNextCursor(null);
    setHasNext(false);
    loadFeed(scope, null, false);
  }, [scope, loadFeed]);

  function handlePostCreated(created) {
    setPosts((prev) => [created, ...prev.filter((p) => p.id !== created.id)]);
    if (accountId) {
      setUserMap((prev) => ({
        ...prev,
        [accountId]: {
          ...(prev[accountId] || {}),
          userId: accountId,
          username: myProfile?.username || prev[accountId]?.username || username,
          displayName: myProfile?.displayName || prev[accountId]?.displayName || username,
          avatarMediaId: myProfile?.avatarMediaId || prev[accountId]?.avatarMediaId || null
        }
      }));
    }
  }

  function handlePostUpdated(updated) {
    setPosts((prev) => prev.map((p) => (p.id === updated.id ? updated : p)));
  }

  function handlePostDeleted(postId) {
    setPosts((prev) => prev.filter((p) => p.id !== postId));
  }

  return (
    <div className="feed-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Bảng tin</h1>
          <p className="page-subtitle">
            Cập nhật bài viết mới nhất từ bạn bè, người theo dõi và cộng đồng.
          </p>
        </div>

        <button
          type="button"
          className="btn btn-secondary"
          disabled={loading}
          onClick={() => loadFeed(scope, null, false)}
        >
          <RefreshCw size={16} className={loading ? 'spin' : ''} />
          <span>Làm mới</span>
        </button>
      </div>

      <PostComposer onCreated={handlePostCreated} />

      <div className="feed-scope-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={scope === 'following'}
          className={'feed-scope-tab' + (scope === 'following' ? ' active' : '')}
          onClick={() => setScope('following')}
        >
          <Users size={16} />
          <span>Đang theo dõi</span>
        </button>

        <button
          type="button"
          role="tab"
          aria-selected={scope === 'discover'}
          className={'feed-scope-tab' + (scope === 'discover' ? ' active' : '')}
          onClick={() => setScope('discover')}
        >
          <Compass size={16} />
          <span>Khám phá (Công khai)</span>
        </button>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div className="card loading-card">
          <Loader2 size={20} className="spin" />
          <span>Đang tải bảng tin...</span>
        </div>
      ) : posts.length === 0 ? (
        <div className="card feed-empty-card">
          <p className="feed-empty-text">
            {scope === 'following'
              ? 'Bảng tin đang trống. Hãy đăng bài đầu tiên hoặc kết bạn / theo dõi thêm mọi người!'
              : 'Chưa có bài viết công khai nào để khám phá.'}
          </p>
        </div>
      ) : (
        <div className="feed-list">
          {posts.map((post) => (
            <PostCard
              key={post.id}
              post={post}
              author={userMap[post.authorId]}
              userMap={userMap}
              onUpdated={handlePostUpdated}
              onDeleted={handlePostDeleted}
            />
          ))}

          {hasNext && nextCursor && (
            <div className="feed-load-more-wrap">
              <button
                type="button"
                className="btn btn-secondary"
                disabled={loadingMore}
                onClick={() => loadFeed(scope, nextCursor, true)}
              >
                {loadingMore ? <Loader2 size={16} className="spin" /> : null}
                <span>{loadingMore ? 'Đang tải thêm...' : 'Tải thêm bài viết'}</span>
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
