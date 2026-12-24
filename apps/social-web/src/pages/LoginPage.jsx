import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, Loader2, LogIn, ShieldCheck } from 'lucide-react';
import { authService } from '../services/authService';
import { userService } from '../services/userService';
import { ApiClientError } from '../services/apiClient';
import { useAuthStore } from '../stores/authStore';
import './LoginPage.css';

export function LoginPage() {
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const setSession = useAuthStore((s) => s.setSession);
  const setProfile = useAuthStore((s) => s.setProfile);
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from || '/profile';

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const auth = await authService.login(identifier.trim(), password);
      setSession(auth);
      const profile = await userService.getMyProfile();
      setProfile(profile);
      navigate(profile.onboardingCompleted ? redirectTo : '/onboarding', { replace: true });
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể đăng nhập lúc này');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="brand login-brand">
          <div className="brand-mark">
            <ShieldCheck size={20} />
          </div>
          <span>Social Platform</span>
        </div>

        <h1 className="page-title login-title">Đăng nhập</h1>
        <p className="page-subtitle login-subtitle">
          Sử dụng username hoặc email thành viên của bạn.
        </p>

        {error && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        )}

        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field">
            <label htmlFor="identifier">Username hoặc Email</label>
            <input
              id="identifier"
              className="input"
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              placeholder="testuser01"
              required
            />
          </div>

          <div className="field">
            <label htmlFor="password">Mật khẩu</label>
            <input
              id="password"
              type="password"
              className="input"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              required
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? <Loader2 size={18} className="spin" /> : <LogIn size={18} />}
            <span>{submitting ? 'Đang xác thực...' : 'Đăng nhập'}</span>
          </button>
        </form>

        <p className="page-subtitle login-footer">
          Chưa có tài khoản? <Link to="/register">Đăng ký ngay</Link>
        </p>
      </div>
    </div>
  );
}
