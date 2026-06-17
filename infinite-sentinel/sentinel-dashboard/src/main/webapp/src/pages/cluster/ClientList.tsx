import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Button, Modal, Form, InputNumber, Input, message, Alert, Space } from 'antd';
import { fetchClusterClientStateOfApp, modifyClusterConfig } from '@/api/cluster';
import { isApiSuccess } from '@/types/api';

interface ClientVO {
  ip: string;
  commandPort: number;
  id?: number;
  state?: {
    clientConfig?: {
      serverHost: string;
      serverPort: number;
      requestTimeout: number;
    };
  };
}

export default function ClusterClientList() {
  const { app } = useParams<{ app: string }>();
  const [clientVOList, setClientVOList] = useState<ClientVO[]>([]);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | undefined>();
  const [dialogOpen, setDialogOpen] = useState(false);
  const [currentClient, setCurrentClient] = useState<ClientVO | null>(null);
  const [form] = Form.useForm();

  const fetchClientInfo = useCallback(async () => {
    if (!app) return;
    setLoading(true);
    setLoadError(undefined);
    try {
      const res = await fetchClusterClientStateOfApp(app);
      if (isApiSuccess(res.data) && res.data.data) {
        setClientVOList(res.data.data);
      } else {
        setClientVOList([]);
        if (res.data.code === 4041) {
          setLoadError('该应用的 Sentinel 客户端不支持集群限流，请升级至 1.4.0 以上版本并引入相关依赖。');
        } else {
          setLoadError(res.data.msg);
        }
      }
    } catch {
      setClientVOList([]);
      setLoadError('未知错误');
    } finally {
      setLoading(false);
    }
  }, [app]);

  useEffect(() => { fetchClientInfo(); }, [fetchClientInfo]);

  const handleModifyConfig = (client: ClientVO) => {
    setCurrentClient(client);
    form.setFieldsValue({
      serverHost: client.state?.clientConfig?.serverHost,
      serverPort: client.state?.clientConfig?.serverPort,
      requestTimeout: client.state?.clientConfig?.requestTimeout,
    });
    setDialogOpen(true);
  };

  const handleSaveConfig = async () => {
    const values = await form.validateFields();
    if (!app || !currentClient) return;

    try {
      const res = await modifyClusterConfig({
        app,
        ip: currentClient.ip,
        port: currentClient.commandPort,
        mode: 0, // CLUSTER_MODE_CLIENT
        clientConfig: {
          serverHost: values.serverHost,
          serverPort: values.serverPort,
          requestTimeout: values.requestTimeout,
        },
      });
      if (isApiSuccess(res.data) && res.data.data) {
        message.success('修改 Token Client 配置成功');
        setDialogOpen(false);
        fetchClientInfo();
      } else {
        if (res.data.code === 4041) {
          message.error(`机器 ${currentClient.ip} 的 Sentinel 没有引入集群限流客户端，请升级至 1.4.0 以上版本并引入相关依赖。`);
        } else {
          message.error('修改失败：' + (res.data.msg || ''));
        }
      }
    } catch { message.error('未知错误'); }
  };

  const columns = [
    { title: 'Client IP', dataIndex: 'ip', key: 'ip' },
    {
      title: 'Server Host',
      key: 'serverHost',
      render: (_: any, r: ClientVO) => r.state?.clientConfig?.serverHost || '-',
    },
    {
      title: 'Server Port',
      key: 'serverPort',
      render: (_: any, r: ClientVO) => r.state?.clientConfig?.serverPort ?? '-',
    },
    {
      title: '请求超时 (ms)',
      key: 'requestTimeout',
      render: (_: any, r: ClientVO) => r.state?.clientConfig?.requestTimeout ?? '-',
    },
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: ClientVO) => (
        <Button type="link" size="small" onClick={() => handleModifyConfig(record)}>修改配置</Button>
      ),
    },
  ];

  return (
    <Card title={`Token Client 列表 - ${app}`}>
      {loadError && <Alert type="error" message={loadError} style={{ marginBottom: 16 }} closable />}
      <Table rowKey={(r: any) => `${r.ip}:${r.commandPort}`} columns={columns} dataSource={clientVOList} loading={loading} pagination={false} />

      <Modal
        title="修改 Token Client 配置"
        open={dialogOpen}
        onOk={handleSaveConfig}
        onCancel={() => setDialogOpen(false)}
        width={700}
      >
        <Form form={form} labelCol={{ span: 6 }} wrapperCol={{ span: 16 }}>
          <Form.Item name="serverHost" label="Server IP" rules={[{ required: true, message: '请输入有效的 Token Server IP' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="serverPort" label="Server 端口" rules={[{ required: true, message: '请输入有效的端口' }]}>
            <InputNumber min={1} max={65535} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="requestTimeout" label="请求超时 (ms)" rules={[{ required: true, message: '请输入有效的超时时长' }]}>
            <InputNumber min={1} style={{ width: '100%' }} />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
}
