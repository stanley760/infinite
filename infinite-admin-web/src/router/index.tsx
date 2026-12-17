import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useAuth } from '@/store/auth';
import Login from '@/pages/Login';
import Register from '@/pages/Register';
import SocialLoginCallback from '@/pages/SocialLoginCallback';
import Dashboard from '@/pages/Dashboard';
import Profile from '@/pages/Profile';
import UserPage from '@/pages/system/UserPage';
import RolePage from '@/pages/system/RolePage';
import MenuPage from '@/pages/system/MenuPage';
import DeptPage from '@/pages/system/DeptPage';
import PostPage from '@/pages/system/PostPage';
import TenantPage from '@/pages/system/TenantPage';
import CachePage from '@/pages/system/CachePage';
import AdminLayout from '@/layouts/AdminLayout';

function RequireAuth({ children }: { children: ReactNode }) {
  const { auth } = useAuth();
  const location = useLocation();
  if (!auth) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  }
  return <>{children}</>;
}

function GuestOnly({ children }: { children: ReactNode }) {
  const { auth } = useAuth();
  if (auth) {
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
}

/** 路由级权限守卫：无权限直接访问 URL 时重定向回工作台（菜单隐藏之外的第二层前端拦截） */
function RequirePermission({ permission, children }: { permission: string; children: ReactNode }) {
  const { ready, hasPermission } = useAuth();
  if (!ready) {
    return null;
  }
  if (!hasPermission(permission)) {
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
}

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<GuestOnly><Login /></GuestOnly>} />
      <Route path="/register" element={<GuestOnly><Register /></GuestOnly>} />
      {/* 三方登录回调（各平台 redirect-uri 指向 /social-login/:type） */}
      <Route path="/social-login/:type" element={<SocialLoginCallback />} />

      <Route
        path="/"
        element={
          <RequireAuth>
            <AdminLayout />
          </RequireAuth>
        }
      >
        <Route index element={<Dashboard />} />
        <Route path="system/user" element={<UserPage />} />
        <Route path="system/role" element={<RolePage />} />
        <Route path="system/menu" element={<MenuPage />} />
        <Route path="system/dept" element={<DeptPage />} />
        <Route path="system/post" element={<PostPage />} />
        <Route path="system/tenant" element={<TenantPage />} />
        <Route
          path="system/cache"
          element={
            <RequirePermission permission="system::cache:query">
              <CachePage />
            </RequirePermission>
          }
        />
        <Route path="profile" element={<Profile />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
