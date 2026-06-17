import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Tag, Space } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryMachineRulesV2, newRuleV2, saveRuleV2, deleteRuleV2 } from '@/api/flow';
import FlowRuleDialog from './components/FlowRuleDialog';
import type { FlowRule } from '@/types/api';
import { isApiSuccess } from '@/types/api';

const strategyMap: Record<number, string> = { 0: '直接', 1: '关联', 2: '链路' };
const controlBehaviorMap: Record<number, string> = { 0: '快速失败', 1: 'Warm Up', 2: '排队等待' };

export default function FlowPage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [rules, setRules] = useState<FlowRule[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentRule, setCurrentRule] = useState<FlowRule | null>(null);

  const fetchRules = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      const res = await queryMachineRulesV2(app, selectedIp, selectedPort);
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

  useEffect(() => {
    fetchRules();
  }, [fetchRules]);

  const handleAdd = () => {
    setDialogMode('add');
    setCurrentRule({
      grade: 1,
      strategy: 0,
      controlBehavior: 0,
      app,
      ip: selectedIp,
      port: selectedPort,
      resource: '',
      limitApp: 'default',
      count: 0,
      clusterMode: false,
      clusterConfig: { thresholdType: 0, fallbackToLocalWhenFail: true },
    });
    setDialogOpen(true);
  };

  const handleEdit = (rule: FlowRule) => {
    setDialogMode('edit');
    setCurrentRule({ ...rule });
    setDialogOpen(true);
  };

  const handleDelete = (rule: FlowRule) => {
    Modal.confirm({
      title: '删除流控规则',
      content: `请确认是否删除如下流控规则：资源名: ${rule.resource}, 流控应用: ${rule.limitApp}, 阈值类型: ${rule.grade === 0 ? '线程数' : 'QPS'}, 阈值: ${rule.count}`,
      onOk: async () => {
        try {
          const res = await deleteRuleV2(rule.id!);
          if (isApiSuccess(res.data)) {
            message.success('删除成功');
            fetchRules();
          } else {
            message.error('删除失败');
          }
        } catch {
          message.error('删除失败');
        }
      },
    });
  };

  const handleDialogOk = async (values: FlowRule) => {
    try {
      let res;
      if (dialogMode === 'add') {
        res = await newRuleV2({ ...values, app, ip: selectedIp, port: selectedPort });
      } else {
        res = await saveRuleV2({ ...values });
      }
      if (isApiSuccess(res.data)) {
        message.success(dialogMode === 'add' ? '新增成功' : '保存成功');
        setDialogOpen(false);
        fetchRules();
      } else {
        message.error(res.data.msg || '操作失败');
      }
    } catch {
      message.error('操作失败');
    }
  };

  const columns = [
    { title: '资源名', dataIndex: 'resource', key: 'resource' },
    { title: '流控应用', dataIndex: 'limitApp', key: 'limitApp' },
    { title: '阈值类型', dataIndex: 'grade', key: 'grade', render: (v: number) => v === 0 ? '线程数' : 'QPS' },
    { title: '阈值', dataIndex: 'count', key: 'count' },
    { title: '流控模式', dataIndex: 'strategy', key: 'strategy', render: (v: number) => strategyMap[v] || '未知' },
    { title: '流控效果', dataIndex: 'controlBehavior', key: 'controlBehavior', render: (v: number) => controlBehaviorMap[v] || '未知' },
    {
      title: '集群模式',
      key: 'clusterMode',
      render: (_: any, record: FlowRule) => {
        if (!record.clusterMode) return <Tag>单机</Tag>;
        const type = record.clusterConfig?.thresholdType;
        if (type === 0) return <Tag color="blue">集群均摊</Tag>;
        if (type === 1) return <Tag color="blue">集群总体</Tag>;
        return <Tag color="blue">集群</Tag>;
      },
    },
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: FlowRule) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record)}>删除</Button>
        </Space>
      ),
    },
  ];

  return (
    <Card
      title={`流控规则 V2 - ${app}`}
      extra={
        <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增流控规则</Button>
      }
    >
      <Select
        style={{ width: 250, marginBottom: 16 }}
        value={macInputModel}
        onChange={setMacInputModel}
        options={macInputOptions}
        placeholder="选择机器"
        showSearch
      />
      <Table
        rowKey="id"
        columns={columns}
        dataSource={rules}
        loading={loading}
        pagination={{ pageSize: 10 }}
      />
      <FlowRuleDialog
        open={dialogOpen}
        title={dialogMode === 'add' ? '新增流控规则' : '编辑流控规则'}
        mode={dialogMode}
        record={currentRule}
        onOk={handleDialogOk}
        onCancel={() => setDialogOpen(false)}
      />
    </Card>
  );
}
