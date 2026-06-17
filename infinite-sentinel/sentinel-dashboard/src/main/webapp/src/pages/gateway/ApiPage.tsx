import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Space } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryApis, newApi, saveApi, deleteApi } from '@/api/gatewayApi';
import GatewayApiDialog from './components/GatewayApiDialog';
import type { GatewayApiDefinition } from '@/types/api';
import { isApiSuccess } from '@/types/api';

const matchStrategyMap: Record<number, string> = { 0: '精确', 1: '前缀', 2: '正则' };

export default function GatewayApiPage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [apis, setApis] = useState<GatewayApiDefinition[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentApi, setCurrentApi] = useState<GatewayApiDefinition | null>(null);

  const fetchApis = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      const res = await queryApis(app, selectedIp, selectedPort);
      if (res.data.code === 0 && res.data.data) {
        setApis(res.data.data);
      } else {
        setApis([]);
      }
    } catch {
      setApis([]);
    } finally {
      setLoading(false);
    }
  }, [app, selectedIp, selectedPort]);

  useEffect(() => { fetchApis(); }, [fetchApis]);

  const handleAdd = () => {
    setDialogMode('add');
    setCurrentApi({
      app, ip: selectedIp, port: selectedPort,
      apiName: '', predicateItems: [{ matchStrategy: 0, pattern: '' }],
    });
    setDialogOpen(true);
  };

  const handleEdit = (api: GatewayApiDefinition) => {
    setDialogMode('edit');
    setCurrentApi({ ...api });
    setDialogOpen(true);
  };

  const handleDelete = (api: GatewayApiDefinition) => {
    Modal.confirm({
      title: '删除自定义 API',
      content: `API名称: ${api.apiName}`,
      onOk: async () => {
        try {
          const res = await deleteApi(api.id!, app!);
          if (isApiSuccess(res.data)) {
            message.success('删除成功');
            fetchApis();
          } else {
            message.error(res.data.msg || '删除失败');
          }
        } catch { message.error('删除失败'); }
      },
    });
  };

  const handleDialogOk = async (values: GatewayApiDefinition) => {
    try {
      let res;
      const entity = { ...values, app, ip: selectedIp, port: selectedPort };
      if (dialogMode === 'add') {
        res = await newApi(entity);
      } else {
        res = await saveApi(entity);
      }
      if (isApiSuccess(res.data)) {
        message.success(dialogMode === 'add' ? '新增成功' : '保存成功');
        setDialogOpen(false);
        fetchApis();
      } else {
        message.error(res.data.msg || '操作失败');
      }
    } catch { message.error('操作失败'); }
  };

  // 展平 predicateItems 用于表格显示
  const flatApis = apis.flatMap((api) =>
    api.predicateItems.map((item, idx) => ({
      ...item,
      id: api.id,
      app: api.app,
      apiName: api.apiName,
      _itemSize: api.predicateItems.length,
      _firstFlag: idx === 0,
      _original: api,
    }))
  );

  const existingApiNames = apis.map((a) => a.apiName);

  const columns = [
    { title: 'API 名称', dataIndex: 'apiName', key: 'apiName' },
    { title: '匹配模式', dataIndex: 'matchStrategy', key: 'matchStrategy', render: (v: number) => matchStrategyMap[v] || '未知' },
    { title: '匹配串', dataIndex: 'pattern', key: 'pattern' },
    {
      title: '操作', key: 'action',
      render: (_: any, record: any) =>
        record._firstFlag ? (
          <Space>
            <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record._original)}>编辑</Button>
            <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record._original)}>删除</Button>
          </Space>
        ) : null,
    },
  ];

  return (
    <Card title={`API 分组管理 - ${app}`} extra={<Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
      <Table rowKey={(r: any) => `${r.apiName}-${r.pattern}`} columns={columns} dataSource={flatApis} loading={loading} pagination={{ pageSize: 10 }} />
      <GatewayApiDialog
        open={dialogOpen}
        title={dialogMode === 'add' ? '新增自定义 API' : '编辑自定义 API'}
        mode={dialogMode}
        record={currentApi}
        existingApiNames={dialogMode === 'add' ? existingApiNames : []}
        onOk={handleDialogOk}
        onCancel={() => setDialogOpen(false)}
      />
    </Card>
  );
}
