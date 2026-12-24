import { useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, Loader2, Save, Shield } from 'lucide-react';
import { userService } from '../services/userService';
import { ApiClientError } from '../services/apiClient';
import './SettingsPage.css';

const VISIBILITY_OPTIONS = [
  { value: 'PUBLIC', label: 'Công khai (mọi thành viên đã đăng nhập)' },
  { value: 'FRIENDS', label: 'Chỉ bạn bè' },
  { value: 'FOLLOWERS', label: 'Người theo dõi' },
  { value: 'PRIVATE', label: 'Chỉ mình tôi (Riêng tư)' }
];

const CONTACT_OPTIONS = [
  { value: 'EVERYONE', label: 'Mọi thành viên' },
  { value: 'FRIENDS', label: 'Chỉ bạn bè' },
  { value: 'FOLLOWERS', label: 'Người theo dõi' },
  { value: 'NO_ONE', label: 'Không ai cả' }
];

export function SettingsPage() {
  const [settings, setSettings] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);

  useEffect(() => {
    let active = true;
    userService.getMyPrivacy()
      .then((data) => {
        if (active) setSettings(data);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Không thể tải cài đặt quyền riêng tư');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  async function handleSubmit(e) {
    e.preventDefault();
    if (!settings) return;
    setSaving(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await userService.updateMyPrivacy({
        profileVisibility: settings.profileVisibility,
        defaultPostVisibility: settings.defaultPostVisibility,
        birthDateVisibility: settings.birthDateVisibility,
        friendRequestPolicy: settings.friendRequestPolicy,
        messagePolicy: settings.messagePolicy,
        showOnlineStatus: settings.showOnlineStatus,
        searchableByUsername: settings.searchableByUsername
      });
      setSettings(updated);
      setSuccess('Đã cập nhật cài đặt quyền riêng tư.');
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể lưu cài đặt');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Cài đặt & Quyền riêng tư</h1>
          <p className="page-subtitle">
            Mọi thay đổi được lưu và áp dụng trực tiếp tại backend cho các request sau đó.
          </p>
        </div>
      </div>

      {loading && (
        <div className="card loading-card">
          <Loader2 size={20} className="spin" />
          <span>Đang tải cài đặt...</span>
        </div>
      )}

      {!loading && settings && (
        <div className="card">
          <div className="settings-section-header">
            <Shield size={20} color="#2563eb" />
            <h2 className="settings-section-title">Đối tượng xem & Liên hệ</h2>
          </div>

          {error && (
            <div className="alert alert-error" role="alert">
              <AlertCircle size={18} />
              <span>{error}</span>
            </div>
          )}

          {success && (
            <div className="alert alert-success" role="status">
              <CheckCircle2 size={18} />
              <span>{success}</span>
            </div>
          )}

          <form className="form-grid" onSubmit={handleSubmit}>
            <div className="form-grid-2">
              <div className="field">
                <label htmlFor="st-profile">Ai được xem hồ sơ cá nhân</label>
                <select
                  id="st-profile"
                  className="select"
                  value={settings.profileVisibility}
                  onChange={(e) => setSettings({ ...settings, profileVisibility: e.target.value })}
                >
                  {VISIBILITY_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </div>

              <div className="field">
                <label htmlFor="st-dob">Ai được xem ngày sinh</label>
                <select
                  id="st-dob"
                  className="select"
                  value={settings.birthDateVisibility}
                  onChange={(e) => setSettings({ ...settings, birthDateVisibility: e.target.value })}
                >
                  {VISIBILITY_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="form-grid-2">
              <div className="field">
                <label htmlFor="st-post">Quyền xem mặc định cho bài viết mới</label>
                <select
                  id="st-post"
                  className="select"
                  value={settings.defaultPostVisibility}
                  onChange={(e) => setSettings({ ...settings, defaultPostVisibility: e.target.value })}
                >
                  {VISIBILITY_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </div>

              <div className="field">
                <label htmlFor="st-friend">Ai có thể gửi lời mời kết bạn</label>
                <select
                  id="st-friend"
                  className="select"
                  value={settings.friendRequestPolicy}
                  onChange={(e) => setSettings({ ...settings, friendRequestPolicy: e.target.value })}
                >
                  {CONTACT_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="field">
              <label htmlFor="st-msg">Ai có thể nhắn tin cho bạn</label>
              <select
                id="st-msg"
                className="select"
                value={settings.messagePolicy}
                onChange={(e) => setSettings({ ...settings, messagePolicy: e.target.value })}
              >
                {CONTACT_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>{o.label}</option>
                ))}
              </select>
            </div>

            <div className="settings-toggle-row">
              <div>
                <div className="settings-toggle-title">Hiển thị trạng thái trực tuyến</div>
                <div className="page-subtitle">Cho phép người khác thấy khi bạn đang hoạt động.</div>
              </div>
              <input
                type="checkbox"
                checked={settings.showOnlineStatus}
                onChange={(e) => setSettings({ ...settings, showOnlineStatus: e.target.checked })}
                aria-label="Hiển thị trạng thái trực tuyến"
              />
            </div>

            <div className="settings-toggle-row">
              <div>
                <div className="settings-toggle-title">Cho phép tìm kiếm bằng username</div>
                <div className="page-subtitle">Thành viên khác có thể tìm thấy hồ sơ của bạn qua username.</div>
              </div>
              <input
                type="checkbox"
                checked={settings.searchableByUsername}
                onChange={(e) => setSettings({ ...settings, searchableByUsername: e.target.checked })}
                aria-label="Cho phép tìm kiếm bằng username"
              />
            </div>

            <div>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
                <span>{saving ? 'Đang lưu...' : 'Lưu cài đặt quyền riêng tư'}</span>
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
