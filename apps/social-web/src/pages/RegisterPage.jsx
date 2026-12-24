import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, Loader2, ShieldCheck, UserPlus } from 'lucide-react';
import { authService } from '../services/authService';
import { ApiClientError } from '../services/apiClient';
import { useAuthStore } from '../stores/authStore';
import './RegisterPage.css';

export function RegisterPage() {
  const [email, setEmail] = useState('');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  const setSession = useAuthStore((s) => s.setSession);
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setFieldErrors({});
    setSubmitting(true);
    try {
      const auth = await authService.register(email.trim(), username.trim(), password);
      setSession(auth);
      navigate('/onboarding', { replace: true });
    } catch (err) {
      if (err instanceof ApiClientError) {
        setError(err.message);
        if (err.details) setFieldErrors(err.details);
      } else {
        setError('Không thể đăng ký tài khoản lúc này');
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="register-page">
      <div className="register-card">
        <div className="brand register-brand">
          <div className="brand-mark">
            <ShieldCheck size={20} />
          </div>
          <span>Social Platform</span>
        </div>

        <h1 className="page-title register-title">Tạo tài khoản</h1>
        <p className="page-subtitle register-subtitle">
          Sau khi đăng ký, bạn sẽ hoàn thiện hồ sơ ở bước Onboarding.
        </p>

        {error && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={18} />
            <div>
              <div>{error}</div>
              {Object.entries(fieldErrors).map(([key, msg]) => (
                <div key={key} className="register-field-error">
                  {key}: {msg}
                </div>
              ))}
            </div>
          </div>
        )}

        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field">
            <label htmlFor="email">Email</label>
            <input
              id="email"
              type="email"
              className="input"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="ban@example.com"
              required
            />
          </div>

          <div className="field">
            <label htmlFor="username">Username</label>
            <input
              id="username"
              className="input"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="member03"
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
              placeholder="Tối thiểu 8 ký tự"
              required
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? <Loader2 size={18} className="spin" /> : <UserPlus size={18} />}
            <span>{submitting ? 'Đang tạo tài khoản...' : 'Đăng ký'}</span>
          </button>
        </form>

        <p className="page-subtitle register-footer">
          Đã có tài khoản? <Link to="/login">Đăng nhập</Link>
        </p>
      </div>
    </div>
  );
}
