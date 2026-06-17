import { useState, useEffect, useCallback, useRef } from 'react';
import { useParams } from 'react-router-dom';
import { Card, Table, Input, Space, Button, DatePicker, Empty } from 'antd';
import dayjs from 'dayjs';
import { queryTopResourceMetric } from '@/api/metric';
import type { MetricEntity } from '@/types/api';

// 简化版：由于 @ant-design/charts 可能需要额外配置，这里用纯表格 + 简单数据展示
// 如需图表可后续替换为 @ant-design/charts 的 Line 组件

export default function MetricPage() {
  const { app } = useParams<{ app: string }>();
  const [metrics, setMetrics] = useState<{ resource: string; data: MetricEntity[]; shortData: MetricEntity[] }[]>([]);
  const [loading, setLoading] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const [pageSize, setPageSize] = useState(6);
  const [totalCount, setTotalCount] = useState(0);
  const [totalPage, setTotalPage] = useState(1);
  const [searchKey, setSearchKey] = useState('');
  const [isDescOrder, setIsDescOrder] = useState(true);
  const intervalRef = useRef<ReturnType<typeof setInterval> | null>(null);

  const fetchMetrics = useCallback(async () => {
    if (!app) return;
    setLoading(true);
    try {
      const res = await queryTopResourceMetric({
        app,
        pageIndex: currentPage,
        pageSize,
        desc: isDescOrder,
        searchKey: searchKey || undefined,
      });
      const data = res.data;
      if (data.code === 0 && data.data) {
        const metricsObj = data.data.metric;
        const identityNames = Object.keys(metricsObj || {});
        const result = identityNames.map((name) => {
          const identityDatas = metricsObj[name] || [];
          return {
            resource: name,
            data: fillZeros(identityDatas),
            shortData: lastOfArray(identityDatas, 6),
          };
        });
        setMetrics(result);
        setTotalPage(data.data.totalPage);
        setTotalCount(data.data.totalCount);
      } else {
        setMetrics([]);
      }
    } catch {
      setMetrics([]);
    } finally {
      setLoading(false);
    }
  }, [app, currentPage, pageSize, isDescOrder, searchKey]);

  useEffect(() => {
    fetchMetrics();
    // 自动 10 秒刷新
    intervalRef.current = setInterval(fetchMetrics, 10000);
    return () => {
      if (intervalRef.current) clearInterval(intervalRef.current);
    };
  }, [fetchMetrics]);

  function fillZeros(metricData: MetricEntity[]): MetricEntity[] {
    if (!metricData || metricData.length === 0) return [];
    const filled: MetricEntity[] = [metricData[0]];
    let lastTime = metricData[0].timestamp / 1000;
    for (let i = 1; i < metricData.length; i++) {
      const curTime = metricData[i].timestamp / 1000;
      if (curTime > lastTime + 1) {
        for (let j = lastTime + 1; j < curTime; j++) {
          filled.push({
            timestamp: j * 1000, passQps: 0, blockQps: 0, successQps: 0,
            exceptionQps: 0, exception: 0, rt: 0, count: 0, app: '', resource: '',
          });
        }
      }
      filled.push(metricData[i]);
      lastTime = curTime;
    }
    return filled;
  }

  function lastOfArray<T>(arr: T[], n: number): T[] {
    if (!arr.length) return [];
    const rs: T[] = [];
    for (let i = 0; i < n && i < arr.length; i++) {
      rs.push(arr[arr.length - 1 - i]);
    }
    return rs;
  }

  const columns = [
    { title: '资源名', dataIndex: 'resource', key: 'resource' },
    {
      title: '通过 QPS',
      key: 'passQps',
      render: (_: any, record: any) => {
        const latest = record.shortData[0];
        return latest ? latest.passQps : '-';
      },
    },
    {
      title: '拒绝 QPS',
      key: 'blockQps',
      render: (_: any, record: any) => {
        const latest = record.shortData[0];
        return latest ? latest.blockQps : '-';
      },
    },
    {
      title: '响应时间 (ms)',
      key: 'rt',
      render: (_: any, record: any) => {
        const latest = record.shortData[0];
        return latest ? latest.rt : '-';
      },
    },
  ];

  return (
    <Card
      title={`实时监控 - ${app}`}
      extra={
        <Space>
          <Button type={isDescOrder ? 'primary' : 'default'} onClick={() => setIsDescOrder(true)}>降序</Button>
          <Button type={!isDescOrder ? 'primary' : 'default'} onClick={() => setIsDescOrder(false)}>升序</Button>
        </Space>
      }
    >
      <Space style={{ marginBottom: 16 }}>
        <Input.Search
          placeholder="搜索资源名"
          onSearch={setSearchKey}
          onChange={(e) => !e.target.value && setSearchKey('')}
          style={{ width: 250 }}
          allowClear
        />
      </Space>
      {metrics.length === 0 && !loading ? (
        <Empty description="暂无监控数据" />
      ) : (
        metrics.map((metric, idx) => (
          <Card
            key={metric.resource}
            size="small"
            title={metric.resource}
            style={{ marginBottom: 12 }}
          >
            <Table
              size="small"
              columns={[
                { title: '时间', dataIndex: 'timestamp', key: 'timestamp', render: (v: number) => new Date(v).toLocaleString() },
                { title: '通过 QPS', dataIndex: 'passQps', key: 'passQps' },
                { title: '拒绝 QPS', dataIndex: 'blockQps', key: 'blockQps' },
                { title: '成功 QPS', dataIndex: 'successQps', key: 'successQps' },
                { title: '异常', dataIndex: 'exception', key: 'exception' },
                { title: 'RT (ms)', dataIndex: 'rt', key: 'rt' },
              ]}
              dataSource={metric.shortData}
              rowKey="timestamp"
              pagination={false}
            />
          </Card>
        ))
      )}
    </Card>
  );
}
