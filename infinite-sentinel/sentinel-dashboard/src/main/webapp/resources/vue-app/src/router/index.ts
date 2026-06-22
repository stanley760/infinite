import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import NProgress from 'nprogress'

NProgress.configure({ showSpinner: false })

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { requiresAuth: false },
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/dashboard/DashboardLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: 'home',
        name: 'DashboardHome',
        component: () => import('@/views/dashboard/HomeView.vue'),
      },
      {
        path: 'flow/:app',
        name: 'FlowV1',
        component: () => import('@/views/flow/FlowV1View.vue'),
      },
      {
        path: 'v2/flow/:app',
        name: 'FlowV2',
        component: () => import('@/views/flow/FlowV2View.vue'),
      },
      {
        path: 'degrade/:app',
        name: 'Degrade',
        component: () => import('@/views/degrade/DegradeView.vue'),
      },
      {
        path: 'system/:app',
        name: 'System',
        component: () => import('@/views/system/SystemView.vue'),
      },
      {
        path: 'authority/:app',
        name: 'Authority',
        component: () => import('@/views/authority/AuthorityView.vue'),
      },
      {
        path: 'paramFlow/:app',
        name: 'ParamFlow',
        component: () => import('@/views/param-flow/ParamFlowView.vue'),
      },
      {
        path: 'metric/:app',
        name: 'Metric',
        component: () => import('@/views/metric/MetricView.vue'),
      },
      {
        path: 'identity/:app',
        name: 'Identity',
        component: () => import('@/views/identity/IdentityView.vue'),
      },
      {
        path: 'app/:app',
        name: 'Machine',
        component: () => import('@/views/machine/MachineView.vue'),
      },
      {
        path: 'gateway/identity/:app',
        name: 'GatewayIdentity',
        component: () => import('@/views/gateway/GatewayIdentityView.vue'),
      },
      {
        path: 'gateway/api/:app',
        name: 'GatewayApi',
        component: () => import('@/views/gateway/GatewayApiView.vue'),
      },
      {
        path: 'gateway/flow/:app',
        name: 'GatewayFlow',
        component: () => import('@/views/gateway/GatewayFlowView.vue'),
      },
      {
        path: 'cluster/single/:app',
        name: 'ClusterSingle',
        component: () => import('@/views/cluster/ClusterSingleView.vue'),
      },
      {
        path: 'cluster/assign_manage/:app',
        name: 'ClusterAssignManage',
        component: () => import('@/views/cluster/ClusterAssignManageView.vue'),
      },
      {
        path: 'cluster/server/:app',
        name: 'ClusterServerList',
        component: () => import('@/views/cluster/ClusterServerListView.vue'),
      },
      {
        path: 'cluster/client/:app',
        name: 'ClusterClientList',
        component: () => import('@/views/cluster/ClusterClientListView.vue'),
      },
    ],
  },
  // Default redirect
  {
    path: '/',
    redirect: '/dashboard/home',
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard/home',
  },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
})

// Navigation guard - check auth
router.beforeEach((to, _from, next) => {
  NProgress.start()

  const requiresAuth = to.meta.requiresAuth !== false
  const session = localStorage.getItem('session_sentinel_admin')

  if (requiresAuth && !session) {
    next({ name: 'Login' })
  } else if (to.name === 'Login' && session) {
    next({ name: 'DashboardHome' })
  } else {
    next()
  }
})

router.afterEach(() => {
  NProgress.done()
})

export default router
