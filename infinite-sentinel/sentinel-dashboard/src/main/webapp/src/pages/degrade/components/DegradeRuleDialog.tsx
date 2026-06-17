import { Form, Input, InputNumber, Select, Modal } from 'antd';
import type { DegradeRule } from '@/types/api';

interface DegradeRuleDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: DegradeRule | null;
  onOk: (values: DegradeRule) => void;
  onCancel: () => void;
}

const gradeOptions = [
  { label: '慢调用比例', value: 0 },
  { label: '异常比例', value: 1 },
  { label: '异常数', value: 2 },
];

export default function DegradeRuleDialog({ open, title, mode, record, onOk, onCancel }: DegradeRuleDialogProps) {
  const [form] = Form.useForm();
  const grade = Form.useWatch('grade', form);

  return (
    <Modal title={title} open={open} onOk={() => form.submit()} onCancel={onCancel} width={680} destroyOnClose>
      <Form
        form={form}
        labelCol={{ span: 6 }}
        wrapperCol={{ span: 16 }}
        initialValues={
          record || {
            grade: 0, limitApp: 'default', minRequestAmount: 5, statIntervalMs: 1000,
          }
        }
        onFinish={onOk}
      >
        <Form.Item name="resource" label="资源名" rules={[{ required: true, message: '资源名称不能为空' }]}>
          <Input />
        </Form.Item>
        <Form.Item name="limitApp" label="流控应用" rules={[{ required: true }]}>
          <Input />
        </Form.Item>
        <Form.Item name="grade" label="熔断策略">
          <Select options={gradeOptions} />
        </Form.Item>
        <Form.Item name="count" label="阈值" rules={[{ required: true, message: '降级阈值不能为空' }]}
          extra={grade === 1 ? '异常比率范围 [0.0, 1.0]' : ''}>
          <InputNumber min={0} max={grade === 1 ? 1 : undefined} step={grade === 1 ? 0.01 : 1} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="timeWindow" label="熔断时长 (秒)" rules={[{ required: true, message: '熔断时长必须大于 0' }]}>
          <InputNumber min={1} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="minRequestAmount" label="最小请求数" rules={[{ required: true, message: '最小请求数需大于 0' }]}>
          <InputNumber min={1} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="statIntervalMs" label="统计窗口时长 (ms)" rules={[{ required: true, message: '统计窗口时长需大于 0' }]}
          extra="最大 120000ms">
          <InputNumber min={1} max={120000} style={{ width: '100%' }} />
        </Form.Item>
        {grade === 0 && (
          <Form.Item name="slowRatioThreshold" label="慢调用比例阈值" rules={[{ required: true, message: '慢调用比率不能为空' }]}
            extra="范围 [0.0, 1.0]">
            <InputNumber min={0} max={1} step={0.01} style={{ width: '100%' }} />
          </Form.Item>
        )}
        {mode === 'edit' && <Form.Item name="id" hidden><InputNumber /></Form.Item>}
        <Form.Item name="app" hidden><Input /></Form.Item>
        <Form.Item name="ip" hidden><Input /></Form.Item>
        <Form.Item name="port" hidden><InputNumber /></Form.Item>
      </Form>
    </Modal>
  );
}
