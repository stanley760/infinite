import { useState, useEffect } from 'react';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import { Layout, Menu, Button, Select } from 'antd';
import {
  HomeOutlined,
  DesktopOutlined,
  UnorderedListOutlined,
  StopOutlined,
  SafetyCertificateOutlined,
  ThunderboltOutlined,
  DashboardOutlined,
  ClusterOutlined,
  ApiOutlined,
  LogoutOutlined,
  CloudServerOutlined,
  PartitionOutlined,
  SettingOutlined,
  AreaChartOutlined,
} from '@ant-design/icons';
import { getApps } from '@/api/app';
import { useAuthStore } from '@/store/auth';
import type { AppInfo } from '@/types/api';

const { Sider, Header, Content } = Layout;

/** 构建普通应用菜单 */
function buildNormalAppMenu(app: string) {
  const basePath = `/dashboard`;
  return [
    { key: `${basePath}/app/${app}`, icon: <DesktopOutlined />, label: '机器列表' },
    { key: `${basePath}/identity/${app}`, icon: <UnorderedListOutlined />, label: '资源名列表' },
    { key: `${basePath}/v2/flow/${app}`, icon: <StopOutlined />, label: '流控规则' },
    { key: `${basePath}/degrade/${app}`, icon: <ThunderboltOutlined />, label: '降级规则' },
    { key: `${basePath}/system/${app}`, icon: <DashboardOutlined />, label: '系统规则' },
    { key: `${basePath}/authority/${app}`, icon: <SafetyCertificateOutlined />, label: '授权规则' },
    { key: `${basePath}/paramFlow/${app}`, icon: <PartitionOutlined />, label: '热点规则' },
    {
      key: `cluster-${app}`,
      icon: <ClusterOutlined />,
      label: '集群流控',
      children: [
        { key: `${basePath}/cluster/server/${app}`, icon: <CloudServerOutlined />, label: 'Token Server 列表' },
        { key: `${basePath}/cluster/client/${app}`, icon: <DesktopOutlined />, label: 'Token Client 列表' },
        { key: `${basePath}/cluster/assign_manage/${app}`, icon: <ApiOutlined />, label: '集群分配' },
        { key: `${basePath}/cluster/single/${app}`, icon: <SettingOutlined />, label: '单机配置' },
      ],
    },
    { key: `${basePath}/metric/${app}`, icon: <AreaChartOutlined />, label: '实时监控' },
  ];
}

/** 构建网关应用菜单 */
function buildGatewayAppMenu(app: string) {
  const basePath = `/dashboard`;
  return [
    { key: `${basePath}/gateway/api/${app}`, icon: <ApiOutlined />, label: 'API 分组管理' },
    { key: `${basePath}/gateway/flow/${app}`, icon: <StopOutlined />, label: '网关流控规则' },
    { key: `${basePath}/gateway/identity/${app}`, icon: <UnorderedListOutlined />, label: '网关身份' },
    { key: `${basePath}/degrade/${app}`, icon: <ThunderboltOutlined />, label: '降级规则' },
    { key: `${basePath}/metric/${app}`, icon: <AreaChartOutlined />, label: '实时监控' },
  ];
}

export default function DashboardLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const logout = useAuthStore((s) => s.logout);
  const session = useAuthStore((s) => s.session);
  const loadSession = useAuthStore((s) => s.loadSession);

  const [apps, setApps] = useState<AppInfo[]>([]);
  const [collapsed, setCollapsed] = useState(false);
  const [menuItems, setMenuItems] = useState<any[]>([]);

  // 初始化加载 session
  useEffect(() => {
    loadSession();
  }, [loadSession]);

  // 加载应用列表
  useEffect(() => {
    async function fetchApps() {
      try {
        const res = await getApps();
        if (res.data.code === 0 && res.data.data) {
          const appList = res.data.data.map((item) => ({
            ...item,
            isGateway: item.appType === 1 || item.appType === 11 || item.appType === 12,
            healthyCount: item.machines?.filter((m) => m.healthy).length || 0,
          }));
          setApps(appList);
        }
      } catch {
        // ignore
      }
    }
    fetchApps();
  }, []);

  // 构建菜单
  useEffect(() => {
    const items: any[] = [
      {
        key: '/dashboard/home',
        icon: <HomeOutlined />,
        label: '首页',
      },
    ];

    apps.forEach((appInfo) => {
      const appMenu = appInfo.isGateway
        ? buildGatewayAppMenu(appInfo.app)
        : buildNormalAppMenu(appInfo.app);

      items.push({
        key: `app-${appInfo.app}`,
        icon: appInfo.isGateway ? <ApiOutlined /> : <CloudServerOutlined />,
        label: `${appInfo.app} (${appInfo.healthyCount})`,
        children: appMenu,
      });
    });

    setMenuItems(items);
  }, [apps]);

  const handleMenuClick = ({ key }: { key: string }) => {
    if (key.startsWith('/')) {
      navigate(key);
    }
  };

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  // 计算当前选中的菜单项
  const selectedKeys = [location.pathname];

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider
        collapsible
        collapsed={collapsed}
        onCollapse={setCollapsed}
        width={220}
        style={{ overflow: 'auto', height: '100vh', position: 'fixed', left: 0, top: 0, bottom: 0 }}
      >
        <div
          style={{
            height: 48,
            margin: 12,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            color: '#fff',
            fontSize: collapsed ? 14 : 16,
            fontWeight: 600,
            whiteSpace: 'nowrap',
            overflow: 'hidden',
          }}
        >
          {collapsed ? 'S' : 'Sentinel Dashboard'}
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={selectedKeys}
          defaultOpenKeys={apps.slice(0, 3).map((a) => `app-${a.app}`)}
          items={menuItems}
          onClick={handleMenuClick}
        />
      </Sider>
      <Layout className="site-layout" style={{ marginLeft: collapsed ? 80 : 220, transition: 'margin-left 0.2s' }}>
        <Header style={{ padding: '0 24px', background: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'flex-end' }}>
          <span style={{ marginRight: 16, color: '#666' }}>
            {session?.username || ''}
          </span>
          <Button
            type="text"
            icon={<LogoutOutlined />}
            onClick={handleLogout}
          >
            退出
          </Button>
        </Header>
        <Content style={{ margin: 24 }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
