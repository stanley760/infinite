import { Form, Input, InputNumber, Select, Switch, Button, Space, Modal } from 'antd';
import { PlusOutlined, DeleteOutlined } from '@ant-design/icons';
import type { ParamFlowRuleEntity, ParamFlowItem } from '@/types/api';

interface ParamFlowRuleDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: ParamFlowRuleEntity | null;
  onOk: (values: ParamFlowRuleEntity) => void;
  onCancel: () => void;
}

const classTypeOptions = ['int', 'double', 'java.lang.String', 'long', 'float', 'char', 'byte'].map((t) => ({ label: t, value: t }));

export default function ParamFlowRuleDialog({ open, title, mode, record, onOk, onCancel }: ParamFlowRuleDialogProps) {
  const [form] = Form.useForm();

  return (
    <Modal title={title} open={open} onOk={() => form.submit()} onCancel={onCancel} width={680} destroyOnClose>
      <Form
        form={form}
        labelCol={{ span: 6 }}
        wrapperCol={{ span: 16 }}
        initialValues={
          record || {
            rule: {
              grade: 1, paramFlowItemList: [], count: 0, durationInSec: 1,
              limitApp: 'default', controlBehavior: 0, burstCount: 0, maxQueueingTimeMs: 0,
              clusterMode: false, clusterConfig: { thresholdType: 0, fallbackToLocalWhenFail: true },
            },
          }
        }
        onFinish={(values: any) => onOk(values)}
      >
        <Form.Item name={['rule', 'resource']} label="资源名" rules={[{ required: true, message: '资源名称不能为空' }]}>
          <Input />
        </Form.Item>
        <Form.Item name={['rule', 'paramIdx']} label="参数索引" rules={[{ required: true, message: '热点参数索引必须大于等于 0' }]}>
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name={['rule', 'count']} label="限流阈值" rules={[{ required: true, message: '限流阈值必须大于等于 0' }]}>
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name={['rule', 'durationInSec']} label="统计窗口 (秒)">
          <InputNumber min={1} style={{ width: '100%' }} />
        </Form.Item>

        <Form.Item label="参数例外项">
          <Form.List name={['rule', 'paramFlowItemList']}>
            {(fields, { add, remove }) => (
              <>
                {fields.map(({ key, name, ...restField }) => (
                  <Space key={key} style={{ display: 'flex', marginBottom: 8 }} align="baseline">
                    <Form.Item {...restField} name={[name, 'object']} rules={[{ required: true, message: '参数值' }]}>
                      <Input placeholder="参数值" style={{ width: 120 }} />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, 'classType']} rules={[{ required: true, message: '类型' }]}>
                      <Select options={classTypeOptions} style={{ width: 140 }} placeholder="类型" />
                    </Form.Item>
                    <Form.Item {...restField} name={[name, 'count']} rules={[{ required: true, message: '阈值' }]}>
                      <InputNumber min={0} placeholder="阈值" style={{ width: 100 }} />
                    </Form.Item>
                    <Button type="link" danger icon={<DeleteOutlined />} onClick={() => remove(name)} />
                  </Space>
                ))}
                <Form.Item>
                  <Button type="dashed" onClick={() => add({ object: '', classType: 'int', count: 0 })} block icon={<PlusOutlined />}>
                    添加例外项
                  </Button>
                </Form.Item>
              </>
            )}
          </Form.List>
        </Form.Item>

        {mode === 'edit' && <Form.Item name="id" hidden><Input /></Form.Item>}
        <Form.Item name="app" hidden><Input /></Form.Item>
        <Form.Item name="ip" hidden><Input /></Form.Item>
        <Form.Item name="port" hidden><InputNumber /></Form.Item>
      </Form>
    </Modal>
  );
}
