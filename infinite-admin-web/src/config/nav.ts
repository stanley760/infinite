import type { IconName } from 'animal-island-ui';

export interface NavItem {
  path: string;
  title: string;
  icon: IconName;
  /** 后端权限标识（@ss.hasPermission），为空表示始终可见 */
  permission?: string;
  /** 移动端底部标签栏优先展示 */
  tabbar?: boolean;
}

export const NAV_ITEMS: NavItem[] = [
  { path: '/', title: '工作台', icon: 'icon-map', tabbar: true },
  { path: '/system/user', title: '用户管理', icon: 'icon-chat', permission: 'system::user:query', tabbar: true },
  { path: '/system/role', title: '角色管理', icon: 'icon-variant', permission: 'system::role:query' },
  { path: '/system/menu', title: '菜单管理', icon: 'icon-design', permission: 'system::menu:query' },
  { path: '/system/dept', title: '部门管理', icon: 'icon-helicopter', permission: 'system::dept:query' },
  { path: '/system/post', title: '岗位管理', icon: 'icon-diy', permission: 'system::post:query' },
  { path: '/system/tenant', title: '租户管理', icon: 'icon-diy', permission: 'system::tenant:query' },
  { path: '/system/cache', title: '缓存监控', icon: 'icon-diy', permission: 'system::cache:query' },
  { path: '/profile', title: '个人中心', icon: 'icon-camera', tabbar: true },
];

export function findNavTitle(pathname: string): string {
  const exact = NAV_ITEMS.find((n) => n.path === pathname);
  if (exact) return exact.title;
  const prefix = NAV_ITEMS.filter((n) => n.path !== '/').sort((a, b) => b.path.length - a.path.length)
    .find((n) => pathname.startsWith(n.path));
  return prefix?.title ?? 'Infinite';
}
