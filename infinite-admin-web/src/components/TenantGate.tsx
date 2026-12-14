import { useState } from 'react';
import { Button, Form, FormItem, Input } from 'animal-island-ui';
import { useTenant } from '@/store/tenant';

/** 注册策略：0-开放注册 */
const REGISTER_OPEN = 0;

interface TenantGateProps {
  /** 横幅文案里的动作，如「正在登录」「注册到」 */
  verb: string;
  /** 注册页传入：企业关闭注册时不渲染表单 */
  requireRegister?: boolean;
  /** 租户就绪（或未开启租户功能）后才渲染的内容：登录 / 注册表单 */
  children: React.ReactNode;
}

interface TenantCodeFormValues {
  [key: string]: unknown;
}

/**
 * 租户识别闸门 —— 登录 / 注册页的第一步。
 *
 * 租户识别发生在输入账号密码之前：
 * - 未开启租户功能：直接展示表单；
 * - 已识别出租户：顶部显示「正在登录：某企业」，再展示表单；
 * - 未识别到：先让用户输入企业代码；
 * - 企业不可用（停用 / 到期）：只展示提示，不进入认证。
 */
export default function TenantGate({ verb, requireRegister = false, children }: TenantGateProps) {
  const { status, tenant, source, error, resolveByCode, switchTenant, retry } = useTenant();
  const [submitting, setSubmitting] = useState(false);

  if (status === 'disabled') {
    return <>{children}</>;
  }

  if (status === 'loading') {
    return <div className="tenant-gate__hint">正在识别企业…</div>;
  }

  if (status === 'blocked') {
    return (
      <div className="tenant-gate__notice" role="alert">
        <p>{error ?? '无法识别企业，请稍后重试'}</p>
        <Button htmlType="button" onClick={retry}>
          重试
        </Button>
      </div>
    );
  }

  if (status === 'unresolved' || !tenant) {
    return (
      <Form
        layout="vertical"
        onFinish={(values) => void handleSubmit(values as TenantCodeFormValues)}
      >
        <p className="auth-card__intro">请先输入企业代码，确认您要登录的企业</p>
        <FormItem
          label="企业代码"
          name="code"
          rules={[
            { required: true, message: '请输入企业代码' },
            { pattern: /^[a-zA-Z0-9][a-zA-Z0-9-]{0,31}$/, message: '企业代码仅支持字母、数字和中划线' },
          ]}
        >
          <Input placeholder="例如 acme" allowClear size="large" />
        </FormItem>
        {error ? (
          <div className="tenant-gate__error" role="alert">
            {error}
          </div>
        ) : null}
        <FormItem>
          <Button type="primary" htmlType="submit" block size="large" loading={submitting}>
            继续
          </Button>
        </FormItem>
      </Form>
    );
  }

  const registerClosed = requireRegister && tenant.registerType !== REGISTER_OPEN;

  return (
    <>
      <div className="tenant-banner" role="status">
        <span className="tenant-banner__text">
          {verb}
          <strong className="tenant-banner__name">{tenant.name}</strong>
        </span>
        {source !== 'domain' ? (
          <Button type="link" size="small" htmlType="button" onClick={switchTenant}>
            切换企业
          </Button>
        ) : null}
      </div>

      {registerClosed ? (
        <div className="tenant-gate__notice" role="alert">
          <p>该企业未开放注册，请联系企业管理员创建账号。</p>
        </div>
      ) : (
        children
      )}
    </>
  );

  async function handleSubmit(values: TenantCodeFormValues) {
    setSubmitting(true);
    try {
      await resolveByCode(String(values.code ?? ''));
    } catch {
      // 错误提示已由 resolveByCode 写入 error
    } finally {
      setSubmitting(false);
    }
  }
}
