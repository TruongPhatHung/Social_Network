import { Link, Navigate } from 'react-router-dom';
import { ArrowRight, Lock, ShieldCheck, SlidersHorizontal, Users } from 'lucide-react';
import { useAuthStore } from '../stores/authStore';
import './LandingPage.css';

export function LandingPage() {
  const accessToken = useAuthStore((s) => s.accessToken);
  if (accessToken) {
    return <Navigate to="/profile" replace />;
  }

  return (
    <div className="landing-page">
      <header className="landing-topbar">
        <div className="brand">
          <div className="brand-mark">
            <ShieldCheck size={20} />
          </div>
          <span>Social Platform</span>
        </div>
        <div className="landing-topbar-actions">
          <Link to="/login" className="btn btn-secondary">Đăng nhập</Link>
          <Link to="/register" className="btn btn-primary">Đăng ký</Link>
        </div>
      </header>

      <section className="landing-hero">
        <span className="badge badge-public landing-badge">
          <Lock size={14} />
          <span>Chính sách truy cập: Bắt buộc đăng nhập</span>
        </span>

        <h1 className="landing-title">
          Không gian kết nối có kiểm soát quyền riêng tư rõ ràng
        </h1>
        <p className="landing-desc">
          Khách chưa đăng nhập chỉ xem được trang giới thiệu và xác thực. Mọi hồ sơ, bài viết và tương tác chỉ hiển thị cho thành viên đã đăng nhập theo đúng quyền riêng tư đã thiết lập.
        </p>

        <div className="landing-actions">
          <Link to="/register" className="btn btn-primary">
            <span>Tạo tài khoản thành viên</span>
            <ArrowRight size={18} />
          </Link>
          <Link to="/login" className="btn btn-secondary">
            <span>Đã có tài khoản? Đăng nhập</span>
          </Link>
        </div>

        <div className="landing-features">
          <div className="card">
            <Lock size={22} color="#2563eb" />
            <h3 className="landing-feature-title">Bảo vệ API đa lớp</h3>
            <p className="page-subtitle">Xác thực JWT ở cả API Gateway và từng microservice nghiệp vụ.</p>
          </div>
          <div className="card">
            <SlidersHorizontal size={22} color="#2563eb" />
            <h3 className="landing-feature-title">Quyền riêng tư chi tiết</h3>
            <p className="page-subtitle">Chủ động chọn mức hiển thị hồ sơ, ngày sinh và chính sách liên hệ.</p>
          </div>
          <div className="card">
            <Users size={22} color="#2563eb" />
            <h3 className="landing-feature-title">Đồng bộ Web & Mobile</h3>
            <p className="page-subtitle">Dùng chung một tài khoản và hồ sơ qua API Gateway duy nhất.</p>
          </div>
        </div>
      </section>
    </div>
  );
}
