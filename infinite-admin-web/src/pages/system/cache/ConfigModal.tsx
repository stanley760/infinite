import { useEffect, useState } from 'react';
import { Button, Input, Modal, Notification, Switch } from 'animal-island-ui';
import { ApiError } from '@/api/request';
import { queryCacheOverrides, resetCacheConfig, updateCacheConfig } from '@/api/cache';
import type { CacheInstanceItem } from '@/types/api';

interface Props {
  instance: CacheInstanceItem | null;
  open: boolean;
  onClose: () => void;
}

interface FormState {
  expireSeconds: string;
  cacheNullValue: boolean;
  penetrationProtect: boolean;
  protectTimeoutMs: string;
  enabled: boolean;
}

/** 参数覆盖面板（P2）：仅热更新参数；保存作用于该应用全部实例并广播同步 */
export default function ConfigModal({ instance, open, onClose }: Props) {
  const [form, setForm] = useState<FormState>({
    expireSeconds: '',
    cacheNullValue: false,
    penetrationProtect: false,
    protectTimeoutMs: '',
    enabled: true,
  });
  const [hasOverride, setHasOverride] = useState(false);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open || !instance) return;
    setLoading(true);
    setHasOverride(false);
    queryCacheOverrides(instance.appName)
      .then((list) => {
        const ov = (list ?? []).find(
          (o) => o.group === instance.groupName && o.cacheName === instance.cacheName,
        );
        setHasOverride(!!ov);
        setForm({
          expireSeconds: String(Math.round((ov?.expireMs ?? instance.expireMs ?? 0) / 1000)),
          cacheNullValue: ov?.cacheNullValue ?? false,
          penetrationProtect: ov?.penetrationProtect ?? false,
          protectTimeoutMs: ov?.penetrationProtectTimeoutMs != null ? String(ov.penetrationProtectTimeoutMs) : '',
          enabled: ov?.enabled ?? true,
        });
      })
      .catch((e) => {
        Notification.error({
          message: '覆盖清单加载失败',
          description: e instanceof ApiError ? e.message : '未知错误',
        });
      })
      .finally(() => setLoading(false));
  }, [open, instance]);

  const onSave = async () => {
    if (!instance) return;
    const seconds = Number(form.expireSeconds);
    if (!Number.isFinite(seconds) || seconds <= 0) {
      Notification.error({ message: '过期时间必须为正数（秒）' });
      return;
    }
    const timeout = form.protectTimeoutMs === '' ? undefined : Number(form.protectTimeoutMs);
    if (timeout !== undefined && (!Number.isFinite(timeout) || timeout <= 0)) {
      Notification.error({ message: '穿透保护超时必须为正数（毫秒）' });
      return;
    }
    setSaving(true);
    try {
      await updateCacheConfig({
        instanceId: instance.id,
        expireMs: Math.round(seconds * 1000),
        cacheNullValue: form.cacheNullValue,
        penetrationProtect: form.penetrationProtect,
        penetrationProtectTimeoutMs: timeout,
        enabled: form.enabled,
      });
      Notification.success({
        message: '参数已下发',
        description: '已持久化并推送节点；其余节点经广播同步，心跳兜底自愈。',
      });
      setHasOverride(true);
      onClose();
    } catch (e) {
      Notification.error({
        message: '保存失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
    } finally {
      setSaving(false);
    }
  };

  const onReset = async () => {
    if (!instance) return;
    setSaving(true);
    try {
      await resetCacheConfig(instance.id);
      Notification.success({ message: '已重置为基线', description: '覆盖已删除，节点回退注解/配置原值。' });
      setHasOverride(false);
      onClose();
    } catch (e) {
      Notification.error({
        message: '重置失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
    } finally {
      setSaving(false);
    }
  };

  const row = (label: string, control: React.ReactNode, hint?: string) => (
    <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 14 }}>
      <div style={{ width: 150, fontSize: 13, color: '#666666' }}>{label}</div>
      <div style={{ flex: 1 }}>{control}</div>
      {hint ? <div style={{ fontSize: 12, color: '#999' }}>{hint}</div> : null}
    </div>
  );

  return (
    <Modal
      open={open}
      typewriter={false}
      title={instance ? `参数配置 · ${instance.groupName}/${instance.cacheName}` : '参数配置'}
      width={620}
      onClose={onClose}
      footer={
        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
          <Button disabled={saving || !hasOverride} onClick={onReset}>
            重置为基线
          </Button>
          <Button type="primary" loading={saving} disabled={loading} onClick={onSave}>
            保存并下发
          </Button>
        </div>
      }
    >
      <div style={{ fontSize: 12, color: '#666666', marginBottom: 14 }}>
        作用于应用 <b>{instance?.appName}</b> 的全部实例 · 广播同步 + 心跳自愈 ·
        本地容量与序列化策略不可热改（不在本面板）
        {hasOverride ? ' · 当前存在覆盖' : ' · 当前无覆盖（显示基线值）'}
      </div>
      {row(
        '写入后过期（秒）',
        <Input
          value={form.expireSeconds}
          onChange={(e) => setForm({ ...form, expireSeconds: e.target.value })}
          placeholder="正整数秒"
        />,
      )}
      {row(
        '缓存 null 值',
        <Switch
          aria-label="缓存 null 值"
          checked={form.cacheNullValue}
          onChange={(v) => setForm({ ...form, cacheNullValue: v })}
        />,
        '防穿透',
      )}
      {row(
        '穿透保护',
        <Switch
          aria-label="穿透保护"
          checked={form.penetrationProtect}
          onChange={(v) => setForm({ ...form, penetrationProtect: v })}
        />,
      )}
      {row(
        '保护超时（毫秒）',
        <Input
          value={form.protectTimeoutMs}
          onChange={(e) => setForm({ ...form, protectTimeoutMs: e.target.value })}
          placeholder="留空不覆盖"
        />,
      )}
      {row(
        '启用缓存',
        <Switch
          aria-label="启用缓存"
          checked={form.enabled}
          onChange={(v) => setForm({ ...form, enabled: v })}
        />,
        '作用于该缓存全部声明方法',
      )}
    </Modal>
  );
}
