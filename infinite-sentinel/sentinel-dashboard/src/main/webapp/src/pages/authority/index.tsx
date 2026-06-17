import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Space, Alert } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryMachineRules, addNewRule, saveRule, deleteRule } from '@/api/authority';
import AuthorityRuleDialog from './components/AuthorityRuleDialog';
import type { AuthorityRuleEntity } from '@/types/api';
import { isApiSuccess } from '@/types/api';

export default function AuthorityPage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [rules, setRules] = useState<AuthorityRuleEntity[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentRule, setCurrentRule] = useState<AuthorityRuleEntity | null>(null);
  const [loadError, setLoadError] = useState<string | undefined>();

  const fetchRules = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    setLoadError(undefined);
    try {
      const res = await queryMachineRules(app, selectedIp, selectedPort);
      if (isApiSuccess(res.data) && res.data.data) {
        setRules(res.data.data);
      } else {
        setRules([]);
        setLoadError(res.data.msg);
      }
    } catch {
      setRules([]);
      setLoadError('未知错误');
    } finally {
      setLoading(false);
    }
  }, [app, selectedIp, selectedPort]);

  useEffect(() => { fetchRules(); }, [fetchRules]);

  const handleAdd = () => {
    setDialogMode('add');
    setCurrentRule({ app, ip: selectedIp, port: selectedPort, rule: { strategy: 0, limitApp: '', resource: '' } });
    setDialogOpen(true);
  };

  const handleEdit = (rule: AuthorityRuleEntity) => {
    setDialogMode('edit');
    setCurrentRule({ ...rule });
    setDialogOpen(true);
  };

  const handleDelete = (rule: AuthorityRuleEntity) => {
    Modal.confirm({
      title: '删除授权规则',
      content: `资源名: ${rule.rule.resource}, 流控应用: ${rule.rule.limitApp}, 类型: ${rule.rule.strategy === 0 ? '白名单' : '黑名单'}`,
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

  const handleDialogOk = async (values: AuthorityRuleEntity) => {
    try {
      let res;
      const entity = { ...values, app, ip: selectedIp, port: selectedPort };
      if (dialogMode === 'add') {
        res = await addNewRule(entity);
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
    { title: '资源名', key: 'resource', render: (_: any, r: AuthorityRuleEntity) => r.rule.resource },
    { title: '流控应用', key: 'limitApp', render: (_: any, r: AuthorityRuleEntity) => r.rule.limitApp },
    { title: '授权类型', key: 'strategy', render: (_: any, r: AuthorityRuleEntity) => r.rule.strategy === 0 ? '白名单' : '黑名单' },
    {
      title: '操作', key: 'action',
      render: (_: any, record: AuthorityRuleEntity) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record)}>删除</Button>
        </Space>
      ),
    },
  ];

  return (
    <Card title={`授权规则 - ${app}`} extra={<Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
      {loadError && <Alert type="error" message={loadError} style={{ marginBottom: 16 }} closable />}
      <Table rowKey="id" columns={columns} dataSource={rules} loading={loading} pagination={{ pageSize: 10 }} />
      <AuthorityRuleDialog open={dialogOpen} title={dialogMode === 'add' ? '新增授权规则' : '编辑授权规则'} mode={dialogMode} record={currentRule} onOk={handleDialogOk} onCancel={() => setDialogOpen(false)} />
    </Card>
  );
}
