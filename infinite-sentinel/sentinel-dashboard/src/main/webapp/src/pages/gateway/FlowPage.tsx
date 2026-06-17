import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Space } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryRules, newRule, saveRule, deleteRule } from '@/api/gatewayFlow';
import { queryApis } from '@/api/gatewayApi';
import GatewayFlowRuleDialog from './components/GatewayFlowRuleDialog';
import type { GatewayFlowRule } from '@/types/api';
import { isApiSuccess } from '@/types/api';

const resourceModeMap: Record<number, string> = { 0: '路由 ID', 1: 'API 分组' };
const controlBehaviorMap: Record<number, string> = { 0: '快速失败', 2: '排队等待' };

export default function GatewayFlowPage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [rules, setRules] = useState<GatewayFlowRule[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentRule, setCurrentRule] = useState<GatewayFlowRule | null>(null);
  const [apiNames, setApiNames] = useState<string[]>([]);

  const fetchRules = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      const res = await queryRules(app, selectedIp, selectedPort);
      if (res.data.code === 0 && res.data.data) {
        setRules(res.data.data);
      } else {
        setRules([]);
      }
    } catch {
      setRules([]);
    } finally {
      setLoading(false);
    }
  }, [app, selectedIp, selectedPort]);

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
    fetchRules();
    fetchApiNames();
  }, [fetchRules, fetchApiNames]);

  const handleAdd = () => {
    setDialogMode('add');
    setCurrentRule({
      grade: 1, app, ip: selectedIp, port: selectedPort,
      resource: '', resourceMode: 0, controlBehavior: 0,
      count: 0, interval: 1, intervalUnit: 0, burst: 0, maxQueueingTimeoutMs: 0,
    });
    setDialogOpen(true);
  };

  const handleEdit = (rule: GatewayFlowRule) => {
    setDialogMode('edit');
    setCurrentRule({ ...rule });
    setDialogOpen(true);
  };

  const handleDelete = (rule: GatewayFlowRule) => {
    Modal.confirm({
      title: '删除网关流控规则',
      content: `API名称: ${rule.resource}, ${rule.grade === 1 ? 'QPS阈值' : '线程数'}: ${rule.count}`,
      onOk: async () => {
        try {
          const res = await deleteRule(rule.id!, app!);
          if (isApiSuccess(res.data)) {
            message.success('删除成功');
            fetchRules();
          } else {
            message.error(res.data.msg || '删除失败');
          }
        } catch { message.error('删除失败'); }
      },
    });
  };

  const handleDialogOk = async (values: GatewayFlowRule) => {
    try {
      let res;
      const entity = { ...values, app, ip: selectedIp, port: selectedPort };
      if (dialogMode === 'add') {
        res = await newRule(entity);
      } else {
        res = await saveRule(entity);
      }
      if (isApiSuccess(res.data)) {
        message.success(dialogMode === 'add' ? '新增成功' : '保存成功');
        setDialogOpen(false);
        fetchRules();
      } else {
        message.error(res.data.msg || '操作失败');
      }
    } catch { message.error('操作失败'); }
  };

  const columns = [
    { title: 'API 名称', dataIndex: 'resource', key: 'resource' },
    { title: '资源模式', dataIndex: 'resourceMode', key: 'resourceMode', render: (v: number) => resourceModeMap[v] || '未知' },
    { title: '阈值类型', dataIndex: 'grade', key: 'grade', render: (v: number) => v === 1 ? 'QPS' : '线程数' },
    { title: '阈值', dataIndex: 'count', key: 'count' },
    { title: '流控效果', dataIndex: 'controlBehavior', key: 'controlBehavior', render: (v: number) => controlBehaviorMap[v] || '未知' },
    {
      title: '操作', key: 'action',
      render: (_: any, record: GatewayFlowRule) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record)}>删除</Button>
        </Space>
      ),
    },
  ];

  return (
    <Card title={`网关流控规则 - ${app}`} extra={<Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
      <Table rowKey="id" columns={columns} dataSource={rules} loading={loading} pagination={{ pageSize: 10 }} />
      <GatewayFlowRuleDialog
        open={dialogOpen}
        title={dialogMode === 'add' ? '新增网关流控规则' : '编辑网关流控规则'}
        mode={dialogMode}
        record={currentRule}
        apiNames={apiNames}
        onOk={handleDialogOk}
        onCancel={() => setDialogOpen(false)}
      />
    </Card>
  );
}
