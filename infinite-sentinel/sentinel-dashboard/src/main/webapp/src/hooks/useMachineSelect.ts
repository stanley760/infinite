import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { getAppMachines } from '@/api/machine';
import type { MachineInfo } from '@/types/api';

interface UseMachineSelectResult {
  machines: MachineInfo[];
  macInputOptions: { label: string; value: string }[];
  macInputModel: string;
  setMacInputModel: (val: string) => void;
  selectedIp: string;
  selectedPort: number;
  loading: boolean;
}

/**
 * 通用机器选择 Hook
 * - 从 URL 参数获取 app
 * - 获取健康机器列表
 * - 自动选中第一台
 * - 解析 ip:port
 */
export function useMachineSelect(): UseMachineSelectResult {
  const { app } = useParams<{ app: string }>();
  const [machines, setMachines] = useState<MachineInfo[]>([]);
  const [macInputOptions, setMacInputOptions] = useState<{ label: string; value: string }[]>([]);
  const [macInputModel, setMacInputModel] = useState('');
  const [loading, setLoading] = useState(false);

  const fetchMachines = useCallback(async () => {
    if (!app) return;
    setLoading(true);
    try {
      const res = await getAppMachines(app);
      const data = res.data;
      if (data.code === 0 && data.data) {
        const healthyMachines = data.data.filter((m) => m.healthy);
        setMachines(data.data);
        const options = healthyMachines.map((m) => ({
          label: `${m.ip}:${m.port}`,
          value: `${m.ip}:${m.port}`,
        }));
        setMacInputOptions(options);
        if (options.length > 0 && !macInputModel) {
          setMacInputModel(options[0].value);
        }
      } else {
        setMachines([]);
        setMacInputOptions([]);
      }
    } catch {
      setMachines([]);
      setMacInputOptions([]);
    } finally {
      setLoading(false);
    }
  }, [app]);

  useEffect(() => {
    fetchMachines();
  }, [fetchMachines]);

  const [selectedIp, selectedPort] = macInputModel
    ? macInputModel.split(':')
    : ['', 0];
  const port = typeof selectedPort === 'string' ? parseInt(selectedPort, 10) : selectedPort;

  return {
    machines,
    macInputOptions,
    macInputModel,
    setMacInputModel,
    selectedIp,
    selectedPort: isNaN(port) ? 0 : port,
    loading,
  };
}
