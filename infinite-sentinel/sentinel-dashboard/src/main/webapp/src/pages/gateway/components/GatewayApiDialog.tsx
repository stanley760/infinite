import { Form, Input, Select, Button, Space, Modal } from 'antd';
import { PlusOutlined, DeleteOutlined } from '@ant-design/icons';
import type { GatewayApiDefinition, GatewayApiPredicateItem } from '@/types/api';

interface GatewayApiDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: GatewayApiDefinition | null;
  existingApiNames?: string[];
  onOk: (values: GatewayApiDefinition) => void;
  onCancel: () => void;
}

const matchStrategyOptions = [
  { label: '精确', value: 0 },
  { label: '前缀', value: 1 },
  { label: '正则', value: 2 },
];

export default function GatewayApiDialog({ open, title, mode, record, existingApiNames = [], onOk, onCancel }: GatewayApiDialogProps) {
  const [form] = Form.useForm();

  return (
    <Modal title={title} open={open} onOk={() => form.submit()} onCancel={onCancel} width={900} destroyOnClose>
      <Form
        form={form}
        labelCol={{ span: 4 }}
        wrapperCol={{ span: 18 }}
        initialValues={
          record || { predicateItems: [{ matchStrategy: 0, pattern: '' }] }
        }
        onFinish={(values: any) => {
          if (!values.apiName || values.apiName.trim() === '') {
            return;
          }
          if (!values.predicateItems || values.predicateItems.length === 0) {
            return;
          }
          if (mode === 'add' && existingApiNames.includes(values.apiName)) {
            return;
          }
          onOk(values);
        }}
      >
        <Form.Item name="apiName" label="API 名称" rules={[{ required: true, message: 'API名称不能为空' }]}>
          <Input />
        </Form.Item>

        <Form.Item label="匹配规则">
          <Form.List name="predicateItems">
            {(fields, { add, remove }) => (
              <>
                {fields.map(({ key, name, ...restField }) => (
                  <Space key={key} style={{ display: 'flex', marginBottom: 8 }} align="baseline">
                    <Form.Item {...restField} name={[name, 'matchStrategy']}>
                      <Select options={matchStrategyOptions} style={{ width: 100 }} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, 'pattern']} rules={[{ required: true, message: '匹配串不能为空' }]}>
                      <Input placeholder="匹配串" style={{ width: 300 }} />
                    </Form.Item>
                    {fields.length > 1 && (
                      <Button type="link" danger icon={<DeleteOutlined />} onClick={() => remove(name)} />
                    )}
                  </Space>
                ))}
                <Form.Item>
                  <Button type="dashed" onClick={() => add({ matchStrategy: 0, pattern: '' })} block icon={<PlusOutlined />}>
                    添加匹配规则
                  </Button>
                </Form.Item>
              </>
            )}
          </Form.List>
        </Form.Item>

        {mode === 'edit' && <Form.Item name="id" hidden><Input /></Form.Item>}
        <Form.Item name="app" hidden><Input /></Form.Item>
        <Form.Item name="ip" hidden><Input /></Form.Item>
        <Form.Item name="port" hidden><Input /></Form.Item>
      </Form>
    </Modal>
  );
}
