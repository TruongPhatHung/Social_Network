import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AlertCircle, Camera, CheckCircle2, Loader2, SkipForward, X } from 'lucide-react';
import { userService } from '../services/userService';
import { mediaService } from '../services/mediaService';
import { ApiClientError } from '../services/apiClient';
import { useAuthStore } from '../stores/authStore';
import { UserAvatar } from '../components/UserAvatar';
import './OnboardingPage.css';

export function OnboardingPage() {
  const { username, profile, setProfile } = useAuthStore();
  const [displayName, setDisplayName] = useState(profile?.displayName || '');
  const [bio, setBio] = useState(profile?.bio || '');
  const [location, setLocation] = useState(profile?.location || '');
  const [dateOfBirth, setDateOfBirth] = useState(profile?.dateOfBirth || '');
  const [avatarFile, setAvatarFile] = useState(null);
  const [avatarPreviewUrl, setAvatarPreviewUrl] = useState(null);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const avatarInputRef = useRef(null);
  const previewRef = useRef(null);
  const navigate = useNavigate();

  useEffect(() => {
    if (profile) {
      setDisplayName(profile.displayName || '');
      setBio(profile.bio || '');
      setLocation(profile.location || '');
      setDateOfBirth(profile.dateOfBirth || '');
    }
  }, [profile]);

  useEffect(() => {
    previewRef.current = avatarPreviewUrl;
  }, [avatarPreviewUrl]);

  useEffect(() => {
    return () => {
      if (previewRef.current) {
        URL.revokeObjectURL(previewRef.current);
      }
    };
  }, []);

  function handleSelectAvatar(e) {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      setError('Vui lòng chọn tệp hình ảnh (JPG, PNG, WEBP, GIF).');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setError('Ảnh đại diện không được vượt quá 10MB.');
      return;
    }

    setError(null);
    if (avatarPreviewUrl) {
      URL.revokeObjectURL(avatarPreviewUrl);
    }
    setAvatarFile(file);
    setAvatarPreviewUrl(URL.createObjectURL(file));
  }

  function handleClearSelectedAvatar() {
    if (avatarPreviewUrl) {
      URL.revokeObjectURL(avatarPreviewUrl);
    }
    setAvatarFile(null);
    setAvatarPreviewUrl(null);
  }

  async function saveOnboarding(skipOptional) {
    setError(null);
    setSaving(true);
    try {
      let payload;
      if (skipOptional) {
        payload = { onboardingCompleted: true };
      } else {
        let uploadedAvatarId;
        if (avatarFile) {
          const uploaded = await mediaService.uploadFile(avatarFile);
          uploadedAvatarId = uploaded.id;
        }
        payload = {
          displayName: displayName.trim() || undefined,
          bio: bio.trim(),
          location: location.trim(),
          dateOfBirth: dateOfBirth || undefined,
          avatarMediaId: uploadedAvatarId,
          onboardingCompleted: true
        };
      }

      const updated = await userService.updateMyProfile(payload);
      setProfile(updated);
      navigate('/profile', { replace: true });
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể lưu thông tin onboarding');
    } finally {
      setSaving(false);
    }
  }

  function handleSubmit(e) {
    e.preventDefault();
    saveOnboarding(false);
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Hoàn thiện hồ sơ (Onboarding)</h1>
          <p className="page-subtitle">
            Cập nhật ảnh đại diện, tên hiển thị và giới thiệu bản thân. Bạn có thể bỏ qua các trường không bắt buộc.
          </p>
        </div>
      </div>

      <div className="card">
        {error && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        )}

        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="onboarding-avatar-row">
            {avatarPreviewUrl ? (
              <div className="user-avatar user-avatar-xl">
                <img src={avatarPreviewUrl} alt="Ảnh đại diện xem trước" className="user-avatar-img" />
              </div>
            ) : (
              <UserAvatar
                name={displayName || profile?.displayName || username || '?'}
                avatarMediaId={profile?.avatarMediaId}
                size="xl"
              />
            )}

            <div className="onboarding-avatar-controls">
              <div className="onboarding-avatar-label">Ảnh đại diện (tùy chọn)</div>
              <p className="onboarding-avatar-hint">Hỗ trợ JPG, PNG, WEBP, GIF tối đa 10MB.</p>
              <div className="onboarding-avatar-buttons">
                <input
                  ref={avatarInputRef}
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  hidden
                  onChange={handleSelectAvatar}
                />
                <button
                  type="button"
                  className="btn btn-secondary"
                  disabled={saving}
                  onClick={() => avatarInputRef.current?.click()}
                >
                  <Camera size={16} />
                  <span>{avatarPreviewUrl ? 'Chọn ảnh khác' : 'Chọn ảnh đại diện'}</span>
                </button>
                {avatarPreviewUrl && (
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={saving}
                    onClick={handleClearSelectedAvatar}
                  >
                    <X size={16} />
                    <span>Bỏ chọn</span>
                  </button>
                )}
              </div>
            </div>
          </div>

          <div className="form-grid-2">
            <div className="field">
              <label htmlFor="ob-displayName">Tên hiển thị</label>
              <input
                id="ob-displayName"
                className="input"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                placeholder="Ví dụ: Trương Phát Hưng"
                minLength={2}
                maxLength={100}
              />
            </div>

            <div className="field">
              <label htmlFor="ob-dob">Ngày sinh (tùy chọn)</label>
              <input
                id="ob-dob"
                type="date"
                className="input"
                value={dateOfBirth}
                onChange={(e) => setDateOfBirth(e.target.value)}
              />
            </div>
          </div>

          <div className="field">
            <label htmlFor="ob-location">Địa điểm (tùy chọn)</label>
            <input
              id="ob-location"
              className="input"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="Cần Thơ, Việt Nam"
            />
          </div>

          <div className="field">
            <label htmlFor="ob-bio">Tiểu sử ngắn (tùy chọn)</label>
            <textarea
              id="ob-bio"
              className="textarea"
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              placeholder="Chia sẻ một chút về bạn..."
              maxLength={500}
            />
          </div>

          <div className="onboarding-actions">
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? <Loader2 size={18} className="spin" /> : <CheckCircle2 size={18} />}
              <span>{saving ? 'Đang lưu...' : 'Hoàn tất và vào hồ sơ'}</span>
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={saving}
              onClick={() => saveOnboarding(true)}
            >
              <SkipForward size={18} />
              <span>Bỏ qua bước này</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
