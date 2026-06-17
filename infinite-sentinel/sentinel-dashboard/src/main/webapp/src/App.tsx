import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuthStore } from '@/store/auth';
import DashboardLayout from '@/layouts/DashboardLayout';
import LoginPage from '@/pages/login';
import HomePage from '@/pages/home';
import MachinePage from '@/pages/machine';
import IdentityPage from '@/pages/identity';
import FlowPage from '@/pages/flow';
import FlowV1Page from '@/pages/flow/V1Page';
import DegradePage from '@/pages/degrade';
import SystemPage from '@/pages/system';
import AuthorityPage from '@/pages/authority';
import ParamFlowPage from '@/pages/paramFlow';
import MetricPage from '@/pages/metric';
import ClusterServerList from '@/pages/cluster/ServerList';
import ClusterClientList from '@/pages/cluster/ClientList';
import ClusterAssignManage from '@/pages/cluster/AssignManage';
import ClusterSingleConfig from '@/pages/cluster/SingleConfig';
import GatewayIdentityPage from '@/pages/gateway/IdentityPage';
import GatewayApiPage from '@/pages/gateway/ApiPage';
import GatewayFlowPage from '@/pages/gateway/FlowPage';

/** 路由守卫：未登录跳转 /login */
function AuthGuard({ children }: { children: React.ReactNode }) {
  const session = useAuthStore((s) => s.session);
  if (!session) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/dashboard"
        element={
          <AuthGuard>
            <DashboardLayout />
          </AuthGuard>
        }
      >
        <Route index element={<Navigate to="home" replace />} />
        <Route path="home" element={<HomePage />} />
        <Route path="app/:app" element={<MachinePage />} />
        <Route path="identity/:app" element={<IdentityPage />} />
        <Route path="flow/:app" element={<FlowV1Page />} />
        <Route path="v2/flow/:app" element={<FlowPage />} />
        <Route path="degrade/:app" element={<DegradePage />} />
        <Route path="system/:app" element={<SystemPage />} />
        <Route path="authority/:app" element={<AuthorityPage />} />
        <Route path="paramFlow/:app" element={<ParamFlowPage />} />
        <Route path="metric/:app" element={<MetricPage />} />
        <Route path="cluster/server/:app" element={<ClusterServerList />} />
        <Route path="cluster/client/:app" element={<ClusterClientList />} />
        <Route path="cluster/assign_manage/:app" element={<ClusterAssignManage />} />
        <Route path="cluster/single/:app" element={<ClusterSingleConfig />} />
        <Route path="gateway/identity/:app" element={<GatewayIdentityPage />} />
        <Route path="gateway/api/:app" element={<GatewayApiPage />} />
        <Route path="gateway/flow/:app" element={<GatewayFlowPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/dashboard/home" replace />} />
    </Routes>
  );
}
