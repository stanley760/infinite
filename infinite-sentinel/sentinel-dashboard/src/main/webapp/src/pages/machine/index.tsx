import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Tag, Popconfirm, message } from 'antd';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { removeAppMachine } from '@/api/machine';
import type { MachineInfo } from '@/types/api';

export default function MachinePage() {
  const { app } = useParams<{ app: string }>();
  const { machines, loading, selectedIp, selectedPort } = useMachineSelect();
  const [healthyCount, setHealthyCount] = useState(0);

  const reloadMachines = async () => {
    // Force reload via useMachineSelect - it recalculates on fetchMachines
    window.location.reload();
  };

  const handleRemove = async (ip: string, port: number) => {
    if (!app) return;
    try {
      const res = await removeAppMachine(app, ip, port);
      if (res.data.code === 0) {
        message.success('移除成功');
        reloadMachines();
      } else {
        message.error('移除失败');
      }
    } catch {
      message.error('移除失败');
    }
  };

  const columns = [
    { title: 'IP', dataIndex: 'ip', key: 'ip' },
    { title: '主机名', dataIndex: 'hostname', key: 'hostname', render: (v: string) => v || '未知' },
    { title: '端口', dataIndex: 'port', key: 'port' },
    {
      title: '状态',
      dataIndex: 'healthy',
      key: 'healthy',
      render: (healthy: boolean) =>
        healthy ? <Tag color="green">健康</Tag> : <Tag color="red">离线</Tag>,
    },
    {
      title: '心跳版本',
      dataIndex: 'heartbeatVersion',
      key: 'heartbeatVersion',
    },
    {
      title: '最后心跳',
      dataIndex: 'lastHeartbeat',
      key: 'lastHeartbeat',
      render: (v: number) => (v ? new Date(v).toLocaleString() : '-'),
    },
    {
      title: '版本',
      dataIndex: 'version',
      key: 'version',
      render: (v: string) => v || '-',
    },
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: MachineInfo) => (
        <Popconfirm
          title={`确认移除机器 ${record.ip}:${record.port}?`}
          onConfirm={() => handleRemove(record.ip, record.port)}
        >
          <Button type="link" danger size="small">
            移除
          </Button>
        </Popconfirm>
      ),
    },
  ];

  const hCount = machines.filter((m) => m.healthy).length;

  return (
    <Card
      title={`机器列表 - ${app}`}
      extra={<span>健康: {hCount} / 总数: {machines.length}</span>}
    >
      <Table
        rowKey={(r) => `${r.ip}:${r.port}`}
        columns={columns}
        dataSource={machines}
        loading={loading}
        pagination={{ pageSize: 10 }}
      />
    </Card>
  );
}
