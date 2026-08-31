import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import type { AuthLoginResp, AuthPermissionInfo, PermissionMenuVO } from '@/types/api';
import { getPermissionInfo, logout as apiLogout } from '@/api/auth';
import { getToken, saveAuth, clearAuth } from './token';
import { setUnauthorizedHandler } from '@/api/request';

interface AuthState {
  /** 已登录且权限信息加载完成 */
  ready: boolean;
  auth: AuthLoginResp | null;
  permissionInfo: AuthPermissionInfo | null;
  login: (auth: AuthLoginResp) => void;
  logout: () => Promise<void>;
  refreshPermissionInfo: () => Promise<void>;
  hasPermission: (permission?: string) => boolean;
  hasRole: (code: string) => boolean;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [auth, setAuth] = useState<AuthLoginResp | null>(() => getToken());
  const [permissionInfo, setPermissionInfo] = useState<AuthPermissionInfo | null>(null);
  const [ready, setReady] = useState(false);

  const doLogout = useCallback(async () => {
    try {
      await apiLogout();
    } catch {
      // 注销失败也强制清理本地会话
    }
    clearAuth();
    setAuth(null);
    setPermissionInfo(null);
    setReady(false);
  }, []);

  // 401 回调：清空本地会话（路由守卫会跳转登录页）
  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearAuth();
      setAuth(null);
      setPermissionInfo(null);
    });
    return () => setUnauthorizedHandler(null);
  }, []);

  // 已有令牌时加载权限信息
  useEffect(() => {
    let cancelled = false;
    if (!auth) {
      setReady(false);
      return;
    }
    setReady(false);
    getPermissionInfo()
      .then((info) => {
        if (!cancelled) {
          setPermissionInfo(info);
          setReady(true);
        }
      })
      .catch(() => {
        if (!cancelled) {
          clearAuth();
          setAuth(null);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [auth]);

  const login = useCallback((next: AuthLoginResp) => {
    saveAuth(next);
    setAuth(next);
  }, []);

  const refreshPermissionInfo = useCallback(async () => {
    const info = await getPermissionInfo();
    setPermissionInfo(info);
  }, []);

  const hasPermission = useCallback(
    (permission?: string) => {
      if (!permission) return true;
      const perms = permissionInfo?.permissions ?? [];
      if (perms.length === 0) return true; // 后端未返回权限集时不做前端拦截
      return perms.includes('*:*:*') || perms.includes(permission);
    },
    [permissionInfo],
  );

  const hasRole = useCallback(
    (code: string) => (permissionInfo?.roles ?? []).includes(code),
    [permissionInfo],
  );

  const value = useMemo<AuthState>(
    () => ({ ready, auth, permissionInfo, login, logout: doLogout, refreshPermissionInfo, hasPermission, hasRole }),
    [ready, auth, permissionInfo, login, doLogout, refreshPermissionInfo, hasPermission, hasRole],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth 必须在 <AuthProvider> 内使用');
  return ctx;
}

/** 从后端菜单树中提取全部叶子路由（可见菜单） */
export function collectMenuPaths(menus: PermissionMenuVO[] = []): string[] {
  const paths: string[] = [];
  const walk = (nodes: PermissionMenuVO[]) => {
    for (const node of nodes) {
      if (node.visible === false) continue;
      if (node.path) paths.push(node.path);
      if (node.children?.length) walk(node.children);
    }
  };
  walk(menus);
  return paths;
}
