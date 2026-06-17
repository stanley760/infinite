import { Card, Typography } from 'antd';

const { Title, Paragraph } = Typography;

export default function HomePage() {
  return (
    <Card>
      <Typography>
        <Title level={3}>Sentinel Dashboard</Title>
        <Paragraph>
          Sentinel 是面向分布式服务架构的流量控制组件，主要以流量为切入点，从流量控制、熔断降级、系统负载保护等多个维度来帮助您保障服务的稳定性。
        </Paragraph>
        <Paragraph>
          本 Dashboard 提供以下功能：
        </Paragraph>
        <ul>
          <li>机器列表及状态监控</li>
          <li>资源名实时监控</li>
          <li>流控规则管理</li>
          <li>降级规则管理</li>
          <li>系统保护规则管理</li>
          <li>授权规则管理</li>
          <li>热点参数规则管理</li>
          <li>集群流控管理</li>
          <li>网关规则管理</li>
        </ul>
        <Paragraph>
          请在左侧菜单选择应用和功能模块。
        </Paragraph>
      </Typography>
    </Card>
  );
}
