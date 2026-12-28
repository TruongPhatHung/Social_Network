import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowRight,
  FileText,
  Globe,
  Loader2,
  Search,
  UserCheck,
  Users,
  X
} from 'lucide-react';
import { userService } from '../services/userService';
import { contentService } from '../services/contentService';
import { ApiClientError } from '../services/apiClient';
import { UserAvatar } from '../components/UserAvatar';
import { PostCard } from '../components/PostCard';
import './SearchPage.css';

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

export function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialQuery = searchParams.get('q') || '';
  const initialTab = searchParams.get('tab') === 'posts' ? 'posts' : 'users';
  const initialPostScope = searchParams.get('scope') === 'following' ? 'following' : 'all';

  const [inputValue, setInputValue] = useState(initialQuery);
  const [activeQuery, setActiveQuery] = useState(initialQuery.trim());
  const [activeTab, setActiveTab] = useState(initialTab);
  const [postScope, setPostScope] = useState(initialPostScope);

  // User search state
  const [users, setUsers] = useState([]);
  const [usersPage, setUsersPage] = useState(0);
  const [usersHasNext, setUsersHasNext] = useState(false);

  // Post search state
  const [posts, setPosts] = useState([]);
  const [postsNextCursor, setPostsNextCursor] = useState(null);
  const [postsHasNext, setPostsHasNext] = useState(false);
  const [userMap, setUserMap] = useState({});

  const [loading, setLoading] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    const q = searchParams.get('q') || '';
    const tab = searchParams.get('tab') === 'posts' ? 'posts' : 'users';
    const scope = searchParams.get('scope') === 'following' ? 'following' : 'all';
    setInputValue(q);
    setActiveQuery(q.trim());
    setActiveTab(tab);
    setPostScope(scope);
  }, [searchParams]);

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

  const fetchUsers = useCallback(async (q, page = 0, append = false) => {
    if (!q) {
      setUsers([]);
      setUsersPage(0);
      setUsersHasNext(false);
      return;
    }
    if (append) {
      setLoadingMore(true);
    } else {
      setLoading(true);
    }
    setError(null);
    try {
      const res = await userService.searchUsers(q, page, 10);
      const items = res.items || [];
      setUsers((prev) => (append ? [...prev, ...items] : items));
      setUsersPage(res.page || 0);
      setUsersHasNext(Boolean(res.hasNext));
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tìm kiếm người dùng.');
    } finally {
      setLoading(false);
      setLoadingMore(false);
    }
  }, []);

  const fetchPosts = useCallback(
    async (q, scope, cursor = null, append = false) => {
      if (!q) {
        setPosts([]);
        setPostsNextCursor(null);
        setPostsHasNext(false);
        return;
      }
      if (append) {
        setLoadingMore(true);
      } else {
        setLoading(true);
      }
      setError(null);
      try {
        const res = await contentService.searchPosts(q, scope, cursor, 10);
        const items = res.items || [];
        setPosts((prev) => (append ? mergeUniquePosts(prev, items) : items));
        setPostsNextCursor(res.nextCursor || null);
        setPostsHasNext(Boolean(res.hasNext && res.nextCursor));
        await hydrateAuthors(items);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tìm kiếm bài viết.');
      } finally {
        setLoading(false);
        setLoadingMore(false);
      }
    },
    [hydrateAuthors]
  );

  useEffect(() => {
    if (!activeQuery) {
      setUsers([]);
      setPosts([]);
      setUsersHasNext(false);
      setPostsHasNext(false);
      setPostsNextCursor(null);
      setError(null);
      return;
    }

    if (activeTab === 'users') {
      fetchUsers(activeQuery, 0, false);
    } else {
      fetchPosts(activeQuery, postScope, null, false);
    }
  }, [activeQuery, activeTab, postScope, fetchUsers, fetchPosts]);

  function updateUrlParams(nextQuery, nextTab, nextScope) {
    const params = new URLSearchParams();
    if (nextQuery) params.set('q', nextQuery);
    params.set('tab', nextTab);
    if (nextTab === 'posts') {
      params.set('scope', nextScope);
    }
    setSearchParams(params);
  }

  function handleSubmit(e) {
    e.preventDefault();
    const trimmed = inputValue.trim();
    updateUrlParams(trimmed, activeTab, postScope);
  }

  function handleClear() {
    setInputValue('');
    updateUrlParams('', activeTab, postScope);
  }

  function handleSwitchTab(nextTab) {
    updateUrlParams(activeQuery, nextTab, postScope);
  }

  function handleSwitchPostScope(nextScope) {
    updateUrlParams(activeQuery, 'posts', nextScope);
  }

  function handlePostUpdated(updated) {
    setPosts((prev) => prev.map((p) => (p.id === updated.id ? updated : p)));
  }

  function handlePostDeleted(postId) {
    setPosts((prev) => prev.filter((p) => p.id !== postId));
  }

  return (
    <div className="search-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Tìm kiếm & Khám phá</h1>
          <p className="page-subtitle">
            Tìm thành viên theo tên hiển thị / username và tìm bài viết trong phạm vi quyền riêng tư của bạn.
          </p>
        </div>
      </div>

      <div className="card search-bar-card">
        <form className="search-form" onSubmit={handleSubmit}>
          <div className="search-input-wrap">
            <Search size={18} className="search-input-icon" />
            <input
              type="text"
              className="input search-main-input"
              value={inputValue}
              onChange={(e) => setInputValue(e.target.value)}
              placeholder={
                activeTab === 'users'
                  ? 'Nhập tên hiển thị hoặc username...'
                  : 'Nhập từ khóa nội dung bài viết...'
              }
              aria-label="Từ khóa tìm kiếm"
            />
            {inputValue && (
              <button
                type="button"
                className="search-clear-btn"
                aria-label="Xóa từ khóa"
                onClick={handleClear}
              >
                <X size={16} />
              </button>
            )}
          </div>
          <button type="submit" className="btn btn-primary" disabled={loading || !inputValue.trim()}>
            <Search size={16} />
            <span>Tìm kiếm</span>
          </button>
        </form>

        <div className="search-controls-row">
          <div className="search-tabs" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'users'}
              className={'search-tab' + (activeTab === 'users' ? ' active' : '')}
              onClick={() => handleSwitchTab('users')}
            >
              <Users size={16} />
              <span>Mọi người</span>
            </button>

            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'posts'}
              className={'search-tab' + (activeTab === 'posts' ? ' active' : '')}
              onClick={() => handleSwitchTab('posts')}
            >
              <FileText size={16} />
              <span>Bài viết</span>
            </button>
          </div>

          {activeTab === 'posts' && (
            <div className="search-scope-group" role="group" aria-label="Phạm vi bài viết">
              <button
                type="button"
                className={'search-scope-pill' + (postScope === 'all' ? ' active' : '')}
                onClick={() => handleSwitchPostScope('all')}
              >
                <Globe size={14} />
                <span>Tất cả được xem</span>
              </button>
              <button
                type="button"
                className={'search-scope-pill' + (postScope === 'following' ? ' active' : '')}
                onClick={() => handleSwitchPostScope('following')}
              >
                <UserCheck size={14} />
                <span>Bạn bè & Theo dõi</span>
              </button>
            </div>
          )}
        </div>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {!activeQuery ? (
        <div className="card search-empty-card">
          <Search size={28} className="search-empty-icon" />
          <p className="search-empty-title">Bắt đầu tìm kiếm</p>
          <p className="search-empty-text">
            Nhập từ khóa để tìm thành viên hoặc bài viết. Kết quả tự động ẩn các tài khoản đã chặn và nội dung không đủ quyền xem.
          </p>
        </div>
      ) : loading ? (
        <div className="card loading-card">
          <Loader2 size={20} className="spin" />
          <span>Đang tìm kiếm "{activeQuery}"...</span>
        </div>
      ) : activeTab === 'users' ? (
        users.length === 0 ? (
          <div className="card search-empty-card">
            <p className="search-empty-title">Không tìm thấy thành viên phù hợp</p>
            <p className="search-empty-text">
              Không có người dùng nào khớp với "{activeQuery}" hoặc họ đã tắt hiển thị trong tìm kiếm.
            </p>
          </div>
        ) : (
          <div className="card">
            <ul className="search-user-list">
              {users.map((u) => (
                <li key={u.userId} className="search-user-row">
                  <Link
                    to={'/users/' + encodeURIComponent(u.username || u.userId)}
                    className="search-user-main"
                  >
                    <UserAvatar
                      name={u.displayName || u.username}
                      avatarMediaId={u.avatarMediaId}
                      size="md"
                    />
                    <div className="search-user-meta">
                      <div className="search-user-name-line">
                        <span className="search-user-name">{u.displayName || u.username}</span>
                        {u.friend && <span className="search-rel-badge friend">Bạn bè</span>}
                        {!u.friend && u.following && (
                          <span className="search-rel-badge following">Đang theo dõi</span>
                        )}
                      </div>
                      <div className="search-user-handle">@{u.username}</div>
                      {u.bio && <div className="search-user-bio">{u.bio}</div>}
                    </div>
                  </Link>
                  <Link
                    to={'/users/' + encodeURIComponent(u.username || u.userId)}
                    className="btn btn-secondary"
                  >
                    <span>Xem hồ sơ</span>
                    <ArrowRight size={15} />
                  </Link>
                </li>
              ))}
            </ul>

            {usersHasNext && (
              <div className="search-load-more-wrap">
                <button
                  type="button"
                  className="btn btn-secondary"
                  disabled={loadingMore}
                  onClick={() => fetchUsers(activeQuery, usersPage + 1, true)}
                >
                  {loadingMore ? <Loader2 size={16} className="spin" /> : null}
                  <span>{loadingMore ? 'Đang tải thêm...' : 'Tải thêm thành viên'}</span>
                </button>
              </div>
            )}
          </div>
        )
      ) : posts.length === 0 ? (
        <div className="card search-empty-card">
          <p className="search-empty-title">Không tìm thấy bài viết nào</p>
          <p className="search-empty-text">
            Không có bài viết nào chứa "{activeQuery}" trong phạm vi quyền xem hiện tại của bạn.
          </p>
        </div>
      ) : (
        <div className="search-post-list">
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

          {postsHasNext && postsNextCursor && (
            <div className="search-load-more-wrap">
              <button
                type="button"
                className="btn btn-secondary"
                disabled={loadingMore}
                onClick={() => fetchPosts(activeQuery, postScope, postsNextCursor, true)}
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
