import { useCallback, useEffect, useState } from 'react';
import { Button, Card, Input, Notification, Pagination, Select, Table, Tabs, Tag, Title, type TableColumn } from 'animal-island-ui';
import { ApiError } from '@/api/request';
import { queryCacheApps, queryCacheInstancePage, queryCacheNamespaces } from '@/api/cache';
import type { CacheInstanceItem, CacheNamespaceItem } from '@/types/api';
import ApprovalPanel from './cache/ApprovalPanel';
import { formatDateTime } from '@/utils/format';
import InstanceDetailDrawer from './cache/InstanceDetailDrawer';
import KeyBrowserModal from './cache/KeyBrowserModal';
import ConfigModal from './cache/ConfigModal';
import { formatTtl } from './cache/format';
import { useAuth } from '@/store/auth';

const PAGE_SIZE = 10;

const ALL = '__all__';

interface SearchValues {
  appName: string;
  cacheName: string;
  cacheType: string;
  status: string;
}

const DEFAULT_SEARCH: SearchValues = { appName: ALL, cacheName: '', cacheType: ALL, status: ALL };

const TYPE_COLOR: Record<string, 'app-blue' | 'app-teal' | 'app-orange'> = {
  LOCAL: 'app-teal',
  REMOTE: 'app-blue',
  MIXED: 'app-orange',
};

/** 缓存监控（P1 只读）：实例列表 + 详情抽屉 + Key 浏览。页面由路由级 system::cache:query 权限守卫。 */
export default function CachePage() {
  const { hasPermission } = useAuth();
  const [apps, setApps] = useState<string[]>([]);
  const [search, setSearch] = useState<SearchValues>(DEFAULT_SEARCH);
  const [appName, setAppName] = useState(ALL);
  const [cacheName, setCacheName] = useState('');
  const [cacheType, setCacheType] = useState(ALL);
  const [status, setStatus] = useState(ALL);

  const [rows, setRows] = useState<CacheInstanceItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  const [detailInstance, setDetailInstance] = useState<CacheInstanceItem | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [keyInstance, setKeyInstance] = useState<CacheInstanceItem | null>(null);
  const [keyOpen, setKeyOpen] = useState(false);
  const [configInstance, setConfigInstance] = useState<CacheInstanceItem | null>(null);
  const [configOpen, setConfigOpen] = useState(false);
  const [namespaceStatus, setNamespaceStatus] = useState<Record<string, number>>({});

  const fetchPage = useCallback(
    async (p: number, query: SearchValues = search) => {
      setLoading(true);
      try {
        const result = await queryCacheInstancePage({
          page: p,
          size: PAGE_SIZE,
          appName: query.appName === ALL ? undefined : query.appName,
          cacheName: query.cacheName || undefined,
          cacheType: query.cacheType === ALL ? undefined : query.cacheType,
          status: query.status === ALL ? undefined : Number(query.status),
        });
        setRows(result.records ?? []);
        setTotal(result.totalRow ?? 0);
        setPage(p);
      } catch (e) {
        Notification.error({
          message: '缓存实例列表加载失败',
          description: e instanceof ApiError ? e.message : '未知错误',
        });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    fetchPage(1);
    queryCacheApps()
      .then(setApps)
      .catch(() => setApps([]));
    queryCacheNamespaces()
      .then((list: CacheNamespaceItem[]) => {
        const map: Record<string, number> = {};
        for (const ns of list ?? []) {
          map[`${ns.appName}/${ns.groupName}/${ns.cacheName}`] = ns.status;
        }
        setNamespaceStatus(map);
      })
      .catch(() => setNamespaceStatus({}));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onSearch = () => {
    const query: SearchValues = { appName, cacheName, cacheType, status };
    setSearch(query);
    fetchPage(1, query);
  };

  const onReset = () => {
    setAppName(ALL);
    setCacheName('');
    setCacheType(ALL);
    setStatus(ALL);
    setSearch(DEFAULT_SEARCH);
    fetchPage(1, DEFAULT_SEARCH);
  };

  const openDetail = (record: CacheInstanceItem) => {
    setDetailInstance(record);
    setDetailOpen(true);
  };

  const openKeys = (record: CacheInstanceItem) => {
    setKeyInstance(record);
    setKeyOpen(true);
  };

  const columns: TableColumn<CacheInstanceItem>[] = [
    { title: '应用', dataIndex: 'appName', width: 130 },
    { title: '实例', dataIndex: 'instanceId', width: 140 },
    {
      title: '缓存',
      render: (_: unknown, record: CacheInstanceItem) => `${record.groupName}/${record.cacheName}`,
    },
    {
      title: '类型',
      width: 90,
      render: (_: unknown, record: CacheInstanceItem) => (
        <Tag size="small" color={TYPE_COLOR[record.cacheType] ?? 'default'}>
          {record.cacheType}
        </Tag>
      ),
    },
    {
      title: '审批',
      width: 90,
      render: (_: unknown, record: CacheInstanceItem) => {
        const status = namespaceStatus[`${record.appName}/${record.groupName}/${record.cacheName}`];
        if (status === undefined) return <Tag size="small">未注册</Tag>;
        const meta: Record<number, { label: string; color: 'app-yellow' | 'app-green' | 'app-red' | 'default' }> = {
          0: { label: '待审批', color: 'app-yellow' },
          1: { label: '已批准', color: 'app-green' },
          2: { label: '已拒绝', color: 'app-red' },
          3: { label: '已禁用', color: 'default' },
        };
        return (
          <Tag size="small" color={meta[status]?.color ?? 'default'}>
            {meta[status]?.label ?? status}
          </Tag>
        );
      },
    },
    { title: '客户端', dataIndex: 'clientType', width: 100 },
    {
      title: 'TTL',
      width: 100,
      render: (_: unknown, record: CacheInstanceItem) => formatTtl(record.expireMs),
    },
    {
      title: '状态',
      width: 80,
      render: (_: unknown, record: CacheInstanceItem) =>
        record.status === 1 ? (
          <Tag size="small" color="app-green">在线</Tag>
        ) : (
          <Tag size="small" color="app-red">离线</Tag>
        ),
    },
    {
      title: '最近心跳',
      width: 150,
      render: (_: unknown, record: CacheInstanceItem) =>
        record.lastHeartbeat ? formatDateTime(record.lastHeartbeat) : '—',
    },
    {
      title: '操作',
      width: 200,
      render: (_: unknown, record: CacheInstanceItem) => (
        <div style={{ display: 'flex', gap: 6 }}>
          <Button size="small" onClick={() => openDetail(record)}>
            详情
          </Button>
          <Button size="small" onClick={() => openKeys(record)}>
            浏览Key
          </Button>
          {hasPermission('system::cache:update') ? (
            <Button
              size="small"
              onClick={() => {
                setConfigInstance(record);
                setConfigOpen(true);
              }}
            >
              配置
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  return (
    <div>
      <Title>缓存监控</Title>

      <Tabs
        items={[
          {
            key: 'instances',
            label: '实例监控',
            children: (
              <>
      <Card style={{ marginBottom: 12 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
          <Select
            aria-label="应用"
            options={[{ key: ALL, label: '全部应用' }, ...apps.map((a) => ({ key: a, label: a }))]}
            value={appName}
            onChange={setAppName}
          />
          <Input
            value={cacheName}
            onChange={(e) => setCacheName(e.target.value)}
            placeholder="缓存名称（模糊）"
            style={{ width: 180 }}
          />
          <Select
            aria-label="缓存类型"
            options={[
              { key: ALL, label: '全部类型' },
              { key: 'LOCAL', label: 'LOCAL' },
              { key: 'REMOTE', label: 'REMOTE' },
              { key: 'MIXED', label: 'MIXED' },
            ]}
            value={cacheType}
            onChange={setCacheType}
          />
          <Select
            aria-label="状态"
            options={[
              { key: ALL, label: '全部状态' },
              { key: '1', label: '在线' },
              { key: '0', label: '离线' },
            ]}
            value={status}
            onChange={setStatus}
          />
          <Button type="primary" onClick={onSearch}>
            查询
          </Button>
          <Button onClick={onReset}>重置</Button>
        </div>
      </Card>

      <Card>
        <Table
          columns={columns as unknown as TableColumn[]}
          dataSource={rows as unknown as Record<string, unknown>[]}
          rowKey="id"
          loading={loading}
          scroll={{ x: 1080 }}
          emptyText="暂无缓存实例（应用需开启 infinite.cache.admin.enabled 并接入管理端）"
        />
        <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 12 }}>
          <Pagination
            total={total}
            current={page}
            pageSize={PAGE_SIZE}
            showTotal
            onChange={(p) => fetchPage(p)}
          />
        </div>
      </Card>
              </>
            ),
          },
          {
            key: 'approval',
            label: '审批工作台',
            children: <ApprovalPanel apps={apps} />,
          },
        ]}
      />

      <InstanceDetailDrawer
        instance={detailInstance}
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        onBrowseKeys={(inst) => {
          setDetailOpen(false);
          openKeys(inst);
        }}
      />
      <KeyBrowserModal instance={keyInstance} open={keyOpen} onClose={() => setKeyOpen(false)} />
      <ConfigModal instance={configInstance} open={configOpen} onClose={() => setConfigOpen(false)} />
    </div>
  );
}
