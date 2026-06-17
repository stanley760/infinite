import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Select, Form, InputNumber, Input, Button, Modal, message, Alert, Descriptions, Space, Switch } from 'antd';
import { useMachineSelect } from '@/hooks/useMachineSelect';
import { fetchClusterUniversalStateSingle, modifyClusterConfig } from '@/api/cluster';
import { isApiSuccess } from '@/types/api';

const CLUSTER_MODE_CLIENT = 0;
const CLUSTER_MODE_SERVER = 1;

interface StateVO {
  currentMode?: number;
  stateInfo?: { mode: number };
  server?: {
    namespaceSet?: string[];
    namespaceSetStr?: string;
    transport?: { port: number; idleSeconds?: number };
    flow?: { maxAllowedQps: number };
  };
  client?: {
    clientConfig?: {
      serverHost: string;
      serverPort: number;
      requestTimeout: number;
    };
  };
}

function convertSetToString(set?: string[]): string {
  if (!set) return '';
  let s = '';
  for (let i = 0; i < set.length; i++) {
    s += set[i];
    if (i < set.length - 1) s += ',';
  }
  return s;
}

function convertStrToNamespaceSet(str?: string): string[] {
  if (!str) return [];
  return str.split(',').map((v) => v.trim()).filter(Boolean);
}

export default function ClusterSingleConfig() {
  const { app } = useParams<{ app: string }>();
  const { macInputOptions, macInputModel, setMacInputModel, selectedIp, selectedPort } = useMachineSelect();

  const [stateVO, setStateVO] = useState<StateVO | null>(null);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | undefined>();
  const [form] = Form.useForm();

  const fetchState = useCallback(async () => {
    if (!app || !selectedIp || !selectedPort) return;
    setLoading(true);
    setLoadError(undefined);
    try {
      const res = await fetchClusterUniversalStateSingle(app, selectedIp, selectedPort);
      if (isApiSuccess(res.data) && res.data.data) {
        const data = res.data.data;
        // The API response has stateInfo, server, client inside state object
        const stateData = data.state || data;
        const vo: StateVO = {
          currentMode: stateData.stateInfo?.mode,
          stateInfo: stateData.stateInfo,
          server: stateData.server,
          client: stateData.client,
        };
        if (stateData.server?.namespaceSet) {
          vo.server!.namespaceSetStr = convertSetToString(stateData.server.namespaceSet);
        }
        setStateVO(vo);
      } else {
        setStateVO(null);
        if (res.data.code === 4041) {
          setLoadError(`机器 ${selectedIp}:${selectedPort} 的 Sentinel 客户端版本不支持集群限流，请升级至 1.4.0 以上版本并引入相关依赖。`);
        } else {
          setLoadError(res.data.msg);
        }
      }
    } catch {
      setStateVO(null);
      setLoadError('未知错误');
    } finally {
      setLoading(false);
    }
  }, [app, selectedIp, selectedPort]);

  useEffect(() => { fetchState(); }, [fetchState]);

  useEffect(() => {
    if (stateVO) {
      const mode = stateVO.currentMode ?? stateVO.stateInfo?.mode;
      if (mode === CLUSTER_MODE_CLIENT && stateVO.client?.clientConfig) {
        form.setFieldsValue({
          clientServerHost: stateVO.client.clientConfig.serverHost,
          clientServerPort: stateVO.client.clientConfig.serverPort,
          clientRequestTimeout: stateVO.client.clientConfig.requestTimeout,
        });
      } else if (mode === CLUSTER_MODE_SERVER && stateVO.server) {
        form.setFieldsValue({
          serverPort: stateVO.server.transport?.port,
          serverNamespaceSetStr: stateVO.server.namespaceSetStr || '',
          serverMaxAllowedQps: stateVO.server.flow?.maxAllowedQps,
        });
      }
    }
  }, [stateVO, form]);

  const handleSave = async () => {
    const values = await form.validateFields();
    if (!app || !selectedIp || !selectedPort) return;

    Modal.confirm({
      title: '是否确定修改集群限流配置？',
      onOk: async () => {
        const mode = stateVO?.currentMode ?? stateVO?.stateInfo?.mode;
        try {
          let res;
          if (mode === CLUSTER_MODE_CLIENT) {
            res = await modifyClusterConfig({
              app, ip: selectedIp, port: selectedPort,
              mode: CLUSTER_MODE_CLIENT,
              clientConfig: {
                serverHost: values.clientServerHost,
                serverPort: values.clientServerPort,
                requestTimeout: values.clientRequestTimeout,
              },
            });
          } else {
            res = await modifyClusterConfig({
              app, ip: selectedIp, port: selectedPort,
              mode: CLUSTER_MODE_SERVER,
              flowConfig: { maxAllowedQps: values.serverMaxAllowedQps },
              transportConfig: { port: values.serverPort },
              namespaceSet: convertStrToNamespaceSet(values.serverNamespaceSetStr),
            });
          }
          if (isApiSuccess(res.data) && res.data.data) {
            message.success(mode === CLUSTER_MODE_CLIENT ? '修改集群限流客户端配置成功' : '修改集群限流服务端配置成功');
            fetchState();
          } else {
            if (res.data.code === 4041) {
              message.error(`机器 ${selectedIp}:${selectedPort} 的 Sentinel 客户端版本不支持集群限流，请升级至 1.4.0 以上版本并引入相关依赖。`);
            } else {
              message.error('修改失败：' + (res.data.msg || ''));
            }
          }
        } catch { message.error('未知错误'); }
      },
    });
  };

  const mode = stateVO?.currentMode ?? stateVO?.stateInfo?.mode;

  return (
    <Card title={`单机集群配置 - ${app}`} extra={<Button type="primary" onClick={handleSave}>保存配置</Button>}>
      <Select style={{ width: 250, marginBottom: 16 }} value={macInputModel} onChange={setMacInputModel} options={macInputOptions} placeholder="选择机器" showSearch />

      {loadError && <Alert type="error" message={loadError} style={{ marginBottom: 16 }} closable />}

      {!stateVO && !loading && !loadError && <Alert type="info" message="请选择机器" />}

      {stateVO && (
        <>
          <Descriptions bordered size="small" style={{ marginBottom: 16 }}>
            <Descriptions.Item label="当前模式">
              {mode === CLUSTER_MODE_CLIENT ? 'Client' : mode === CLUSTER_MODE_SERVER ? 'Server' : '未启动'}
            </Descriptions.Item>
          </Descriptions>

          <Form form={form} labelCol={{ span: 6 }} wrapperCol={{ span: 16 }}>
            {mode === CLUSTER_MODE_CLIENT && (
              <>
                <Form.Item name="clientServerHost" label="Server IP" rules={[{ required: true, message: '请输入有效的 Token Server IP' }]}>
                  <Input />
                </Form.Item>
                <Form.Item name="clientServerPort" label="Server 端口" rules={[{ required: true, message: '请输入有效的端口' }]}>
                  <InputNumber min={1} max={65535} style={{ width: '100%' }} />
                </Form.Item>
                <Form.Item name="clientRequestTimeout" label="请求超时 (ms)" rules={[{ required: true, message: '请输入有效的超时时长' }]}>
                  <InputNumber min={1} style={{ width: '100%' }} />
                </Form.Item>
              </>
            )}
            {mode === CLUSTER_MODE_SERVER && (
              <>
                <Form.Item name="serverPort" label="Token Server 端口" rules={[{ required: true, message: '请输入有效的端口' }]}>
                  <InputNumber min={1} max={65535} style={{ width: '100%' }} />
                </Form.Item>
                <Form.Item name="serverNamespaceSetStr" label="命名空间集合" rules={[{ required: true, message: '请输入有效的命名空间集合' }]}
                  extra="多个 namespace 以 , 分隔">
                  <Input />
                </Form.Item>
                <Form.Item name="serverMaxAllowedQps" label="最大允许 QPS" rules={[{ required: true, message: '请输入有效的最大允许 QPS' }]}>
                  <InputNumber min={0} style={{ width: '100%' }} />
                </Form.Item>
              </>
            )}
          </Form>
        </>
      )}
    </Card>
  );
}
