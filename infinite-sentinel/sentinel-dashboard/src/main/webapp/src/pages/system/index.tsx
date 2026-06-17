import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Space } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryMachineRules, newRule, saveRule, deleteRule } from '@/api/system';
import SystemRuleDialog from './components/SystemRuleDialog';
import type { SystemRule } from '@/types/api';
import { isApiSuccess } from '@/types/api';

const gradeDescMap: Record<number, string> = { 0: 'LOAD', 1: 'RT', 2: '线程数', 3: 'QPS', 4: 'CPU 使用率' };

function getRuleThreshold(rule: SystemRule): { type: string; value: number | undefined } {
  if (rule.highestSystemLoad != null && rule.highestSystemLoad >= 0) return { type: 'LOAD', value: rule.highestSystemLoad };
  if (rule.avgRt != null && rule.avgRt >= 0) return { type: 'RT', value: rule.avgRt };
  if (rule.maxThread != null && rule.maxThread >= 0) return { type: '线程数', value: rule.maxThread };
  if (rule.qps != null && rule.qps >= 0) return { type: 'QPS', value: rule.qps };
  if (rule.highestCpuUsage != null && rule.highestCpuUsage >= 0) return { type: 'CPU 使用率', value: rule.highestCpuUsage };
  return { type: '未知', value: undefined };
}

export default function SystemPage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [rules, setRules] = useState<SystemRule[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentRule, setCurrentRule] = useState<SystemRule | null>(null);

  const fetchRules = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    try {
      const res = await queryMachineRules(app, selectedIp, selectedPort);
      if (res.data.code === 0 && res.data.data) {
        // 推断 grade 字段
        const rulesWithGrade = res.data.data.map((rule: SystemRule) => {
          if (rule.highestSystemLoad != null && rule.highestSystemLoad >= 0) rule.grade = 0;
          else if (rule.avgRt != null && rule.avgRt >= 0) rule.grade = 1;
          else if (rule.maxThread != null && rule.maxThread >= 0) rule.grade = 2;
          else if (rule.qps != null && rule.qps >= 0) rule.grade = 3;
          else if (rule.highestCpuUsage != null && rule.highestCpuUsage >= 0) rule.grade = 4;
          return rule;
        });
        setRules(rulesWithGrade);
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
    setCurrentRule({ grade: 0, app, ip: selectedIp, port: selectedPort });
    setDialogOpen(true);
  };

  const handleEdit = (rule: SystemRule) => {
    setDialogMode('edit');
    setCurrentRule({ ...rule });
    setDialogOpen(true);
  };

  const handleDelete = (rule: SystemRule) => {
    const { type, value } = getRuleThreshold(rule);
    Modal.confirm({
      title: '删除系统保护规则',
      content: `阈值类型: ${type}, 阈值: ${value}`,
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

  const handleDialogOk = async (values: SystemRule) => {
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
    {
      title: '阈值类型',
      key: 'grade',
      render: (_: any, record: SystemRule) => {
        const { type } = getRuleThreshold(record);
        return type;
      },
    },
    {
      title: '阈值',
      key: 'value',
      render: (_: any, record: SystemRule) => {
        const { value } = getRuleThreshold(record);
        return value ?? '-';
      },
    },
    {
      title: '操作', key: 'action',
      render: (_: any, record: SystemRule) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record)}>删除</Button>
        </Space>
      ),
    },
  ];

  return (
    <Card title={`系统规则 - ${app}`} extra={<Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
      <Table rowKey="id" columns={columns} dataSource={rules} loading={loading} pagination={{ pageSize: 10 }} />
      <SystemRuleDialog open={dialogOpen} title={dialogMode === 'add' ? '新增系统保护规则' : '编辑系统保护规则'} mode={dialogMode} record={currentRule} onOk={handleDialogOk} onCancel={() => setDialogOpen(false)} />
    </Card>
  );
}
