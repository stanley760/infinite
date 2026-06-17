import { Form, Input, Select, Radio, Modal } from 'antd';
import type { AuthorityRuleEntity, AuthorityRule } from '@/types/api';

interface AuthorityRuleDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: AuthorityRuleEntity | null;
  onOk: (values: AuthorityRuleEntity) => void;
  onCancel: () => void;
}

export default function AuthorityRuleDialog({ open, title, mode, record, onOk, onCancel }: AuthorityRuleDialogProps) {
  const [form] = Form.useForm();

  return (
    <Modal title={title} open={open} onOk={() => form.submit()} onCancel={onCancel} width={680} destroyOnClose>
      <Form
        form={form}
        labelCol={{ span: 6 }}
        wrapperCol={{ span: 16 }}
        initialValues={
          record || { rule: { strategy: 0, limitApp: '' } }
        }
        onFinish={(values: any) => {
          onOk(values);
        }}
      >
        <Form.Item name={['rule', 'resource']} label="资源名" rules={[{ required: true, message: '资源名称不能为空' }]}>
          <Input />
        </Form.Item>
        <Form.Item name={['rule', 'limitApp']} label="流控应用" rules={[{ required: true, message: '流控针对应用不能为空' }]}>
          <Input />
        </Form.Item>
        <Form.Item name={['rule', 'strategy']} label="授权类型" rules={[{ required: true, message: '必须选择黑白名单模式' }]}>
          <Radio.Group>
            <Radio value={0}>白名单</Radio>
            <Radio value={1}>黑名单</Radio>
          </Radio.Group>
        </Form.Item>
        {mode === 'edit' && <Form.Item name="id" hidden><Input /></Form.Item>}
        <Form.Item name="app" hidden><Input /></Form.Item>
        <Form.Item name="ip" hidden><Input /></Form.Item>
        <Form.Item name="port" hidden><Input /></Form.Item>
      </Form>
    </Modal>
  );
}
