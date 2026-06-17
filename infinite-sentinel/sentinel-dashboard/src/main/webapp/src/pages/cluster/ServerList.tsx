import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Modal, message, Space, Alert, Tag } from 'antd';
import {
  fetchClusterServerStateOfApp,
  applyClusterSingleServerAssignOfApp,
  applyClusterServerBatchUnbind,
} from '@/api/cluster';
import type { ApiResult } from '@/types/api';
import { isApiSuccess } from '@/types/api';

interface ServerVO {
  ip: string;
  commandPort: number;
  state?: {
    namespaceSet?: string[];
    namespaceSetStr?: string;
    port?: number;
    flow?: { maxAllowedQps: number };
    requestLimitData?: Array<{ namespace: string; currentQps: number; maxAllowedQps: number }>;
    requestLimitDataStr?: string;
    connectedCount?: number;
    connectionSet?: Array<{ address: string }>;
  };
}

function convertSetToString(set?: string[]): string {
  if (!set) return '';
  if (set.length === 1 && set[0] === 'default') return 'default';
  return set.filter((ns) => ns !== 'default').join(',');
}

export default function ClusterServerList() {
  const { app } = useParams<{ app: string }>();
  const [serverVOList, setServerVOList] = useState<ServerVO[]>([]);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | undefined>();

  const fetchServerInfo = useCallback(async () => {
    if (!app) return;
    setLoading(true);
    setLoadError(undefined);
    try {
      const res = await fetchClusterServerStateOfApp(app);
      if (isApiSuccess(res.data) && res.data.data) {
        const list = res.data.data;
        list.forEach((item: any) => {
          if (item.state?.namespaceSet) {
            item.state.namespaceSetStr = convertSetToString(item.state.namespaceSet);
          }
        });
        setServerVOList(list);
      } else {
        setServerVOList([]);
        if (res.data.code === 4041) {
          setLoadError('该应用的 Sentinel 客户端不支持集群限流，请升级至 1.4.0 以上版本并引入相关依赖。');
        } else {
          setLoadError(res.data.msg);
        }
      }
    } catch {
      setServerVOList([]);
      setLoadError('未知错误');
    } finally {
      setLoading(false);
    }
  }, [app]);

  useEffect(() => { fetchServerInfo(); }, [fetchServerInfo]);

  const handleUnbind = (serverId: string) => {
    Modal.confirm({
      title: '移除 Token Server',
      content: `请确认是否移除以下 Token Server：${serverId}`,
      onOk: async () => {
        try {
          const res = await applyClusterServerBatchUnbind(app!, [serverId]);
          if (isApiSuccess(res.data) && res.data.data) {
            const { failedServerSet, failedClientSet } = res.data.data;
            if (failedClientSet.length === 0 && failedServerSet.length === 0) {
              message.success('成功');
            } else {
              message.warning('操作推送完毕，部分失败');
            }
            fetchServerInfo();
          } else {
            message.error(res.data.msg || '推送失败');
          }
        } catch { message.error('未知错误'); }
      },
    });
  };

  const columns = [
    { title: 'Server IP', dataIndex: 'ip', key: 'ip' },
    {
      title: '端口',
      key: 'port',
      render: (_: any, r: ServerVO) => r.state?.port || '-',
    },
    {
      title: '命名空间',
      key: 'namespace',
      render: (_: any, r: ServerVO) => r.state?.namespaceSetStr || '-',
    },
    {
      title: '最大 QPS',
      key: 'maxQps',
      render: (_: any, r: ServerVO) => r.state?.flow?.maxAllowedQps ?? '-',
    },
    {
      title: '连接数',
      key: 'connectedCount',
      render: (_: any, r: ServerVO) => r.state?.connectedCount ?? '-',
    },
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: any) => {
        const id = `${record.ip}@${record.commandPort}`;
        return (
          <Space>
            <Button type="link" size="small" onClick={() => {
              Modal.info({
                title: '连接详情',
                content: record.state?.connectionSet?.map((c: any) => c.address).join(', ') || '无连接',
                width: 600,
              });
            }}>连接详情</Button>
            <Button type="link" size="small" danger onClick={() => handleUnbind(id)}>移除</Button>
          </Space>
        );
      },
    },
  ];

  return (
    <Card title={`Token Server 列表 - ${app}`}>
      {loadError && <Alert type="error" message={loadError} style={{ marginBottom: 16 }} closable />}
      <Table rowKey={(r: any) => `${r.ip}:${r.commandPort}`} columns={columns} dataSource={serverVOList} loading={loading} pagination={false} />
    </Card>
  );
}
