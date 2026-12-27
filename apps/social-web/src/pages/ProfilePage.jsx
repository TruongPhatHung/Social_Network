import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  AlertCircle,
  Ban,
  Calendar,
  Camera,
  Check,
  CheckCircle2,
  Clock,
  FileText,
  Globe,
  Link as LinkIcon,
  Loader2,
  Lock,
  MapPin,
  Pencil,
  Save,
  Search,
  UserCheck,
  UserMinus,
  UserPlus,
  Users,
  X
} from 'lucide-react';
import { userService } from '../services/userService';
import { socialService } from '../services/socialService';
import { contentService } from '../services/contentService';
import { mediaService } from '../services/mediaService';
import { ApiClientError } from '../services/apiClient';
import { useAuthStore } from '../stores/authStore';
import { PostComposer } from '../components/PostComposer';
import { PostCard } from '../components/PostCard';
import { UserAvatar } from '../components/UserAvatar';
import './ProfilePage.css';

export function ProfilePage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { accountId, username, setProfile: setStoreProfile } = useAuthStore();

  const isOwnProfile =
    !id ||
    id === accountId ||
    (username && id.toLowerCase() === username.toLowerCase());

  const [profile, setProfile] = useState(null);
  const [relationship, setRelationship] = useState(null);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState(null);
  const [actionMessage, setActionMessage] = useState(null);
  const [success, setSuccess] = useState(null);

  const [uploadingAvatar, setUploadingAvatar] = useState(false);
  const [uploadingCover, setUploadingCover] = useState(false);
  const [coverImgFailed, setCoverImgFailed] = useState(false);
  const avatarInputRef = useRef(null);
  const coverInputRef = useRef(null);

  const [ownTab, setOwnTab] = useState('posts');

  // Timeline posts state
  const [posts, setPosts] = useState([]);
  const [postsPage, setPostsPage] = useState(0);
  const [postsHasNext, setPostsHasNext] = useState(false);
  const [postsLoading, setPostsLoading] = useState(false);
  const [postsLoadingMore, setPostsLoadingMore] = useState(false);

  const [displayName, setDisplayName] = useState('');
  const [bio, setBio] = useState('');
  const [dateOfBirth, setDateOfBirth] = useState('');
  const [location, setLocation] = useState('');
  const [website, setWebsite] = useState('');
  const [saving, setSaving] = useState(false);

  const [lookupValue, setLookupValue] = useState('');

  const effectiveOwnProfile = isOwnProfile || (profile && profile.userId === accountId);
  const coverUrl = profile?.coverMediaId ? mediaService.getMediaUrlById(profile.coverMediaId) : null;

  useEffect(() => {
    setCoverImgFailed(false);
  }, [profile?.coverMediaId]);

  const loadUserPosts = useCallback(async (targetUserId, page = 0, append = false) => {
    if (append) {
      setPostsLoadingMore(true);
    } else {
      setPostsLoading(true);
    }
    try {
      const res = await contentService.getUserPosts(targetUserId, page, 10);
      const items = res.items || [];
      setPosts((prev) => (append ? [...prev, ...items] : items));
      setPostsPage(res.page || 0);
      setPostsHasNext(Boolean(res.hasNext));
    } catch {
      if (!append) setPosts([]);
    } finally {
      setPostsLoading(false);
      setPostsLoadingMore(false);
    }
  }, []);

  const loadProfileAndSocial = useCallback(async () => {
    setError(null);
    const data = isOwnProfile
      ? await userService.getMyProfile()
      : await userService.getProfileByIdentifier(id);

    setProfile(data);

    const own = isOwnProfile || data.userId === accountId;
    if (own) {
      setStoreProfile(data);
      setDisplayName(data.displayName || '');
      setBio(data.bio || '');
      setDateOfBirth(data.dateOfBirth || '');
      setLocation(data.location || '');
      setWebsite(data.website || '');
      setRelationship(null);
    }

    const [statsData, relData] = await Promise.all([
      socialService.getStats(data.userId).catch(() => null),
      own ? Promise.resolve(null) : socialService.getRelationship(data.userId).catch(() => null)
    ]);

    setStats(statsData);
    setRelationship(relData);

    if (relData?.blockedByMe) {
      setPosts([]);
      setPostsHasNext(false);
    } else {
      await loadUserPosts(data.userId, 0, false);
    }
  }, [accountId, id, isOwnProfile, loadUserPosts, setStoreProfile]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    setSuccess(null);
    setActionMessage(null);
    setOwnTab('posts');

    loadProfileAndSocial()
      .catch((err) => {
        if (!active) return;
        setProfile(null);
        setRelationship(null);
        setStats(null);
        setPosts([]);
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải hồ sơ người dùng.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [loadProfileAndSocial]);

  async function handleProfileMediaChange(field, e) {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file || !profile) return;

    if (!file.type.startsWith('image/')) {
      setError('Vui lòng chọn tệp hình ảnh (JPG, PNG, WEBP, GIF).');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setError('Ảnh đại diện/ảnh bìa không được vượt quá 10MB.');
      return;
    }

    const isAvatar = field === 'avatarMediaId';
    if (isAvatar) setUploadingAvatar(true);
    else setUploadingCover(true);
    setError(null);
    setActionMessage(null);

    try {
      const uploaded = await mediaService.uploadFile(file);
      const payload = { [field]: uploaded.id };
      if (profile.displayName) {
        payload.displayName = profile.displayName;
      }
      const updated = await userService.updateMyProfile(payload);
      setProfile(updated);
      setStoreProfile(updated);
      setActionMessage(isAvatar ? 'Đã cập nhật ảnh đại diện.' : 'Đã cập nhật ảnh bìa.');
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : 'Không thể tải lên hình ảnh. Vui lòng thử lại.'
      );
    } finally {
      if (isAvatar) setUploadingAvatar(false);
      else setUploadingCover(false);
    }
  }

  async function runSocialAction(actionFn, doneMessage) {
    if (!profile) return;
    setActionLoading(true);
    setError(null);
    setActionMessage(null);
    try {
      await actionFn();
      await loadProfileAndSocial();
      if (doneMessage) {
        setActionMessage(doneMessage);
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Thao tác không thành công.');
    } finally {
      setActionLoading(false);
    }
  }

  async function handleSave(e) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await userService.updateMyProfile({
        displayName: displayName.trim(),
        bio: bio.trim(),
        dateOfBirth: dateOfBirth || undefined,
        location: location.trim(),
        website: website.trim(),
        onboardingCompleted: true
      });
      setProfile(updated);
      setStoreProfile(updated);
      setSuccess('Đã lưu thay đổi hồ sơ thành công.');
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể cập nhật hồ sơ.');
    } finally {
      setSaving(false);
    }
  }

  function handleLookup(e) {
    e.preventDefault();
    if (lookupValue.trim()) {
      navigate('/users/' + encodeURIComponent(lookupValue.trim()));
    }
  }

  function handleBlock() {
    if (!profile) return;
    const confirmed = window.confirm(
      'Chặn @' + profile.username + '? Hai bạn sẽ tự động hủy kết bạn và bỏ theo dõi nhau.'
    );
    if (!confirmed) return;
    runSocialAction(() => socialService.block(profile.userId), 'Đã chặn người dùng này.');
  }

  const authorSummary = profile
    ? {
        userId: profile.userId,
        username: profile.username,
        displayName: profile.displayName,
        avatarMediaId: profile.avatarMediaId || null
      }
    : null;
  const profileUserMap = authorSummary ? { [authorSummary.userId]: authorSummary } : {};

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">{effectiveOwnProfile ? 'Hồ sơ của tôi' : 'Hồ sơ thành viên'}</h1>
          <p className="page-subtitle">
            {effectiveOwnProfile
              ? 'Quản lý bài viết và thông tin hiển thị cá nhân của bạn.'
              : 'Dữ liệu được lọc trực tiếp tại backend theo quan hệ và chính sách quyền riêng tư.'}
          </p>
        </div>

        <form className="profile-lookup-form" onSubmit={handleLookup}>
          <input
            className="input profile-lookup-input"
            value={lookupValue}
            onChange={(e) => setLookupValue(e.target.value)}
            placeholder="Nhập username hoặc UUID..."
            aria-label="Tìm hồ sơ theo username hoặc UUID"
          />
          <button type="submit" className="btn btn-secondary">
            <Search size={18} />
            <span>Xem</span>
          </button>
        </form>
      </div>

      {loading && (
        <div className="card loading-card">
          <Loader2 size={20} className="spin" />
          <span>Đang tải hồ sơ...</span>
        </div>
      )}

      {!loading && error && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {!loading && actionMessage && (
        <div className="alert alert-success" role="status">
          <CheckCircle2 size={18} />
          <span>{actionMessage}</span>
        </div>
      )}

      {!loading && profile && (
        <>
          <div className="card profile-hero-card">
            <div className="profile-cover-wrap">
              {coverUrl && !coverImgFailed ? (
                <img
                  src={coverUrl}
                  alt="Ảnh bìa"
                  className="profile-cover-img"
                  onError={() => setCoverImgFailed(true)}
                />
              ) : (
                <div className="profile-cover-placeholder" />
              )}

              {effectiveOwnProfile && (
                <>
                  <input
                    ref={coverInputRef}
                    type="file"
                    accept="image/jpeg,image/png,image/webp,image/gif"
                    hidden
                    onChange={(e) => handleProfileMediaChange('coverMediaId', e)}
                  />
                  <button
                    type="button"
                    className="profile-cover-upload-btn"
                    disabled={uploadingCover}
                    onClick={() => coverInputRef.current?.click()}
                  >
                    {uploadingCover ? <Loader2 size={15} className="spin" /> : <Camera size={15} />}
                    <span>{uploadingCover ? 'Đang tải...' : 'Đổi ảnh bìa'}</span>
                  </button>
                </>
              )}
            </div>

            <div className="profile-hero-body">
              <div className="profile-header-row">
                <div className="profile-identity-left">
                  <div className="profile-avatar-wrap">
                    <UserAvatar
                      name={profile.displayName}
                      avatarMediaId={profile.avatarMediaId}
                      size="xl"
                    />
                    {effectiveOwnProfile && (
                      <>
                        <input
                          ref={avatarInputRef}
                          type="file"
                          accept="image/jpeg,image/png,image/webp,image/gif"
                          hidden
                          onChange={(e) => handleProfileMediaChange('avatarMediaId', e)}
                        />
                        <button
                          type="button"
                          className="profile-avatar-upload-btn"
                          title="Đổi ảnh đại diện"
                          disabled={uploadingAvatar}
                          onClick={() => avatarInputRef.current?.click()}
                        >
                          {uploadingAvatar ? (
                            <Loader2 size={15} className="spin" />
                          ) : (
                            <Camera size={15} />
                          )}
                        </button>
                      </>
                    )}
                  </div>

                  <div>
                    <h2 className="profile-name">{profile.displayName}</h2>
                    <div className="profile-handle-row">
                      <span className="page-subtitle">@{profile.username}</span>
                      {relationship?.followedBy && (
                        <span className="profile-chip">Đang theo dõi bạn</span>
                      )}
                      {relationship?.friend && (
                        <span className="profile-chip profile-chip-friend">Bạn bè</span>
                      )}
                    </div>
                  </div>
                </div>

                <span
                  className={
                    'badge ' + (profile.profileVisibility === 'PUBLIC' ? 'badge-public' : 'badge-private')
                  }
                >
                  {profile.profileVisibility === 'PUBLIC' ? <Globe size={14} /> : <Lock size={14} />}
                  <span>{profile.profileVisibility}</span>
                </span>
              </div>

              {stats && (
                <div className="profile-stats-row">
                  <div className="profile-stat-item">
                    <strong>{stats.friendsCount}</strong>
                    <span>Bạn bè</span>
                  </div>
                  <div className="profile-stat-item">
                    <strong>{stats.followersCount}</strong>
                    <span>Người theo dõi</span>
                  </div>
                  <div className="profile-stat-item">
                    <strong>{stats.followingCount}</strong>
                    <span>Đang theo dõi</span>
                  </div>
                  {effectiveOwnProfile && (
                    <Link to="/friends" className="profile-manage-link">
                      <Users size={15} />
                      <span>Quản lý kết nối</span>
                    </Link>
                  )}
                </div>
              )}

              {!effectiveOwnProfile && relationship && (
                <div className="profile-social-actions">
                  {relationship.blockedByMe ? (
                    <button
                      type="button"
                      className="btn btn-secondary"
                      disabled={actionLoading}
                      onClick={() =>
                        runSocialAction(
                          () => socialService.unblock(profile.userId),
                          'Đã bỏ chặn người dùng.'
                        )
                      }
                    >
                      {actionLoading ? <Loader2 size={16} className="spin" /> : <Ban size={16} />}
                      <span>Bỏ chặn</span>
                    </button>
                  ) : (
                    <>
                      {relationship.friend ? (
                        <button
                          type="button"
                          className="btn btn-secondary"
                          disabled={actionLoading}
                          onClick={() =>
                            runSocialAction(
                              () => socialService.unfriend(profile.userId),
                              'Đã hủy kết bạn.'
                            )
                          }
                        >
                          <UserMinus size={16} />
                          <span>Hủy kết bạn</span>
                        </button>
                      ) : relationship.pendingIncomingRequestId ? (
                        <>
                          <button
                            type="button"
                            className="btn btn-primary"
                            disabled={actionLoading}
                            onClick={() =>
                              runSocialAction(
                                () =>
                                  socialService.acceptFriendRequest(
                                    relationship.pendingIncomingRequestId
                                  ),
                                'Đã chấp nhận lời mời kết bạn.'
                              )
                            }
                          >
                            <Check size={16} />
                            <span>Chấp nhận kết bạn</span>
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary"
                            disabled={actionLoading}
                            onClick={() =>
                              runSocialAction(
                                () =>
                                  socialService.rejectFriendRequest(
                                    relationship.pendingIncomingRequestId
                                  ),
                                'Đã từ chối lời mời kết bạn.'
                              )
                            }
                          >
                            <X size={16} />
                            <span>Từ chối</span>
                          </button>
                        </>
                      ) : relationship.pendingOutgoingRequestId ? (
                        <button
                          type="button"
                          className="btn btn-secondary"
                          disabled={actionLoading}
                          onClick={() =>
                            runSocialAction(
                              () =>
                                socialService.cancelFriendRequest(
                                  relationship.pendingOutgoingRequestId
                                ),
                              'Đã hủy lời mời kết bạn.'
                            )
                          }
                        >
                          <Clock size={16} />
                          <span>Hủy lời mời</span>
                        </button>
                      ) : (
                        <button
                          type="button"
                          className="btn btn-primary"
                          disabled={actionLoading}
                          onClick={() =>
                            runSocialAction(
                              () => socialService.sendFriendRequest(profile.userId),
                              'Đã gửi lời mời kết bạn.'
                            )
                          }
                        >
                          <UserPlus size={16} />
                          <span>Kết bạn</span>
                        </button>
                      )}

                      {relationship.following ? (
                        <button
                          type="button"
                          className="btn btn-secondary"
                          disabled={actionLoading}
                          onClick={() =>
                            runSocialAction(
                              () => socialService.unfollow(profile.userId),
                              'Đã bỏ theo dõi.'
                            )
                          }
                        >
                          <UserCheck size={16} />
                          <span>Đang theo dõi</span>
                        </button>
                      ) : (
                        <button
                          type="button"
                          className="btn btn-secondary"
                          disabled={actionLoading}
                          onClick={() =>
                            runSocialAction(
                              () => socialService.follow(profile.userId),
                              'Đã theo dõi người dùng này.'
                            )
                          }
                        >
                          <UserPlus size={16} />
                          <span>Theo dõi</span>
                        </button>
                      )}

                      <button
                        type="button"
                        className="btn btn-danger-outline"
                        disabled={actionLoading}
                        onClick={handleBlock}
                      >
                        <Ban size={16} />
                        <span>Chặn</span>
                      </button>
                    </>
                  )}
                </div>
              )}

              {relationship?.blockedByMe ? (
                <div className="alert alert-warning profile-restricted-alert">
                  <Ban size={18} />
                  <span>
                    Bạn đang chặn <strong>@{profile.username}</strong>. Bấm <strong>Bỏ chặn</strong> nếu muốn xem lại hồ sơ và tương tác.
                  </span>
                </div>
              ) : profile.restrictedView ? (
                <div className="alert alert-warning profile-restricted-alert">
                  <Lock size={18} />
                  <span>
                    Hồ sơ này đang ở chế độ hạn chế (<strong>{profile.profileVisibility}</strong>). Thông tin tiểu sử, ngày sinh, địa điểm và website đã được ẩn bởi backend.
                  </span>
                </div>
              ) : (
                <>
                  {profile.bio && <p className="profile-bio">{profile.bio}</p>}
                  <div className="profile-meta-list">
                    {profile.location && (
                      <span className="profile-meta-item">
                        <MapPin size={16} />
                        {profile.location}
                      </span>
                    )}
                    {profile.dateOfBirth && (
                      <span className="profile-meta-item">
                        <Calendar size={16} />
                        {profile.dateOfBirth}
                      </span>
                    )}
                    {profile.website && (
                      <span className="profile-meta-item">
                        <LinkIcon size={16} />
                        <a href={profile.website} target="_blank" rel="noreferrer">
                          {profile.website}
                        </a>
                      </span>
                    )}
                  </div>
                </>
              )}
            </div>
          </div>

          {effectiveOwnProfile && (
            <div className="profile-subtabs" role="tablist">
              <button
                type="button"
                role="tab"
                aria-selected={ownTab === 'posts'}
                className={'profile-subtab' + (ownTab === 'posts' ? ' active' : '')}
                onClick={() => setOwnTab('posts')}
              >
                <FileText size={16} />
                <span>Bài viết</span>
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={ownTab === 'edit'}
                className={'profile-subtab' + (ownTab === 'edit' ? ' active' : '')}
                onClick={() => setOwnTab('edit')}
              >
                <Pencil size={16} />
                <span>Chỉnh sửa hồ sơ</span>
              </button>
            </div>
          )}

          {effectiveOwnProfile && ownTab === 'edit' && (
            <div className="card">
              <h3 className="profile-edit-title">Chỉnh sửa thông tin cá nhân</h3>

              {success && (
                <div className="alert alert-success" role="status">
                  <CheckCircle2 size={18} />
                  <span>{success}</span>
                </div>
              )}

              <form className="form-grid" onSubmit={handleSave}>
                <div className="form-grid-2">
                  <div className="field">
                    <label htmlFor="pf-displayName">Tên hiển thị</label>
                    <input
                      id="pf-displayName"
                      className="input"
                      value={displayName}
                      onChange={(e) => setDisplayName(e.target.value)}
                      required
                      minLength={2}
                      maxLength={100}
                    />
                  </div>
                  <div className="field">
                    <label htmlFor="pf-dob">Ngày sinh</label>
                    <input
                      id="pf-dob"
                      type="date"
                      className="input"
                      value={dateOfBirth}
                      onChange={(e) => setDateOfBirth(e.target.value)}
                    />
                  </div>
                </div>

                <div className="form-grid-2">
                  <div className="field">
                    <label htmlFor="pf-location">Địa điểm</label>
                    <input
                      id="pf-location"
                      className="input"
                      value={location}
                      onChange={(e) => setLocation(e.target.value)}
                      maxLength={120}
                    />
                  </div>
                  <div className="field">
                    <label htmlFor="pf-website">Website</label>
                    <input
                      id="pf-website"
                      className="input"
                      value={website}
                      onChange={(e) => setWebsite(e.target.value)}
                      placeholder="https://example.com"
                      maxLength={255}
                    />
                  </div>
                </div>

                <div className="field">
                  <label htmlFor="pf-bio">Tiểu sử</label>
                  <textarea
                    id="pf-bio"
                    className="textarea"
                    value={bio}
                    onChange={(e) => setBio(e.target.value)}
                    maxLength={500}
                  />
                </div>

                <div>
                  <button type="submit" className="btn btn-primary" disabled={saving}>
                    {saving ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
                    <span>{saving ? 'Đang lưu...' : 'Lưu thay đổi'}</span>
                  </button>
                </div>
              </form>
            </div>
          )}

          {(!effectiveOwnProfile || ownTab === 'posts') && !relationship?.blockedByMe && (
            <section className="profile-posts-section">
              {effectiveOwnProfile && (
                <PostComposer
                  placeholder="Chia sẻ điều gì đó lên dòng thời gian của bạn..."
                  onCreated={(created) => setPosts((prev) => [created, ...prev])}
                />
              )}

              {postsLoading ? (
                <div className="card loading-card">
                  <Loader2 size={18} className="spin" />
                  <span>Đang tải bài viết...</span>
                </div>
              ) : posts.length === 0 ? (
                <div className="card profile-posts-empty">
                  {effectiveOwnProfile
                    ? 'Bạn chưa đăng bài viết nào.'
                    : 'Chưa có bài viết nào hiển thị với bạn.'}
                </div>
              ) : (
                <div className="profile-posts-list">
                  {posts.map((post) => (
                    <PostCard
                      key={post.id}
                      post={post}
                      author={authorSummary}
                      userMap={profileUserMap}
                      onUpdated={(updated) =>
                        setPosts((prev) => prev.map((p) => (p.id === updated.id ? updated : p)))
                      }
                      onDeleted={(postId) =>
                        setPosts((prev) => prev.filter((p) => p.id !== postId))
                      }
                    />
                  ))}

                  {postsHasNext && (
                    <div className="profile-posts-more">
                      <button
                        type="button"
                        className="btn btn-secondary"
                        disabled={postsLoadingMore}
                        onClick={() => loadUserPosts(profile.userId, postsPage + 1, true)}
                      >
                        {postsLoadingMore ? 'Đang tải thêm...' : 'Tải thêm bài viết'}
                      </button>
                    </div>
                  )}
                </div>
              )}
            </section>
          )}
        </>
      )}
    </div>
  );
}
