import { useMemo, useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Button,
  Drawer,
  Icon,
  Loading,
  Notification,
} from 'animal-island-ui';
import { NAV_ITEMS, findNavTitle, type NavItem } from '@/config/nav';
import { useAuth } from '@/store/auth';
import { usePlatform } from '@/hooks/usePlatform';

export default function AdminLayout() {
  const { isMobile } = usePlatform();
  const { auth, ready, permissionInfo, logout, hasPermission } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);
  // PC 侧栏折叠态：收起后仅显示图标，点击 header 汉堡按钮切换
  const [collapsed, setCollapsed] = useState(false);

  const visibleNavs = useMemo<NavItem[]>(() => {
    return NAV_ITEMS.filter((item) => hasPermission(item.permission));
  }, [hasPermission]);

  const tabbarNavs = useMemo(() => visibleNavs.filter((n) => n.tabbar), [visibleNavs]);

  const handleLogout = async () => {
    await logout();
    Notification.info({ message: '已离开小岛', description: '期待你下次回来玩！' });
    navigate('/login', { replace: true });
  };

  if (!auth) {
    // 由路由守卫处理跳转，这里仅兜底
    return null;
  }

  if (!ready) {
    return (
      <div style={{ minHeight: '100vh', position: 'relative' }}>
        <Loading active />
      </div>
    );
  }

  const nickname = permissionInfo?.user?.nickname || permissionInfo?.user?.username || '岛民';
  const pageTitle = findNavTitle(location.pathname);

  const renderNavItem = (item: NavItem, active: boolean) => (
    <Link
      key={item.path}
      to={item.path}
      className={`admin-nav-item ${active ? 'admin-nav-item--active' : ''}`}
      title={item.title}
    >
      <Icon name={item.icon} size={22} />
      <span className="admin-nav-item__label">{item.title}</span>
    </Link>
  );

  const renderTabbarItem = (item: NavItem, active: boolean) => (
    <Link
      key={item.path}
      to={item.path}
      className={`admin-tabbar__item ${active ? 'admin-tabbar__item--active' : ''}`}
    >
      <Icon name={item.icon} size={24} />
      <span className="admin-tabbar__item-label">{item.title}</span>
    </Link>
  );

  // ==================== 移动端布局 (App / 小程序 web-view / 手机浏览器) ====================
  if (isMobile) {
    return (
      <div className="admin-shell">
        <header className="admin-mobile-header">
          <div className="admin-mobile-header__brand">
            <Icon name="icon-map" size={26} />
            Infinite
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span style={{ fontSize: 13, fontWeight: 700 }}>{nickname}</span>
            <Button size="small" onClick={handleLogout}>
              离岛
            </Button>
          </div>
        </header>

        <main className="admin-mobile-body">
          <Outlet />
        </main>

        <nav className="admin-tabbar">
          {tabbarNavs.map((item) => renderTabbarItem(item, item.path === '/' ? location.pathname === '/' : location.pathname.startsWith(item.path)))}
          <button
            type="button"
            className="admin-tabbar__item"
            onClick={() => setMenuOpen(true)}
            aria-label="更多菜单"
          >
            <Icon name="icon-shopping" size={24} />
            <span className="admin-tabbar__item-label">更多</span>
          </button>
        </nav>

        <Drawer
          open={menuOpen}
          title="全部功能"
          placement="right"
          width="76vw"
          onClose={() => setMenuOpen(false)}
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
            {visibleNavs.map((item) =>
              renderNavItem(item, item.path === '/' ? location.pathname === '/' : location.pathname.startsWith(item.path)),
            )}
          </div>
        </Drawer>
      </div>
    );
  }

  // ==================== PC 布局 ====================
  return (
    <div className="admin-shell">
      <div className="admin-shell__body">
        <aside className={`admin-sidebar ${collapsed ? 'admin-sidebar--collapsed' : ''}`}>
          <div className="admin-sidebar__brand-row">
            <Link to="/" className="admin-sidebar__brand" title="Infinite · Admin">
              <Icon name="icon-map" size={30} bounce />
              <span className="admin-sidebar__brand-text">Infinite · Admin</span>
            </Link>
            <button
              type="button"
              className={`admin-sidebar__collapse ${collapsed ? 'admin-sidebar__collapse--collapsed' : ''}`}
              onClick={() => setCollapsed((v) => !v)}
              aria-label={collapsed ? '展开侧栏' : '收起侧栏'}
              aria-expanded={!collapsed}
            >
              <span className="admin-sidebar__collapse-icon" />
            </button>
          </div>
          <nav className="admin-sidebar__nav">
            {visibleNavs.map((item) =>
              renderNavItem(item, item.path === '/' ? location.pathname === '/' : location.pathname.startsWith(item.path)),
            )}
          </nav>
        </aside>

        <div className="admin-main">
          <header className="admin-header">
            <div className="admin-header__title">
              <Icon name="icon-critterpedia" size={24} />
              {pageTitle}
            </div>
            <div className="admin-header__actions">
              <div className="admin-header__user">
                <Icon name="icon-camera" size={22} />
                {nickname}
              </div>
              <Button size="small" onClick={handleLogout}>
                退出登录
              </Button>
            </div>
          </header>
          <main className="admin-content">
            <Outlet />
          </main>
        </div>
      </div>
    </div>
  );
}
