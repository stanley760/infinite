import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Card, Table, Select, Input, Button, Space, Dropdown, message } from 'antd';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { fetchIdentityOfMachine, fetchClusterNodeOfMachine } from '@/api/identity';
import type { ResourceDefinition } from '@/types/api';

export default function IdentityPage() {
  const { app } = useParams<{ app: string }>();
  const navigate = useNavigate();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [identities, setIdentities] = useState<ResourceDefinition[]>([]);
  const [searchKey, setSearchKey] = useState('');
  const [isTreeView, setIsTreeView] = useState(true);
  const [loading, setLoading] = useState(false);

  const fetchIdentities = useCallback(async () => {
    if (!selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      let res;
      if (isTreeView) {
        res = await fetchIdentityOfMachine(selectedIp, selectedPort, searchKey);
      } else {
        res = await fetchClusterNodeOfMachine(selectedIp, selectedPort, searchKey);
      }
      const data = res.data;
      if (data.code === 0 && data.data) {
        setIdentities(data.data);
      } else {
        setIdentities([]);
      }
    } catch {
      setIdentities([]);
    } finally {
      setLoading(false);
    }
  }, [selectedIp, selectedPort, searchKey, isTreeView]);

  useEffect(() => {
    fetchIdentities();
  }, [fetchIdentities]);

  const goFlow = (resource: string) => navigate(`/dashboard/v2/flow/${app}`);
  const goDegrade = (resource: string) => navigate(`/dashboard/degrade/${app}`);
  const goAuthority = (resource: string) => navigate(`/dashboard/authority/${app}`);
  const goParamFlow = (resource: string) => navigate(`/dashboard/paramFlow/${app}`);

  const columns = [
    { title: '资源名', dataIndex: 'resource', key: 'resource' },
    ...(isTreeView ? [{ title: '父资源', dataIndex: 'parent', key: 'parent', render: (v: string) => v || '-' }] : []),
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: ResourceDefinition) => (
        <Dropdown
          menu={{
            items: [
              { key: 'flow', label: '流控规则' },
              { key: 'degrade', label: '降级规则' },
              { key: 'authority', label: '授权规则' },
              { key: 'paramFlow', label: '热点规则' },
            ],
            onClick: ({ key }) => {
              if (key === 'flow') goFlow(record.resource);
              else if (key === 'degrade') goDegrade(record.resource);
              else if (key === 'authority') goAuthority(record.resource);
              else if (key === 'paramFlow') goParamFlow(record.resource);
            },
          }}
        >
          <Button type="link" size="small">添加规则</Button>
        </Dropdown>
      ),
    },
  ];

  return (
    <Card
      title={`资源名列表 - ${app}`}
      extra={
        <Space>
          <Button type={isTreeView ? 'primary' : 'default'} onClick={() => setIsTreeView(true)}>树状视图</Button>
          <Button type={!isTreeView ? 'primary' : 'default'} onClick={() => setIsTreeView(false)}>列表视图</Button>
        </Space>
      }
    >
      <Space style={{ marginBottom: 16 }}>
        <Select
          style={{ width: 250 }}
          value={macInputModel}
          onChange={setMacInputModel}
          options={macInputOptions}
          placeholder="选择机器"
          showSearch
        />
        <Input.Search
          placeholder="搜索资源名"
          onSearch={setSearchKey}
          onChange={(e) => !e.target.value && setSearchKey('')}
          style={{ width: 200 }}
          allowClear
        />
      </Space>
      <Table
        rowKey="resource"
        columns={columns}
        dataSource={identities}
        loading={loading}
        pagination={{ pageSize: 16 }}
      />
    </Card>
  );
}
