import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Loader2, SkipForward } from 'lucide-react';
import { userService } from '../services/userService';
import { ApiClientError } from '../services/apiClient';
import { useAuthStore } from '../stores/authStore';
import './OnboardingPage.css';

export function OnboardingPage() {
  const { profile, setProfile } = useAuthStore();
  const [displayName, setDisplayName] = useState(profile?.displayName || '');
  const [bio, setBio] = useState(profile?.bio || '');
  const [location, setLocation] = useState(profile?.location || '');
  const [dateOfBirth, setDateOfBirth] = useState(profile?.dateOfBirth || '');
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    if (profile) {
      setDisplayName(profile.displayName || '');
      setBio(profile.bio || '');
      setLocation(profile.location || '');
      setDateOfBirth(profile.dateOfBirth || '');
    }
  }, [profile]);

  async function saveOnboarding(skipOptional) {
    setError(null);
    setSaving(true);
    try {
      const updated = await userService.updateMyProfile(
        skipOptional
          ? { onboardingCompleted: true }
          : {
              displayName: displayName.trim() || undefined,
              bio: bio.trim(),
              location: location.trim(),
              dateOfBirth: dateOfBirth || undefined,
              onboardingCompleted: true
            }
      );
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
            Cập nhật tên hiển thị và giới thiệu bản thân. Bạn có thể bỏ qua các trường không bắt buộc.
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
              <span>Hoàn tất và vào hồ sơ</span>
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
