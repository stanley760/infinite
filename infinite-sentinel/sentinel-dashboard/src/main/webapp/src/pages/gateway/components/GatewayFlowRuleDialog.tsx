import { Form, Input, InputNumber, Select, Radio, Modal } from 'antd';
import type { GatewayFlowRule, GatewayParamFlowItem } from '@/types/api';

interface GatewayFlowRuleDialogProps {
  open: boolean;
  title: string;
  mode: 'add' | 'edit';
  record: GatewayFlowRule | null;
  apiNames?: string[];
  onOk: (values: GatewayFlowRule) => void;
  onCancel: () => void;
}

const resourceModeOptions = [
  { label: '路由 ID', value: 0 },
  { label: 'API 分组', value: 1 },
];

const gradeOptions = [
  { label: 'QPS', value: 1 },
];

const controlBehaviorOptions = [
  { label: '快速失败', value: 0 },
  { label: '排队等待', value: 2 },
];

const intervalUnitOptions = [
  { label: '秒', value: 0 },
  { label: '分', value: 1 },
  { label: '时', value: 2 },
  { label: '天', value: 3 },
];

const parseStrategyOptions = [
  { label: '客户端 IP', value: 1 },
  { label: 'HOST', value: 0 },
  { label: 'Header', value: 2 },
  { label: 'URL 参数', value: 3 },
  { label: 'Cookie', value: 4 },
];

export default function GatewayFlowRuleDialog({ open, title, mode, record, apiNames = [], onOk, onCancel }: GatewayFlowRuleDialogProps) {
  const [form] = Form.useForm();
  const resourceMode = Form.useWatch('resourceMode', form);
  const useParamItem = Form.useWatch(['_useParamItem'], form);
  const parseStrategy = Form.useWatch(['paramItem', 'parseStrategy'], form);

  return (
    <Modal title={title} open={open} onOk={() => form.submit()} onCancel={onCancel} width={780} destroyOnClose>
      <Form
        form={form}
        labelCol={{ span: 6 }}
        wrapperCol={{ span: 16 }}
        initialValues={
          record || {
            grade: 1, resourceMode: 0, controlBehavior: 0,
            interval: 1, intervalUnit: 0, burst: 0, maxQueueingTimeoutMs: 0,
          }
        }
        onFinish={(values: any) => {
          // 处理 paramItem
          if (!values._useParamItem) {
            values.paramItem = null;
          }
          delete values._useParamItem;
          onOk(values);
        }}
      >
        <Form.Item name="resourceMode" label="资源模式">
          <Radio.Group>
            <Radio value={0}>路由 ID</Radio>
            <Radio value={1}>API 分组</Radio>
          </Radio.Group>
        </Form.Item>
        {resourceMode === 1 && apiNames.length > 0 ? (
          <Form.Item name="resource" label="API 名称" rules={[{ required: true, message: 'API名称不能为空' }]}>
            <Select options={apiNames.map((n) => ({ label: n, value: n }))} placeholder="选择 API" />
          </Form.Item>
        ) : (
          <Form.Item name="resource" label={resourceMode === 0 ? '路由 ID' : 'API 名称'} rules={[{ required: true, message: '不能为空' }]}>
            <Input />
          </Form.Item>
        )}
        <Form.Item name="grade" label="阈值类型">
          <Select options={gradeOptions} />
        </Form.Item>
        <Form.Item name="count" label="阈值" rules={[{ required: true, message: '阈值不能为空' }]}>
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="controlBehavior" label="流控效果">
          <Select options={controlBehaviorOptions} />
        </Form.Item>
        <Form.Item name="interval" label="统计窗口">
          <InputNumber min={1} style={{ width: '50%' }} />
        </Form.Item>
        <Form.Item name="intervalUnit" label="窗口单位">
          <Select options={intervalUnitOptions} style={{ width: '50%' }} />
        </Form.Item>
        <Form.Item name="burst" label="应对突发请求数">
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="maxQueueingTimeoutMs" label="排队超时时间 (ms)">
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>

        <Form.Item name="_useParamItem" label="参数属性" valuePropName="checked">
          <Radio.Group>
            <Radio value={false}>不使用</Radio>
            <Radio value={true}>使用</Radio>
          </Radio.Group>
        </Form.Item>

        {useParamItem && (
          <>
            <Form.Item name={['paramItem', 'parseStrategy']} label="参数提取策略">
              <Select options={parseStrategyOptions} />
            </Form.Item>
            {(parseStrategy === 2 || parseStrategy === 3 || parseStrategy === 4) && (
              <Form.Item name={['paramItem', 'fieldName']} label="参数名称" rules={[{ required: true, message: '参数名称不能为空' }]}>
                <Input />
              </Form.Item>
            )}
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
