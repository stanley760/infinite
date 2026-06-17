import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Card, Table, Select, Input, Button, Dropdown, message, Space } from 'antd';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { fetchClusterNodeOfMachine } from '@/api/identity';
import { queryApis } from '@/api/gatewayApi';
import type { ResourceDefinition } from '@/types/api';

export default function GatewayIdentityPage() {
  const { app } = useParams<{ app: string }>();
  const navigate = useNavigate();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [identities, setIdentities] = useState<ResourceDefinition[]>([]);
  const [searchKey, setSearchKey] = useState('');
  const [apiNames, setApiNames] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);

  const fetchIdentities = useCallback(async () => {
    if (!selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      const res = await fetchClusterNodeOfMachine(selectedIp, selectedPort, searchKey);
      if (res.data.code === 0 && res.data.data) {
        setIdentities(res.data.data);
      } else {
        setIdentities([]);
      }
    } catch {
      setIdentities([]);
    } finally {
      setLoading(false);
    }
  }, [selectedIp, selectedPort, searchKey]);

  const fetchApiNames = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    try {
      const res = await queryApis(app, selectedIp, selectedPort);
      if (res.data.code === 0 && res.data.data) {
        setApiNames(res.data.data.map((a) => a.apiName));
      }
    } catch { /* ignore */ }
  }, [app, selectedIp, selectedPort]);

  useEffect(() => {
    fetchIdentities();
    fetchApiNames();
  }, [fetchIdentities, fetchApiNames]);

  const columns = [
    { title: '资源名', dataIndex: 'resource', key: 'resource' },
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: ResourceDefinition) => (
        <Dropdown
          menu={{
            items: [
              { key: 'flow', label: '网关流控规则' },
              { key: 'degrade', label: '降级规则' },
            ],
            onClick: ({ key }) => {
              if (key === 'flow') navigate(`/dashboard/gateway/flow/${app}`);
              else if (key === 'degrade') navigate(`/dashboard/degrade/${app}`);
            },
          }}
        >
          <Button type="link" size="small">添加规则</Button>
        </Dropdown>
      ),
    },
  ];

  return (
    <Card title={`网关身份 - ${app}`}>
      <Space style={{ marginBottom: 16 }}>
        <Select style={{ width: 250 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
        <Input.Search placeholder="搜索资源名" onSearch={setSearchKey} onChange={(e) => !e.target.value && setSearchKey('')} style={{ width: 200 }} allowClear />
      </Space>
      <Table rowKey="resource" columns={columns} dataSource={identities} loading={loading} pagination={{ pageSize: 16 }} />
    </Card>
  );
}
