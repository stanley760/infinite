import { Form, Input, InputNumber, Select, Modal } from 'antd';
import type { SystemRule } from '@/types/api';

interface SystemRuleDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: SystemRule | null;
  onOk: (values: SystemRule) => void;
  onCancel: () => void;
}

const gradeOptions = [
  { label: 'LOAD', value: 0 },
  { label: 'RT', value: 1 },
  { label: '线程数', value: 2 },
  { label: 'QPS', value: 3 },
  { label: 'CPU 使用率', value: 4 },
];

export default function SystemRuleDialog({ open, title, mode, record, onOk, onCancel }: SystemRuleDialogProps) {
  const [form] = Form.useForm();
  const grade = Form.useWatch('grade', form);

  return (
    <Modal title={title} open={open} onOk={() => form.submit()} onCancel={onCancel} width={680} destroyOnClose>
      <Form
        form={form}
        labelCol={{ span: 6 }}
        wrapperCol={{ span: 16 }}
        initialValues={record || { grade: 0 }}
        onFinish={onOk}
      >
        <Form.Item name="grade" label="阈值类型">
          <Select options={gradeOptions} />
        </Form.Item>
        {grade === 0 && (
          <Form.Item name="highestSystemLoad" label="系统负载 (LOAD)" rules={[{ required: true, message: '请输入系统负载阈值' }]}>
            <InputNumber style={{ width: '100%' }} />
          </Form.Item>
        )}
        {grade === 1 && (
          <Form.Item name="avgRt" label="平均 RT" rules={[{ required: true, message: '请输入平均响应时间阈值' }]}>
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
        )}
        {grade === 2 && (
          <Form.Item name="maxThread" label="最大线程数" rules={[{ required: true, message: '请输入最大线程数阈值' }]}>
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
        )}
        {grade === 3 && (
          <Form.Item name="qps" label="QPS" rules={[{ required: true, message: '请输入 QPS 阈值' }]}>
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
        )}
        {grade === 4 && (
          <Form.Item name="highestCpuUsage" label="CPU 使用率" rules={[{ required: true, message: '请输入 CPU 使用率阈值' }]}
            extra="范围 [0.0, 1.0]，对应 0% - 100%">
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
