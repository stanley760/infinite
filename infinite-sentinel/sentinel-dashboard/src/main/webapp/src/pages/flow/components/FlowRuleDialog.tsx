import { Form, Input, InputNumber, Select, Switch, Modal } from 'antd';
import type { FlowRule } from '@/types/api';

interface FlowRuleDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: FlowRule | null;
  onOk: (values: FlowRule) => void;
  onCancel: () => void;
}

const gradeOptions = [
  { label: '线程数', value: 0 },
  { label: 'QPS', value: 1 },
];

const strategyOptions = [
  { label: '直接', value: 0 },
  { label: '关联', value: 1 },
  { label: '链路', value: 2 },
];

const controlBehaviorOptions = [
  { label: '快速失败', value: 0 },
  { label: 'Warm Up', value: 1 },
  { label: '排队等待', value: 2 },
];

const thresholdTypeOptions = [
  { label: '集群均摊', value: 0 },
  { label: '集群总体', value: 1 },
];

export default function FlowRuleDialog({ open, title, mode, record, onOk, onCancel }: FlowRuleDialogProps) {
  const [form] = Form.useForm();

  const grade = Form.useWatch('grade', form);
  const strategy = Form.useWatch('strategy', form);
  const controlBehavior = Form.useWatch('controlBehavior', form);
  const clusterMode = Form.useWatch('clusterMode', form);

  return (
    <Modal
      title={title}
      open={open}
      onOk={() => form.submit()}
      onCancel={onCancel}
      width={680}
      destroyOnClose
    >
      <Form
        form={form}
        labelCol={{ span: 6 }}
        wrapperCol={{ span: 16 }}
        initialValues={
          record || {
            grade: 1,
            strategy: 0,
            controlBehavior: 0,
            limitApp: 'default',
            clusterMode: false,
            clusterConfig: { thresholdType: 0, fallbackToLocalWhenFail: true },
          }
        }
        onFinish={onOk}
      >
        <Form.Item name="resource" label="资源名" rules={[{ required: true, message: '资源名不能为空' }]}>
          <Input />
        </Form.Item>
        <Form.Item name="limitApp" label="流控应用" rules={[{ required: true, message: '流控应用不能为空' }]}>
          <Input />
        </Form.Item>
        <Form.Item name="grade" label="阈值类型">
          <Select options={gradeOptions} />
        </Form.Item>
        <Form.Item name="count" label="阈值" rules={[{ required: true, message: '阈值不能为空' }]}>
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="strategy" label="流控模式">
          <Select options={strategyOptions} />
        </Form.Item>
        {(strategy === 1 || strategy === 2) && (
          <Form.Item name="refResource" label="关联资源" rules={[{ required: true, message: '请填写关联资源' }]}>
            <Input />
          </Form.Item>
        )}
        <Form.Item name="controlBehavior" label="流控效果">
          <Select options={controlBehaviorOptions} />
        </Form.Item>
        {controlBehavior === 1 && (
          <Form.Item name="warmUpPeriodSec" label="预热时长 (秒)" rules={[{ required: true, message: '预热时长不能为空' }]}>
            <InputNumber min={1} style={{ width: '100%' }} />
          </Form.Item>
        )}
        {controlBehavior === 2 && (
          <Form.Item name="maxQueueingTimeMs" label="排队超时时间 (ms)" rules={[{ required: true, message: '排队超时时间不能为空' }]}>
            <InputNumber min={1} style={{ width: '100%' }} />
          </Form.Item>
        )}
        <Form.Item name="clusterMode" label="集群模式" valuePropName="checked">
          <Switch />
        </Form.Item>
        {clusterMode && (
          <>
            <Form.Item name={['clusterConfig', 'thresholdType']} label="集群阈值类型">
              <Select options={thresholdTypeOptions} />
            </Form.Item>
            <Form.Item name={['clusterConfig', 'fallbackToLocalWhenFail']} label="失败后降级到本地" valuePropName="checked">
              <Switch />
            </Form.Item>
          </>
        )}
        {mode === 'edit' && <Form.Item name="id" hidden><InputNumber /></Form.Item>}
        <Form.Item name="app" hidden><Input /></Form.Item>
        <Form.Item name="ip" hidden><Input /></Form.Item>
        <Form.Item name="port" hidden><InputNumber /></Form.Item>
      </Form>
    </Modal>
  );
}
