import { useCallback, useEffect, useState } from 'react';
import { Button, Card, Input, Modal, Notification, Radio, Select, Table, Tag, type TableColumn } from 'animal-island-ui';
import { ApiError } from '@/api/request';
import {
  approveCacheNamespace,
  disableCacheNamespace,
  enableCacheNamespace,
  queryCacheGovernanceMode,
  queryCacheNamespaces,
  rejectCacheNamespace,
  setCacheGovernanceMode,
} from '@/api/cache';
import type { CacheNamespaceItem } from '@/types/api';
import { useAuth } from '@/store/auth';
import { formatDateTime } from '@/utils/format';

const ALL = '__all__';

const STATUS_META: Record<number, { label: string; color: 'app-yellow' | 'app-green' | 'app-red' | 'default' }> = {
  0: { label: '待审批', color: 'app-yellow' },
  1: { label: '已批准', color: 'app-green' },
  2: { label: '已拒绝', color: 'app-red' },
  3: { label: '已禁用', color: 'default' },
};

interface Props {
  apps: string[];
}

/** 审批工作台（P3）：命名空间状态机 + 应用级治理模式切换 */
export default function ApprovalPanel({ apps }: Props) {
  const { hasPermission } = useAuth();
  const canApprove = hasPermission('system::cache:approve');

  const [appFilter, setAppFilter] = useState(ALL);
  const [rows, setRows] = useState<CacheNamespaceItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [mode, setMode] = useState<string>('OBSERVE');
  const [modeLoading, setModeLoading] = useState(false);

  const [rejectTarget, setRejectTarget] = useState<CacheNamespaceItem | null>(null);
  const [rejectRemark, setRejectRemark] = useState('');
  const [saving, setSaving] = useState(false);

  const fetchRows = useCallback(async (app: string) => {
    setLoading(true);
    try {
      setRows(await queryCacheNamespaces(app === ALL ? undefined : app));
    } catch (e) {
      Notification.error({
        message: '审批清单加载失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchRows(appFilter);
    if (appFilter !== ALL) {
      setModeLoading(true);
      queryCacheGovernanceMode(appFilter)
        .then((m) => setMode(m || 'OBSERVE'))
        .catch(() => setMode('OBSERVE'))
        .finally(() => setModeLoading(false));
    }
  }, [appFilter, fetchRows]);

  const act = async (fn: () => Promise<boolean>, okMsg: string) => {
    setSaving(true);
    try {
      await fn();
      Notification.success({ message: okMsg });
      fetchRows(appFilter);
    } catch (e) {
      Notification.error({
        message: '操作失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
    } finally {
      setSaving(false);
    }
  };

  const onModeChange = async (value: string | number) => {
    const next = String(value);
    if (next === mode || appFilter === ALL) return;
    setModeLoading(true);
    try {
      await setCacheGovernanceMode(appFilter, next);
      setMode(next);
      Notification.success({
        message: `治理模式已切换为 ${next}`,
        description:
          next === 'ENFORCE'
            ? '强制模式：未批准命名空间将绕过缓存直查业务。已推送节点并广播同步。'
            : '观察模式：未批准命名空间仅告警不拦截。',
      });
    } catch (e) {
      Notification.error({
        message: '模式切换失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
    } finally {
      setModeLoading(false);
    }
  };

  const onRejectConfirm = async () => {
    if (!rejectTarget) return;
    if (!rejectRemark.trim()) {
      Notification.error({ message: '拒绝理由不能为空' });
      return;
    }
    await act(() => rejectCacheNamespace(rejectTarget.id, rejectRemark.trim()), '已拒绝');
    setRejectTarget(null);
    setRejectRemark('');
  };

  const columns: TableColumn<CacheNamespaceItem>[] = [
    { title: '应用', dataIndex: 'appName', width: 130 },
    {
      title: '命名空间',
      render: (_: unknown, r: CacheNamespaceItem) => `${r.groupName}/${r.cacheName}`,
    },
    {
      title: '审批状态',
      width: 100,
      render: (_: unknown, r: CacheNamespaceItem) => (
        <Tag size="small" color={STATUS_META[r.status]?.color ?? 'default'}>
          {STATUS_META[r.status]?.label ?? r.status}
        </Tag>
      ),
    },
    { title: '备注/拒绝理由', dataIndex: 'remark' },
    {
      title: '审批时间',
      width: 150,
      render: (_: unknown, r: CacheNamespaceItem) =>
        r.approveTime ? formatDateTime(r.approveTime) : '—',
    },
    {
      title: '操作',
      width: 220,
      render: (_: unknown, r: CacheNamespaceItem) =>
        canApprove ? (
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {r.status !== 1 ? (
              <Button size="small" disabled={saving} onClick={() => act(() => approveCacheNamespace(r.id), '已批准')}>
                批准
              </Button>
            ) : null}
            {r.status !== 2 ? (
              <Button
                size="small"
                disabled={saving}
                onClick={() => {
                  setRejectTarget(r);
                  setRejectRemark('');
                }}
              >
                拒绝
              </Button>
            ) : null}
            {r.status === 1 ? (
              <Button size="small" disabled={saving} onClick={() => act(() => disableCacheNamespace(r.id), '已禁用')}>
                禁用
              </Button>
            ) : null}
            {r.status === 3 ? (
              <Button size="small" disabled={saving} onClick={() => act(() => enableCacheNamespace(r.id), '已启用')}>
                启用
              </Button>
            ) : null}
          </div>
        ) : (
          <span style={{ fontSize: 12, color: '#999' }}>无审批权限</span>
        ),
    },
  ];

  return (
    <div>
      <Card style={{ marginBottom: 12 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, alignItems: 'center' }}>
          <Select
            aria-label="应用"
            options={[{ key: ALL, label: '全部应用' }, ...apps.map((a) => ({ key: a, label: a }))]}
            value={appFilter}
            onChange={setAppFilter}
          />
          {appFilter !== ALL ? (
            <>
              <span style={{ fontSize: 13, color: '#666666' }}>治理模式：</span>
              <Radio
                options={[
                  { value: 'OBSERVE', label: '观察（只告警）' },
                  { value: 'ENFORCE', label: '强制（未批准绕过缓存）' },
                ]}
                value={mode}
                onChange={onModeChange}
                disabled={!canApprove || modeLoading}
              />
            </>
          ) : (
            <span style={{ fontSize: 12, color: '#999' }}>选择应用后可切换治理模式</span>
          )}
          {!canApprove ? (
            <span style={{ fontSize: 12, color: '#999' }}>当前账号无审批权限（system::cache:approve）</span>
          ) : null}
        </div>
      </Card>
      <Card>
        <Table
          columns={columns as unknown as TableColumn[]}
          dataSource={rows as unknown as Record<string, unknown>[]}
          rowKey="id"
          loading={loading}
          scroll={{ x: 900 }}
          emptyText="暂无命名空间（应用开启治理后启动/心跳自动注册）"
        />
      </Card>

      <Modal
        open={!!rejectTarget}
        typewriter={false}
        title={rejectTarget ? `拒绝 · ${rejectTarget.groupName}/${rejectTarget.cacheName}` : '拒绝'}
        width={520}
        onClose={() => setRejectTarget(null)}
        footer={
          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
            <Button onClick={() => setRejectTarget(null)}>取消</Button>
            <Button type="primary" loading={saving} onClick={onRejectConfirm}>
              确认拒绝
            </Button>
          </div>
        }
      >
        <div style={{ fontSize: 13, color: '#666666', marginBottom: 8 }}>拒绝理由（必填，将记录审计）</div>
        <Input value={rejectRemark} onChange={(e) => setRejectRemark(e.target.value)} placeholder="如：key 设计不符合规范 / 容量评估不足" />
      </Modal>
    </div>
  );
}
