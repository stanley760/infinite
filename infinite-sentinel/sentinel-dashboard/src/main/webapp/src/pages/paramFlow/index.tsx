import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Select, Modal, message, Space, Alert } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { queryMachineRules, addNewRule, saveRule, deleteRule } from '@/api/paramFlow';
import ParamFlowRuleDialog from './components/ParamFlowRuleDialog';
import type { ParamFlowRuleEntity } from '@/types/api';
import { isApiSuccess } from '@/types/api';

export default function ParamFlowPage() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [rules, setRules] = useState<ParamFlowRuleEntity[]>([]);
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [dialogMode, setDialogMode] = useState<'add' | 'edit'>('add');
  const [currentRule, setCurrentRule] = useState<ParamFlowRuleEntity | null>(null);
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
        if (res.data.code === 4041) {
          setLoadError(`机器 ${selectedIp}:${selectedPort} 的 Sentinel 客户端版本不支持热点参数限流功能，请升级至 0.2.0 以上版本并引入 sentinel-parameter-flow-control 依赖。`);
        } else {
          setLoadError(res.data.msg);
        }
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
    setCurrentRule({
      app, ip: selectedIp, port: selectedPort,
      rule: {
        resource: '', grade: 1, paramFlowItemList: [], count: 0,
        durationInSec: 1, limitApp: 'default', controlBehavior: 0,
        burstCount: 0, maxQueueingTimeMs: 0, clusterMode: false,
        clusterConfig: { thresholdType: 0, fallbackToLocalWhenFail: true },
        paramIdx: 0,
      },
    });
    setDialogOpen(true);
  };

  const handleEdit = (rule: ParamFlowRuleEntity) => {
    setDialogMode('edit');
    if (rule.rule.durationInSec === undefined) {
      rule.rule.durationInSec = 1;
    }
    setCurrentRule({ ...rule });
    setDialogOpen(true);
  };

  const handleDelete = (rule: ParamFlowRuleEntity) => {
    Modal.confirm({
      title: '删除热点规则',
      content: `资源名: ${rule.rule.resource}, 热点参数索引: ${rule.rule.paramIdx}, 限流阈值: ${rule.rule.count}`,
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

  const handleDialogOk = async (values: ParamFlowRuleEntity) => {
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
    { title: '资源名', key: 'resource', render: (_: any, r: ParamFlowRuleEntity) => r.rule.resource },
    { title: '参数索引', key: 'paramIdx', render: (_: any, r: ParamFlowRuleEntity) => r.rule.paramIdx },
    { title: '限流模式', key: 'grade', render: (_: any, r: ParamFlowRuleEntity) => r.rule.grade === 1 ? 'QPS' : '未知' },
    { title: '限流阈值', key: 'count', render: (_: any, r: ParamFlowRuleEntity) => r.rule.count },
    {
      title: '参数例外项',
      key: 'paramFlowItemList',
      render: (_: any, r: ParamFlowRuleEntity) => {
        const items = r.rule.paramFlowItemList || [];
        if (items.length === 0) return '-';
        return items.map((item, i) => (
          <span key={i}>{item.object}({item.classType}): {item.count}{i < items.length - 1 ? '; ' : ''}</span>
        ));
      },
    },
    {
      title: '操作', key: 'action',
      render: (_: any, record: ParamFlowRuleEntity) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => handleDelete(record)}>删除</Button>
        </Space>
      ),
    },
  ];

  return (
    <Card title={`热点参数规则 - ${app}`} extra={<Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>新增</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />
      {loadError && <Alert type="error" message={loadError} style={{ marginBottom: 16 }} closable />}
      <Table rowKey="id" columns={columns} dataSource={rules} loading={loading} pagination={{ pageSize: 10 }} />
      <ParamFlowRuleDialog open={dialogOpen} title={dialogMode === 'add' ? '新增热点规则' : '编辑热点规则'} mode={dialogMode} record={currentRule} onOk={handleDialogOk} onCancel={() => setDialogOpen(false)} />
    </Card>
  );
}
