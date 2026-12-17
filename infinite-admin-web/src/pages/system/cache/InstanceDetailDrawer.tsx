import { useCallback, useEffect, useState } from 'react';
import { Button, Drawer, Loading, Notification, Radio, Table, Tag, type TableColumn } from 'animal-island-ui';
import { ApiError } from '@/api/request';
import { queryCacheInstanceDetail, queryCacheStatHistory } from '@/api/cache';
import type {
  CacheInstanceDetail,
  CacheInstanceItem,
  CacheMethodDeclare,
  CacheStatHistoryPoint,
  CacheStatItem,
} from '@/types/api';
import StatChart from './StatChart';
import ConfigModal from './ConfigModal';
import { formatTtl, toLocalIso } from './format';
import { useAuth } from '@/store/auth';

interface Props {
  instance: CacheInstanceItem | null;
  open: boolean;
  onClose: () => void;
  onBrowseKeys: (instance: CacheInstanceItem) => void;
}

type Range = '1h' | '24h';

const RANGE_MS: Record<Range, number> = { '1h': 3600_000, '24h': 24 * 3600_000 };

/** 实例详情抽屉：配置 + 指标曲线（近1h/24h）+ 当前窗口指标表 + 方法声明 */
export default function InstanceDetailDrawer({ instance, open, onClose, onBrowseKeys }: Props) {
  const { hasPermission } = useAuth();
  const [configOpen, setConfigOpen] = useState(false);
  const [detail, setDetail] = useState<CacheInstanceDetail | null>(null);
  const [history, setHistory] = useState<CacheStatHistoryPoint[]>([]);
  const [range, setRange] = useState<Range>('1h');
  const [loading, setLoading] = useState(false);

  const fetchAll = useCallback(
    async (r: Range) => {
      if (!instance) return;
      setLoading(true);
      try {
        const end = new Date();
        const start = new Date(end.getTime() - RANGE_MS[r]);
        const [d, h] = await Promise.all([
          queryCacheInstanceDetail(instance.id),
          queryCacheStatHistory({
            appName: instance.appName,
            instanceId: instance.instanceId,
            groupName: instance.groupName,
            cacheName: instance.cacheName,
            startTime: toLocalIso(start),
            endTime: toLocalIso(end),
          }),
        ]);
        setDetail(d);
        setHistory(h);
      } catch (e) {
        Notification.error({
          message: '缓存详情加载失败',
          description: e instanceof ApiError ? e.message : '未知错误',
        });
      } finally {
        setLoading(false);
      }
    },
    [instance],
  );

  useEffect(() => {
    if (open && instance) {
      setDetail(null);
      setHistory([]);
      fetchAll(range);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, instance]);

  const onRangeChange = (value: string | number) => {
    const r = value as Range;
    setRange(r);
    fetchAll(r);
  };

  const statColumns: TableColumn<CacheStatItem>[] = [
    { title: '缓存', dataIndex: 'cacheName' },
    { title: '命中', dataIndex: 'getHitCount' },
    { title: '未命中', dataIndex: 'getMissCount' },
    {
      title: '命中率',
      render: (_: unknown, record: CacheStatItem) => `${(record.hitRate * 100).toFixed(1)}%`,
    },
    {
      title: 'QPS',
      render: (_: unknown, record: CacheStatItem) => record.qps.toFixed(1),
    },
    {
      title: '平均Get(ms)',
      render: (_: unknown, record: CacheStatItem) => record.avgGetTime.toFixed(2),
    },
  ];

  const methodColumns: TableColumn<CacheMethodDeclare>[] = [
    { title: '方法', dataIndex: 'method' },
    { title: 'Key 表达式', dataIndex: 'keyExpression' },
    {
      title: 'TTL',
      render: (_: unknown, record: CacheMethodDeclare) => formatTtl(record.expireMs),
    },
    { title: '类型', dataIndex: 'cacheType' },
    {
      title: '启用',
      render: (_: unknown, record: CacheMethodDeclare) =>
        record.enabled ? <Tag color="app-green" size="small">是</Tag> : <Tag size="small">否</Tag>,
    },
  ];

  const info = detail ?? instance;

  return (
    <>
    <Drawer
      open={open}
      title={instance ? `缓存详情 · ${instance.groupName}/${instance.cacheName}` : '缓存详情'}
      width={760}
      onClose={onClose}
      footer={
        instance ? (
          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
            {hasPermission('system::cache:update') ? (
              <Button onClick={() => setConfigOpen(true)}>参数配置</Button>
            ) : null}
            <Button type="primary" onClick={() => onBrowseKeys(instance)}>
              浏览 Key
            </Button>
          </div>
        ) : null
      }
    >
      {loading ? <Loading active /> : null}
      <div>
        {info && (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '6px 16px', fontSize: 13, marginBottom: 16 }}>
            <div>应用：{info.appName}</div>
            <div>实例：{info.instanceId}</div>
            <div>类型：{info.cacheType}</div>
            <div>客户端：{info.clientType ?? '—'}</div>
            <div>Key 前缀：{info.keyPrefix ?? '—'}</div>
            <div>TTL：{formatTtl(info.expireMs)}</div>
          </div>
        )}

        <div style={{ marginBottom: 8 }}>
          <Radio
            options={[
              { value: '1h', label: '近 1 小时' },
              { value: '24h', label: '近 24 小时' },
            ]}
            value={range}
            onChange={onRangeChange}
          />
        </div>

        {/* 双指标不同量纲 → 两个单轴小倍数图，颜色固定分配 */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16, marginBottom: 16 }}>
          <StatChart
            title="命中率 (%)"
            color="#257de0"
            points={history.map((p) => ({ t: new Date(p.statEnd).getTime(), v: p.hitRate * 100 }))}
            formatValue={(v) => `${v.toFixed(0)}%`}
          />
          <StatChart
            title="Get QPS"
            color="#f47230"
            points={history.map((p) => ({ t: new Date(p.statEnd).getTime(), v: p.qps }))}
            formatValue={(v) => v.toFixed(0)}
          />
        </div>

        <div style={{ fontSize: 13, color: '#666666', margin: '12px 0 6px' }}>当前统计窗口（瞬时值）</div>
        <Table
          columns={statColumns as unknown as TableColumn[]}
          dataSource={(detail?.currentStats ?? []) as unknown as Record<string, unknown>[]}
          rowKey="cacheName"
        />

        <div style={{ fontSize: 13, color: '#666666', margin: '16px 0 6px' }}>声明方法（注解元数据）</div>
        <Table
          columns={methodColumns as unknown as TableColumn[]}
          dataSource={(detail?.declareMethods ?? []) as unknown as Record<string, unknown>[]}
          rowKey="method"
        />
      </div>
    </Drawer>
    <ConfigModal instance={instance} open={configOpen} onClose={() => setConfigOpen(false)} />
    </>
  );
}
