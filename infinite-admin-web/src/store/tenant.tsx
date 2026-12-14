import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { resolveTenant } from '@/api/tenant';
import { ApiError } from '@/api/request';
import type { TenantInfo } from '@/types/api';
import { clearTenant, getTenant, saveTenant } from './tenantStorage';

/**
 * 租户识别状态
 * - loading：正在识别
 * - disabled：后端未开启租户功能，登录 / 注册无需识别租户
 * - resolved：已识别出租户，可以登录 / 注册
 * - unresolved：未识别到（共享域名、链接未带企业代码），需要用户输入企业代码
 * - blocked：按访问域名识别到的租户不可用（停用 / 到期），不进入认证
 */
export type TenantStatus = 'loading' | 'disabled' | 'resolved' | 'unresolved' | 'blocked';

/** 租户的识别来源：domain-访问域名；link-链接参数 tenant=企业代码；code-用户输入的企业代码 */
export type TenantSource = 'domain' | 'link' | 'code';

/** 租户识别接口「未找到」的错误码（与后端 TenantException 对齐），其余错误视为租户不可用 */
const CODE_TENANT_NOT_FOUND = 4020;
const CODE_DOMAIN_NOT_FOUND = 4021;

interface TenantState {
  status: TenantStatus;
  tenant: TenantInfo | null;
  source: TenantSource | null;
  /** 识别失败时的提示（企业不存在 / 已停用 / 网络异常等） */
  error: string | null;
  /** 按企业代码识别租户；失败时抛出 ApiError 并更新 error */
  resolveByCode: (code: string) => Promise<void>;
  /** 退出当前企业，回到输入企业代码这一步 */
  switchTenant: () => void;
  /** 重新识别（按访问域名、链接参数、上次使用的企业代码） */
  retry: () => void;
}

const TenantContext = createContext<TenantState | null>(null);

function isNotFound(error: unknown): boolean {
  return error instanceof ApiError && (error.code === CODE_TENANT_NOT_FOUND || error.code === CODE_DOMAIN_NOT_FOUND);
}

export function TenantProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<TenantStatus>('loading');
  const [tenant, setTenant] = useState<TenantInfo | null>(() => getTenant());
  const [source, setSource] = useState<TenantSource | null>(null);
  const [error, setError] = useState<string | null>(null);

  const apply = useCallback((next: TenantInfo, from: TenantSource) => {
    saveTenant(next);
    setTenant(next);
    setSource(from);
    setError(null);
    setStatus('resolved');
  }, []);

  const bootstrap = useCallback(async () => {
    setStatus('loading');
    setError(null);

    // 1. 访问域名能识别出租户（企业专属子域名 / 自定义域名）：直接进入认证，不可切换企业
    try {
      const byDomain = await resolveTenant({ domain: window.location.hostname });
      if (!byDomain.tenantEnabled) {
        clearTenant();
        setTenant(null);
        setStatus('disabled');
        return;
      }
      if (byDomain.tenant) {
        apply(byDomain.tenant, 'domain');
        return;
      }
    } catch (e) {
      // 域名识别到的租户不可用，或识别服务异常：不进入认证，提示后可重试
      setStatus('blocked');
      setError(e instanceof ApiError ? e.message : '无法识别企业，请稍后重试');
      return;
    }

    // 2. 链接携带的企业代码（邀请链接）优先，其次是上次使用的企业的代码
    const linkCode = new URLSearchParams(window.location.search).get('tenant');
    const code = linkCode || getTenant()?.code;
    if (code) {
      try {
        const resp = await resolveTenant({ code });
        if (resp.tenant) {
          apply(resp.tenant, linkCode ? 'link' : 'code');
          return;
        }
      } catch (e) {
        // 链接或本地记录的企业已不存在 / 不可用：清掉记录，让用户重新输入
        clearTenant();
        setTenant(null);
        if (!isNotFound(e)) setError(e instanceof ApiError ? e.message : '无法识别企业，请稍后重试');
      }
    }

    // 3. 未识别到：登录页进入「输入企业代码」这一步
    setStatus('unresolved');
  }, [apply]);

  useEffect(() => {
    void bootstrap();
  }, [bootstrap]);

  const resolveByCode = useCallback(
    async (rawCode: string) => {
      const code = rawCode.trim();
      try {
        const resp = await resolveTenant({ code });
        if (!resp.tenant) throw new ApiError(CODE_TENANT_NOT_FOUND, '企业代码不存在，请检查后重试');
        apply(resp.tenant, 'code');
      } catch (e) {
        setError(e instanceof ApiError ? e.message : '识别企业失败，请稍后重试');
        throw e;
      }
    },
    [apply],
  );

  const switchTenant = useCallback(() => {
    clearTenant();
    setTenant(null);
    setSource(null);
    setError(null);
    setStatus('unresolved');
  }, []);

  const value = useMemo<TenantState>(
    () => ({ status, tenant, source, error, resolveByCode, switchTenant, retry: bootstrap }),
    [status, tenant, source, error, resolveByCode, switchTenant, bootstrap],
  );

  return <TenantContext.Provider value={value}>{children}</TenantContext.Provider>;
}

export function useTenant(): TenantState {
  const ctx = useContext(TenantContext);
  if (!ctx) throw new Error('useTenant 必须在 <TenantProvider> 内使用');
  return ctx;
}
