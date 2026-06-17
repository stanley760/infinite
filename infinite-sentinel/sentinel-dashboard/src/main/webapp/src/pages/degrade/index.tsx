import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Space } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryMachineRules, newRule, saveRule, deleteRule } from '@/api/degrade';
import DegradeRuleDialog from './components/DegradeRuleDialog';
import type { DegradeRule } from '@/types/api';
import { isApiSuccess } from '@/types/api';

const gradeMap: Record<number, string> = { 0: '慢调用比例', 1: '异常比例', 2: '异常数' };

export default function DegradePage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [rules, setRules] = useState<DegradeRule[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentRule, setCurrentRule] = useState<DegradeRule | null>(null);

  const fetchRules = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      const res = await queryMachineRules(app, selectedIp, selectedPort);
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

  useEffect(() => { fetchRules(); }, [fetchRules]);

  const handleAdd = () => {
    setDialogMode('add');
    setCurrentRule({
      grade: 0, app, ip: selectedIp, port: selectedPort,
      resource: '', limitApp: 'default', count: 0, timeWindow: 0,
      minRequestAmount: 5, statIntervalMs: 1000,
    });
    setDialogOpen(true);
  };

  const handleEdit = (rule: DegradeRule) => {
    setDialogMode('edit');
    setCurrentRule({ ...rule });
    setDialogOpen(true);
  };

  const handleDelete = (rule: DegradeRule) => {
    Modal.confirm({
      title: '删除熔断规则',
      content: `资源名: ${rule.resource}, 熔断策略: ${gradeMap[rule.grade] || '未知'}, 阈值: ${rule.count}`,
      onOk: async () => {
        try {
          const res = await deleteRule(rule.id!);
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

  const handleDialogOk = async (values: DegradeRule) => {
    try {
      let res;
      if (dialogMode === 'add') {
        res = await newRule({ ...values, app, ip: selectedIp, port: selectedPort });
      } else {
        res = await saveRule({ ...values });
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
    { title: '资源名', dataIndex: 'resource', key: 'resource' },
    { title: '流控应用', dataIndex: 'limitApp', key: 'limitApp' },
    { title: '熔断策略', dataIndex: 'grade', key: 'grade', render: (v: number) => gradeMap[v] || '未知' },
    { title: '阈值', dataIndex: 'count', key: 'count' },
    { title: '熔断时长 (秒)', dataIndex: 'timeWindow', key: 'timeWindow' },
    { title: '最小请求数', dataIndex: 'minRequestAmount', key: 'minRequestAmount' },
    { title: '统计窗口 (ms)', dataIndex: 'statIntervalMs', key: 'statIntervalMs' },
    {
      title: '操作', key: 'action',
      render: (_: any, record: DegradeRule) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record)}>删除</Button>
        </Space>
      ),
    },
  ];

  return (
    <Card title={`降级规则 - ${app}`} extra={<Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
      <Table rowKey="id" columns={columns} dataSource={rules} loading={loading} pagination={{ pageSize: 10 }} />
      <DegradeRuleDialog open={dialogOpen} title={dialogMode === 'add' ? '新增熔断规则' : '编辑熔断规则'} mode={dialogMode} record={currentRule} onOk={handleDialogOk} onCancel={() => setDialogOpen(false)} />
    </Card>
  );
}
