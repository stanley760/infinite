import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Button, Modal, message, Alert, Table, Space, Tag, Select } from 'antd';
import {
  fetchClusterUniversalStateOfApp,
  applyClusterFullAssignOfApp,
} from '@/api/cluster';
import type { ClusterAssignMap } from '@/types/api';
import { isApiSuccess } from '@/types/api';

const CLUSTER_MODE_CLIENT = 0;
const CLUSTER_MODE_SERVER = 1;

function convertStrToNamespaceSet(str?: string): string[] {
  if (!str) return [];
  return str.split(',').map((v) => v.trim()).filter(Boolean);
}

export default function ClusterAssignManage() {
  const { app } = useParams<{ app: string }>();
  const [clusterMap, setClusterMap] = useState<ClusterAssignMap[]>([]);
  const [remainingList, setRemainingList] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | undefined>();

  const fetchClusterInfo = useCallback(async () => {
    if (!app) return;
    setLoading(true);
    setLoadError(undefined);
    try {
      const res = await fetchClusterUniversalStateOfApp(app);
      if (isApiSuccess(res.data) && res.data.data) {
        const appClusterMachineList = res.data.data;
        const tmpMap = new Map<string, ClusterAssignMap>();
        const serverCommandPortMap = new Map<string, number>();
        const newClusterMap: ClusterAssignMap[] = [];
        const newRemainingList: string[] = [];
        const tmpServerList: any[] = [];
        const tmpClientList: any[] = [];

        appClusterMachineList.forEach((e: any) => {
          if (e.mode === CLUSTER_MODE_CLIENT) tmpClientList.push(e);
          else if (e.mode === CLUSTER_MODE_SERVER) tmpServerList.push(e);
          else newRemainingList.push(`${e.ip}@${e.commandPort}`);
        });

        tmpServerList.forEach((e: any) => {
          const machineId = `${e.ip}@${e.commandPort}`;
          const group: ClusterAssignMap = {
            ip: e.ip, machineId, port: e.state.server.port,
            clientSet: [], namespaceSetStr: '', belongToApp: true,
          };
          if (e.state.server.namespaceSet) {
            group.namespaceSetStr = convertSetToString(e.state.server.namespaceSet);
          }
          if (e.state.server.flow?.maxAllowedQps !== undefined) {
            group.maxAllowedQps = e.state.server.flow.maxAllowedQps;
          }
          if (!tmpMap.has(machineId)) tmpMap.set(machineId, group);
          serverCommandPortMap.set(`${e.ip}:${e.state.server.port}`, e.commandPort);
        });

        tmpClientList.forEach((e: any) => {
          const machineId = `${e.ip}@${e.commandPort}`;
          const targetServer = e.state.client?.clientConfig?.serverHost;
          const targetPort = e.state.client?.clientConfig?.serverPort;
          if (!targetServer || !targetPort || targetPort <= 0) {
            newRemainingList.push(machineId);
            return;
          }
          const serverHostPort = `${targetServer}:${targetPort}`;
          if (serverCommandPortMap.has(serverHostPort)) {
            const serverCommandPort = serverCommandPortMap.get(serverHostPort)!;
            const g = tmpMap.get(`${targetServer}@${serverCommandPort}`);
            g?.clientSet.push(machineId);
          } else {
            const group: ClusterAssignMap = {
              ip: targetServer, machineId: serverHostPort,
              port: targetPort, clientSet: [machineId], belongToApp: false,
            };
            tmpMap.set(serverHostPort, group);
            serverCommandPortMap.set(serverHostPort, -1);
          }
        });

        tmpMap.forEach((v) => {
          if (v) newClusterMap.push(v);
        });

        setClusterMap(newClusterMap);
        setRemainingList(newRemainingList);
      } else {
        setClusterMap([]);
        setRemainingList([]);
        if (res.data.code === 4041) {
          setLoadError('该应用的 Sentinel 客户端不支持集群限流，请升级至 1.4.0 以上版本并引入相关依赖。');
        } else {
          setLoadError(res.data.msg);
        }
      }
    } catch {
      setClusterMap([]);
      setRemainingList([]);
      setLoadError('未知错误');
    } finally {
      setLoading(false);
    }
  }, [app]);

  useEffect(() => { fetchClusterInfo(); }, [fetchClusterInfo]);

  const handleSaveAndApply = async () => {
    Modal.confirm({
      title: '确认执行变更？',
      onOk: async () => {
        if (!app) return;
        const cm = clusterMap.map((e) => ({
          ...e,
          namespaceSet: convertStrToNamespaceSet(e.namespaceSetStr),
        }));
        try {
          const res = await applyClusterFullAssignOfApp(app, {
            clusterMap: cm as any,
            remainingList,
          });
          if (isApiSuccess(res.data) && res.data.data) {
            const { failedServerSet, failedClientSet } = res.data.data;
            if (failedClientSet.length === 0 && failedServerSet.length === 0) {
              message.success('全部推送成功');
            } else {
              message.warning(`推送完毕。token server 失败列表：${JSON.stringify(failedServerSet)}; token client 失败列表：${JSON.stringify(failedClientSet)}`);
            }
            fetchClusterInfo();
          } else {
            message.error(res.data.msg || '推送失败');
          }
        } catch { message.error('未知错误'); }
      },
    });
  };

  function convertSetToString(set?: string[]): string {
    if (!set) return '';
    if (set.length === 1 && set[0] === 'default') return 'default';
    let s = '';
    for (let i = 0; i < set.length; i++) {
      s += set[i];
      if (i < set.length - 1) s += ',';
    }
    return s;
  }

  const columns = [
    { title: 'Server', dataIndex: 'machineId', key: 'machineId' },
    { title: '端口', dataIndex: 'port', key: 'port' },
    { title: '命名空间', dataIndex: 'namespaceSetStr', key: 'namespaceSetStr' },
    { title: 'Client 数量', key: 'clientCount', render: (_: any, r: ClusterAssignMap) => r.clientSet.length },
    {
      title: '最大 QPS',
      dataIndex: 'maxAllowedQps',
      key: 'maxAllowedQps',
      render: (v: number | undefined) => v ?? '-',
    },
    {
      title: '归属',
      key: 'belongToApp',
      render: (_: any, r: ClusterAssignMap) => r.belongToApp ? <Tag color="blue">本应用</Tag> : <Tag>外部</Tag>,
    },
  ];

  return (
    <Card
      title={`集群分配管理 - ${app}`}
      extra={
        <Space>
          <Button type="primary" onClick={handleSaveAndApply}>保存并推送</Button>
          <Button onClick={fetchClusterInfo}>刷新</Button>
        </Space>
      }
    >
      {loadError && <Alert type="error" message={loadError} style={{ marginBottom: 16 }} closable />}
      <h4>Token Server 映射</h4>
      <Table rowKey="machineId" columns={columns} dataSource={clusterMap} loading={loading} pagination={false} size="small" />
      <h4 style={{ marginTop: 16 }}>空闲机器列表</h4>
      <div style={{ padding: 8, background: '#f5f5f5', borderRadius: 4 }}>
        {remainingList.length === 0 ? <span style={{ color: '#999' }}>无</span> : remainingList.join(', ')}
      </div>
    </Card>
  );
}
