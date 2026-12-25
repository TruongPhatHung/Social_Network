import { useEffect } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { Newspaper,  Users,  Compass, LogOut, Settings, ShieldCheck, User } from 'lucide-react';
import { useAuthStore } from '../stores/authStore';
import { authService } from '../services/authService';
import { userService } from '../services/userService';
import './AppLayout.css';

export function AppLayout() {
  const { username, accountId, refreshToken, profile, setProfile, clearSession } = useAuthStore();
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => {
    let active = true;
    userService.getMyProfile()
      .then((data) => {
        if (!active) return;
        setProfile(data);
        if (!data.onboardingCompleted && location.pathname !== '/onboarding') {
          navigate('/onboarding', { replace: true });
        }
      })
      .catch(() => {
        // apiClient da xu ly refresh/clearSession neu 401
      });
    return () => {
      active = false;
    };
  }, [setProfile, navigate, location.pathname]);

  async function handleLogout() {
    try {
      await authService.logout(refreshToken);
    } catch {
      // Bo qua loi mang khi dang xuat cuc bo
    } finally {
      clearSession();
      navigate('/login', { replace: true });
    }
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand sidebar-brand">
          <div className="brand-mark">
            <ShieldCheck size={20} />
          </div>
          <span>Social Platform</span>
        </div>

        <nav className="nav-list" aria-label="Điều hướng chính">
          <NavLink to="/feed" className={({ isActive }) => 'nav-item' + (isActive ? ' active' : '')}>
            <Newspaper size={18} />
            <span>Bảng tin</span>
          </NavLink>
          <NavLink
            to="/profile"
            className={({ isActive }) => 'nav-item' + (isActive ? ' active' : '')}
          >
            <User size={20} />
            <span>Hồ sơ cá nhân</span>
          </NavLink>

          <NavLink to="/friends" className={({ isActive }) => 'nav-item' + (isActive ? ' active' : '')}>
            <Users size={18} />
            <span>Bạn bè</span>
          </NavLink>
          <NavLink
            to="/settings"
            className={({ isActive }) => 'nav-item' + (isActive ? ' active' : '')}
          >
            <Settings size={20} />
            <span>Cài đặt & Quyền riêng tư</span>
          </NavLink>

          <NavLink
            to="/onboarding"
            className={({ isActive }) => 'nav-item' + (isActive ? ' active' : '')}
          >
            <Compass size={20} />
            <span>Onboarding hồ sơ</span>
          </NavLink>
        </nav>

        <div className="sidebar-footer">
          <div className="user-chip">
            <div className="user-chip-name">{profile?.displayName || username}</div>
            <div className="user-chip-handle">@{username}</div>
            {accountId && (
              <div className="user-chip-id" title={accountId}>
                ID: {accountId}
              </div>
            )}
          </div>
          <button type="button" className="btn btn-danger-ghost" onClick={handleLogout}>
            <LogOut size={18} />
            <span>Đăng xuất</span>
          </button>
        </div>
      </aside>

      <main className="main-content">
        <Outlet />
      </main>
    </div>
  );
}
