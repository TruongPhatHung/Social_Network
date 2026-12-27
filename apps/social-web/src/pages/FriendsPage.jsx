import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  Ban,
  Check,
  CheckCircle2,
  Clock,
  Loader2,
  Search,
  UserCheck,
  UserMinus,
  UserPlus,
  Users,
  X
} from 'lucide-react';
import { socialService } from '../services/socialService';
import { userService } from '../services/userService';
import { ApiClientError } from '../services/apiClient';
import { UserAvatar } from '../components/UserAvatar';
import './FriendsPage.css';

function formatDate(iso) {
  if (!iso) return '';
  try {
    return new Date(iso).toLocaleDateString('vi-VN');
  } catch {
    return '';
  }
}

export function FriendsPage() {
  const navigate = useNavigate();

  const [activeTab, setActiveTab] = useState('friends');
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [lookupValue, setLookupValue] = useState('');

  const [friends, setFriends] = useState([]);
  const [incoming, setIncoming] = useState([]);
  const [outgoing, setOutgoing] = useState([]);
  const [followers, setFollowers] = useState([]);
  const [following, setFollowing] = useState([]);
  const [blocks, setBlocks] = useState([]);
  const [userMap, setUserMap] = useState({});

  const loadAll = useCallback(async () => {
    setError(null);
    const [fList, inList, outList, flwrList, flwgList, blkList] = await Promise.all([
      socialService.listMyFriends(),
      socialService.listIncomingRequests(),
      socialService.listOutgoingRequests(),
      socialService.listMyFollowers(),
      socialService.listMyFollowing(),
      socialService.listMyBlocks()
    ]);

    setFriends(fList || []);
    setIncoming(inList || []);
    setOutgoing(outList || []);
    setFollowers(flwrList || []);
    setFollowing(flwgList || []);
    setBlocks(blkList || []);

    const allIds = Array.from(
      new Set(
        [
          ...(fList || []).map((x) => x.userId),
          ...(inList || []).map((x) => x.requesterId),
          ...(outList || []).map((x) => x.addresseeId),
          ...(flwrList || []).map((x) => x.userId),
          ...(flwgList || []).map((x) => x.userId),
          ...(blkList || []).map((x) => x.userId)
        ].filter(Boolean)
      )
    );

    if (allIds.length > 0) {
      const summaries = await userService.getUserSummaries(allIds).catch(() => []);
      const map = {};
      for (const s of summaries || []) {
        map[s.userId] = s;
      }
      setUserMap(map);
    } else {
      setUserMap({});
    }
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    loadAll()
      .catch((err) => {
        if (!active) return;
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách kết nối.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [loadAll]);

  const followingSet = useMemo(() => new Set(following.map((x) => x.userId)), [following]);

  async function runAction(idKey, fn, message) {
    setBusyId(idKey);
    setError(null);
    setNotice(null);
    try {
      await fn();
      await loadAll();
      if (message) setNotice(message);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Thao tác thất bại.');
    } finally {
      setBusyId(null);
    }
  }

  function handleLookup(e) {
    e.preventDefault();
    if (lookupValue.trim()) {
      navigate('/users/' + encodeURIComponent(lookupValue.trim()));
    }
  }

  function renderUserIdentity(userId, subtitle) {
    const u = userMap[userId];
    const displayName = u?.displayName || 'Người dùng #' + userId.slice(0, 8);
    const handle = u?.username ? '@' + u.username : userId;
    const profilePath = '/users/' + encodeURIComponent(u?.username || userId);

    return (
      <Link to={profilePath} className="friends-user-link">
        <UserAvatar name={displayName} avatarMediaId={u?.avatarMediaId} size="md" />
        <div className="friends-user-meta">
          <div className="friends-user-name">{displayName}</div>
          <div className="friends-user-handle">
            {handle}
            {subtitle ? ' · ' + subtitle : ''}
          </div>
        </div>
      </Link>
    );
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Bạn bè & Kết nối</h1>
          <p className="page-subtitle">
            Quản lý danh sách bạn bè, lời mời kết bạn, theo dõi và tài khoản đã chặn.
          </p>
        </div>

        <form className="friends-lookup-form" onSubmit={handleLookup}>
          <input
            className="input friends-lookup-input"
            value={lookupValue}
            onChange={(e) => setLookupValue(e.target.value)}
            placeholder="Tìm theo username..."
            aria-label="Tìm người dùng theo username"
          />
          <button type="submit" className="btn btn-secondary">
            <Search size={18} />
            <span>Mở hồ sơ</span>
          </button>
        </form>
      </div>

      <div className="friends-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'friends'}
          className={'friends-tab' + (activeTab === 'friends' ? ' active' : '')}
          onClick={() => setActiveTab('friends')}
        >
          <Users size={16} />
          <span>Bạn bè</span>
          <span className="friends-tab-count">{friends.length}</span>
        </button>

        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'requests'}
          className={'friends-tab' + (activeTab === 'requests' ? ' active' : '')}
          onClick={() => setActiveTab('requests')}
        >
          <Clock size={16} />
          <span>Lời mời</span>
          <span className="friends-tab-count">{incoming.length + outgoing.length}</span>
        </button>

        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'follows'}
          className={'friends-tab' + (activeTab === 'follows' ? ' active' : '')}
          onClick={() => setActiveTab('follows')}
        >
          <UserCheck size={16} />
          <span>Theo dõi</span>
          <span className="friends-tab-count">{following.length}</span>
        </button>

        <button
          type="button"
          role="tab"
          aria-selected={activeTab === 'blocks'}
          className={'friends-tab' + (activeTab === 'blocks' ? ' active' : '')}
          onClick={() => setActiveTab('blocks')}
        >
          <Ban size={16} />
          <span>Đã chặn</span>
          <span className="friends-tab-count">{blocks.length}</span>
        </button>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {notice && (
        <div className="alert alert-success" role="status">
          <CheckCircle2 size={18} />
          <span>{notice}</span>
        </div>
      )}

      {loading ? (
        <div className="card loading-card">
          <Loader2 size={20} className="spin" />
          <span>Đang tải danh sách kết nối...</span>
        </div>
      ) : (
        <>
          {activeTab === 'friends' && (
            <div className="card">
              <h2 className="friends-section-title">Danh sách bạn bè ({friends.length})</h2>
              {friends.length === 0 ? (
                <p className="friends-empty">
                  Chưa có bạn bè nào. Hãy nhập username ở ô phía trên để tìm và gửi lời mời kết bạn.
                </p>
              ) : (
                <ul className="friends-list">
                  {friends.map((item) => (
                    <li key={item.userId} className="friends-row">
                      {renderUserIdentity(item.userId, 'Bạn bè từ ' + formatDate(item.since))}
                      <div className="friends-row-actions">
                        <button
                          type="button"
                          className="btn btn-secondary"
                          disabled={busyId === item.userId}
                          onClick={() =>
                            runAction(
                              item.userId,
                              () => socialService.unfriend(item.userId),
                              'Đã hủy kết bạn.'
                            )
                          }
                        >
                          <UserMinus size={16} />
                          <span>Hủy kết bạn</span>
                        </button>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}

          {activeTab === 'requests' && (
            <div className="friends-stack">
              <div className="card">
                <h2 className="friends-section-title">Lời mời kết bạn đến ({incoming.length})</h2>
                {incoming.length === 0 ? (
                  <p className="friends-empty">Không có lời mời nào đang chờ bạn xác nhận.</p>
                ) : (
                  <ul className="friends-list">
                    {incoming.map((req) => (
                      <li key={req.id} className="friends-row">
                        {renderUserIdentity(req.requesterId, 'Gửi ngày ' + formatDate(req.createdAt))}
                        <div className="friends-row-actions">
                          <button
                            type="button"
                            className="btn btn-primary"
                            disabled={busyId === req.id}
                            onClick={() =>
                              runAction(
                                req.id,
                                () => socialService.acceptFriendRequest(req.id),
                                'Đã chấp nhận lời mời kết bạn.'
                              )
                            }
                          >
                            <Check size={16} />
                            <span>Chấp nhận</span>
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary"
                            disabled={busyId === req.id}
                            onClick={() =>
                              runAction(
                                req.id,
                                () => socialService.rejectFriendRequest(req.id),
                                'Đã từ chối lời mời.'
                              )
                            }
                          >
                            <X size={16} />
                            <span>Từ chối</span>
                          </button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="card">
                <h2 className="friends-section-title">Lời mời đã gửi ({outgoing.length})</h2>
                {outgoing.length === 0 ? (
                  <p className="friends-empty">Bạn chưa gửi lời mời kết bạn nào đang chờ.</p>
                ) : (
                  <ul className="friends-list">
                    {outgoing.map((req) => (
                      <li key={req.id} className="friends-row">
                        {renderUserIdentity(req.addresseeId, 'Gửi ngày ' + formatDate(req.createdAt))}
                        <div className="friends-row-actions">
                          <button
                            type="button"
                            className="btn btn-secondary"
                            disabled={busyId === req.id}
                            onClick={() =>
                              runAction(
                                req.id,
                                () => socialService.cancelFriendRequest(req.id),
                                'Đã hủy lời mời đã gửi.'
                              )
                            }
                          >
                            <X size={16} />
                            <span>Hủy lời mời</span>
                          </button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          )}

          {activeTab === 'follows' && (
            <div className="friends-stack">
              <div className="card">
                <h2 className="friends-section-title">Đang theo dõi ({following.length})</h2>
                {following.length === 0 ? (
                  <p className="friends-empty">Bạn chưa theo dõi ai.</p>
                ) : (
                  <ul className="friends-list">
                    {following.map((item) => (
                      <li key={item.userId} className="friends-row">
                        {renderUserIdentity(item.userId, 'Từ ' + formatDate(item.since))}
                        <div className="friends-row-actions">
                          <button
                            type="button"
                            className="btn btn-secondary"
                            disabled={busyId === item.userId}
                            onClick={() =>
                              runAction(
                                item.userId,
                                () => socialService.unfollow(item.userId),
                                'Đã bỏ theo dõi.'
                              )
                            }
                          >
                            <UserMinus size={16} />
                            <span>Bỏ theo dõi</span>
                          </button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="card">
                <h2 className="friends-section-title">Người theo dõi bạn ({followers.length})</h2>
                {followers.length === 0 ? (
                  <p className="friends-empty">Chưa có ai theo dõi bạn.</p>
                ) : (
                  <ul className="friends-list">
                    {followers.map((item) => (
                      <li key={item.userId} className="friends-row">
                        {renderUserIdentity(item.userId, 'Từ ' + formatDate(item.since))}
                        <div className="friends-row-actions">
                          {followingSet.has(item.userId) ? (
                            <span className="friends-status-pill">Đang theo dõi lại</span>
                          ) : (
                            <button
                              type="button"
                              className="btn btn-primary"
                              disabled={busyId === item.userId}
                              onClick={() =>
                                runAction(
                                  item.userId,
                                  () => socialService.follow(item.userId),
                                  'Đã theo dõi lại.'
                                )
                              }
                            >
                              <UserPlus size={16} />
                              <span>Theo dõi lại</span>
                            </button>
                          )}
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          )}

          {activeTab === 'blocks' && (
            <div className="card">
              <h2 className="friends-section-title">Tài khoản đã chặn ({blocks.length})</h2>
              {blocks.length === 0 ? (
                <p className="friends-empty">Danh sách chặn đang trống.</p>
              ) : (
                <ul className="friends-list">
                  {blocks.map((item) => (
                    <li key={item.userId} className="friends-row">
                      {renderUserIdentity(item.userId, 'Chặn ngày ' + formatDate(item.since))}
                      <div className="friends-row-actions">
                        <button
                          type="button"
                          className="btn btn-secondary"
                          disabled={busyId === item.userId}
                          onClick={() =>
                            runAction(
                              item.userId,
                              () => socialService.unblock(item.userId),
                              'Đã bỏ chặn người dùng.'
                            )
                          }
                        >
                          <Ban size={16} />
                          <span>Bỏ chặn</span>
                        </button>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
