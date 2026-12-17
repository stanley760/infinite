/**
 * 开发期 Mock 中间件：在未启动 infinite 后端（nacos/gateway/system）时
 * 拦截 /admin-api/** 请求，返回与真实接口同构的模拟数据。
 * 协议完全对齐后端：BaseResponse {code,msg,data}、PageResult 分页、
 * 以及少数裸 List 返回的接口（菜单列表、岗位 simple-list）。
 */

interface MockReq {
  method?: string;
  url?: string;
  headers?: Record<string, string | string[] | undefined>;
  on: (event: string, cb: (chunk?: Buffer) => void) => void;
}

interface MockRes {
  statusCode?: number;
  setHeader: (name: string, value: string) => void;
  end: (body?: string) => void;
}

type Next = () => void;

// ==================== 内存数据 ====================

let idSeed = 100;
const nextId = () => ++idSeed;

interface MockUser {
  id: number;
  username: string;
  nickname: string;
  password: string;
  remark?: string;
  deptId?: number;
  postIds: number[];
  email?: string;
  mobile?: string;
  sex: number;
  status: number;
  loginIp?: string;
  loginDate?: string;
  createTime: string;
}

interface MockRole {
  id: number;
  name: string;
  code: string;
  sort: number;
  dataScope: number;
  status: number;
  type: number;
  remark?: string;
  createTime: string;
}

interface MockMenu {
  id: number;
  name: string;
  permission?: string;
  type: number;
  sort: number;
  parentId: number;
  path?: string;
  icon?: string;
  component?: string;
  componentName?: string;
  status: number;
  visible: boolean;
  keepAlive: boolean;
  alwaysShow: boolean;
  createTime: string;
}

interface MockDept {
  id: number;
  name: string;
  parentId: number;
  sort: number;
  leaderUserId?: number;
  phone?: string;
  email?: string;
  status: number;
  createTime: string;
}

interface MockPost {
  id: number;
  code: string;
  name: string;
  sort: number;
  status: number;
  remark?: string;
  createTime: string;
}

const now = () => new Date().toISOString().slice(0, 19);

const depts: MockDept[] = [
  { id: 1, name: 'Infinite 总部', parentId: 0, sort: 1, leaderUserId: 1, phone: '13800000001', email: 'hq@infinite.island', status: 1, createTime: '2024-01-01 09:00:00' },
  { id: 2, name: '岛屿开发部', parentId: 1, sort: 1, leaderUserId: 2, phone: '13800000002', email: 'dev@infinite.island', status: 1, createTime: '2024-01-02 09:00:00' },
  { id: 3, name: '岛屿运营部', parentId: 1, sort: 2, leaderUserId: 3, phone: '13800000003', email: 'ops@infinite.island', status: 1, createTime: '2024-01-03 09:00:00' },
  { id: 4, name: '狸端机商店', parentId: 3, sort: 1, phone: '13800000004', status: 1, createTime: '2024-02-01 09:00:00' },
  { id: 5, name: '博物馆', parentId: 3, sort: 2, phone: '13800000005', status: 0, createTime: '2024-02-10 09:00:00' },
];

const posts: MockPost[] = [
  { id: 1, code: 'ceo', name: '岛主', sort: 1, status: 1, remark: '小岛最高负责人', createTime: '2024-01-01 09:00:00' },
  { id: 2, code: 'island_dev', name: '岛屿开发工程师', sort: 2, status: 1, remark: '负责小岛设施建造', createTime: '2024-01-02 09:00:00' },
  { id: 3, code: 'island_ops', name: '岛屿运营专员', sort: 3, status: 1, createTime: '2024-01-03 09:00:00' },
  { id: 4, code: 'designer', name: '岛屿设计师', sort: 4, status: 1, remark: '负责服装与家装设计', createTime: '2024-01-04 09:00:00' },
  { id: 5, code: 'fisherman', name: '资深钓鱼人', sort: 5, status: 0, remark: '已停招', createTime: '2024-01-05 09:00:00' },
];

const roles: MockRole[] = [
  { id: 1, name: '超级管理员', code: 'super_admin', sort: 1, dataScope: 4, status: 1, type: 1, remark: '拥有一切权限', createTime: '2024-01-01 09:00:00' },
  { id: 2, name: '岛屿管理员', code: 'island_admin', sort: 2, dataScope: 1, status: 1, type: 2, remark: '管理小岛日常事务', createTime: '2024-01-02 09:00:00' },
  { id: 3, name: '岛屿运营', code: 'island_ops', sort: 3, dataScope: 2, status: 1, type: 2, createTime: '2024-01-03 09:00:00' },
  { id: 4, name: '访客', code: 'guest', sort: 4, dataScope: 0, status: 0, type: 2, remark: '只能参观不能操作', createTime: '2024-01-05 09:00:00' },
];

const menus: MockMenu[] = [
  { id: 1, name: '工作台', type: 1, sort: 0, parentId: 0, path: '/', icon: 'icon-map', component: 'dashboard/index', componentName: 'Dashboard', status: 1, visible: true, keepAlive: true, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 10, name: '系统管理', type: 0, sort: 1, parentId: 0, path: '/system', icon: 'icon-design', status: 1, visible: true, keepAlive: false, alwaysShow: true, createTime: '2024-01-01 09:00:00' },
  { id: 11, name: '用户管理', type: 1, sort: 1, parentId: 10, path: '/system/user', icon: 'icon-chat', component: 'system/user/index', componentName: 'UserManagement', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 12, name: '角色管理', type: 1, sort: 2, parentId: 10, path: '/system/role', icon: 'icon-variant', component: 'system/role/index', componentName: 'RoleManagement', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 13, name: '菜单管理', type: 1, sort: 3, parentId: 10, path: '/system/menu', icon: 'icon-design', component: 'system/menu/index', componentName: 'MenuManagement', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 14, name: '部门管理', type: 1, sort: 4, parentId: 10, path: '/system/dept', icon: 'icon-helicopter', component: 'system/dept/index', componentName: 'DeptManagement', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 15, name: '岗位管理', type: 1, sort: 5, parentId: 10, path: '/system/post', icon: 'icon-diy', component: 'system/post/index', componentName: 'PostManagement', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  // 缓存监控：mock 权限推导为 `${permission}:query`，故此处填 system::cache
  { id: 17, name: '缓存监控', permission: 'system::cache', type: 1, sort: 7, parentId: 10, path: '/system/cache', icon: 'icon-diy', component: 'system/cache/index', componentName: 'CacheMonitor', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 123, name: '缓存参数设置', permission: 'system::cache:update', type: 2, sort: 1, parentId: 17, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 124, name: '缓存审批', permission: 'system::cache:approve', type: 2, sort: 2, parentId: 17, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 20, name: '个人中心', type: 1, sort: 9, parentId: 0, path: '/profile', icon: 'icon-camera', component: 'profile/index', componentName: 'Profile', status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  // 按钮权限
  { id: 110, name: '用户新增', permission: 'system::user:create', type: 2, sort: 1, parentId: 11, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 111, name: '用户更新', permission: 'system::user:update', type: 2, sort: 2, parentId: 11, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 112, name: '用户删除', permission: 'system::user:delete', type: 2, sort: 3, parentId: 11, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 113, name: '重置密码', permission: 'system::user:update-pwd', type: 2, sort: 4, parentId: 11, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
  { id: 122, name: '踢下线', permission: 'system::user:kick', type: 2, sort: 5, parentId: 11, status: 1, visible: true, keepAlive: false, alwaysShow: false, createTime: '2024-01-01 09:00:00' },
];

const users: MockUser[] = [
  { id: 1, username: 'admin', nickname: '西施惠', password: 'admin123', deptId: 1, postIds: [1], email: 'admin@infinite.island', mobile: '13800138000', sex: 1, status: 1, loginIp: '127.0.0.1', loginDate: '2025-08-30 08:30:00', createTime: '2024-01-01 09:00:00', remark: '系统管理员' },
  { id: 2, username: 'tanuki', nickname: '狸克', password: 'tanuki123', deptId: 2, postIds: [2], email: 'tanuki@infinite.island', mobile: '13800138001', sex: 0, status: 1, createTime: '2024-01-02 09:00:00', remark: '岛屿开发负责人' },
  { id: 3, username: 'mabelle', nickname: '麻儿', password: 'mabelle123', deptId: 3, postIds: [3], email: 'mabelle@infinite.island', mobile: '13800138002', sex: 1, status: 1, createTime: '2024-01-03 09:00:00' },
  { id: 4, username: 'flick', nickname: '阿岚', password: 'flick123', deptId: 2, postIds: [2, 4], email: 'flick@infinite.island', mobile: '13800138003', sex: 0, status: 1, createTime: '2024-01-04 09:00:00', remark: '昆虫爱好者' },
  { id: 5, username: 'cj', nickname: '俞司廷', password: 'cj123456', deptId: 4, postIds: [3], mobile: '13800138004', sex: 0, status: 1, createTime: '2024-01-05 09:00:00' },
  { id: 6, username: 'sable', nickname: '刺猬婆婆', password: 'sable123', deptId: 4, postIds: [4], email: 'sable@infinite.island', sex: 1, status: 1, createTime: '2024-01-06 09:00:00' },
  { id: 7, username: 'kk', nickname: 'K.K.', password: 'kk123456', deptId: 5, postIds: [4], mobile: '13800138006', sex: 0, status: 1, createTime: '2024-01-07 09:00:00', remark: '周末来岛上开演唱会' },
  { id: 8, username: 'tom', nickname: '汤姆', password: 'tom123456', deptId: 2, postIds: [2], sex: 0, status: 0, createTime: '2024-01-08 09:00:00' },
  { id: 9, username: 'ankha', nickname: '艳后', password: 'ankha1234', deptId: 3, postIds: [3], email: 'ankha@infinite.island', sex: 1, status: 1, createTime: '2024-01-09 09:00:00' },
  { id: 10, username: 'raymond', nickname: '杰克', password: 'raymond1', deptId: 2, postIds: [2, 4], email: 'raymond@infinite.island', sex: 0, status: 1, createTime: '2024-01-10 09:00:00', remark: '高冷学霸猫' },
  { id: 11, username: 'marshal', nickname: '润润', password: 'marshal12', deptId: 3, postIds: [3], mobile: '13800138011', sex: 0, status: 1, createTime: '2024-01-11 09:00:00' },
  { id: 12, username: 'zucker', nickname: '章立安', password: 'zucker123', deptId: 5, postIds: [3], sex: 0, status: 2, createTime: '2024-01-12 09:00:00', remark: '多次登录失败被锁定' },
  { id: 13, username: 'dom', nickname: '小唐', password: 'dom123456', deptId: 2, postIds: [2], email: 'dom@infinite.island', sex: 0, status: 1, createTime: '2024-01-13 09:00:00' },
];

// 角色菜单 / 用户角色 关联
const roleMenus = new Map<number, number[]>([
  [1, menus.map((m) => m.id)],
  [2, [1, 10, 11, 12, 14, 15, 20, 110, 111]],
  [3, [1, 10, 11, 14, 15, 20]],
  [4, [1, 20]],
]);

const userRoles = new Map<number, number[]>([
  [1, [1]],
  [2, [2]],
  [3, [3]],
  [4, [2]],
  [5, [3]],
  [6, [3]],
  [7, [2]],
  [8, [4]],
  [9, [2]],
  [10, [2]],
  [11, [3]],
  [12, [4]],
  [13, [2]],
]);

// token -> userId 会话
const sessions = new Map<string, { userId: number; refreshToken: string; expiresTime: number }>();

// 验证码 key -> 答案
const captchas = new Map<string, { answer: number }>();

// ==================== 滑块验证码生成 ====================

const W = 320;
const H = 160;
const PIECE = 44;

function randomInt(min: number, max: number) {
  return Math.floor(Math.random() * (max - min + 1)) + min;
}

function toBase64Svg(svg: string) {
  return `data:image/svg+xml;base64,${Buffer.from(svg).toString('base64')}`;
}

function makeCaptcha() {
  const targetX = randomInt(48, W - PIECE - 20);
  const targetY = randomInt(30, H - PIECE - 10);
  const key = Math.random().toString(36).slice(2, 12);
  const seed = randomInt(1, 5);

  const palettes = [
    ['#bde8dd', '#82d5bb', '#5cbfa2'],
    ['#ffe9b3', '#f7cd67', '#e0b040'],
    ['#ffd3dc', '#f8a6b2', '#e18c9b'],
    ['#cfd8f8', '#889df0', '#6c82d8'],
    ['#d8f0c0', '#8ac68a', '#6cae6c'],
  ];
  const [c1, c2, c3] = palettes[seed - 1];

  // 背景：渐变 + 装饰圆 + 缺口（半透明描边提示）
  const bg = `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}">
  <defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="${c1}"/><stop offset="1" stop-color="${c2}"/>
  </linearGradient></defs>
  <rect width="${W}" height="${H}" fill="url(#g)"/>
  <circle cx="${randomInt(20, 80)}" cy="${randomInt(20, 60)}" r="${randomInt(18, 34)}" fill="${c3}" opacity="0.5"/>
  <circle cx="${randomInt(200, 300)}" cy="${randomInt(90, 140)}" r="${randomInt(14, 28)}" fill="#fffbe7" opacity="0.7"/>
  <circle cx="${randomInt(100, 260)}" cy="${randomInt(10, 50)}" r="${randomInt(8, 16)}" fill="${c3}" opacity="0.4"/>
  <rect x="${targetX}" y="${targetY}" width="${PIECE}" height="${PIECE}" rx="10" fill="rgba(0,0,0,0.12)" stroke="rgba(255,255,255,0.9)" stroke-width="2"/>
</svg>`;

  // 滑块拼图块：与缺口同尺寸的圆角方块，画在同尺寸画布的左侧（x=2），仅显示块本身
  const piece = `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}">
  <defs><filter id="s"><feDropShadow dx="0" dy="2" stdDeviation="2" flood-opacity="0.35"/></filter></defs>
  <rect x="2" y="${targetY}" width="${PIECE}" height="${PIECE}" rx="10" fill="${c3}" stroke="#fffbe7" stroke-width="3" filter="url(#s)"/>
</svg>`;

  captchas.set(key, { answer: targetX - 2 });
  // 60 秒后过期
  setTimeout(() => captchas.delete(key), 60_000);

  return { captchaKey: key, backgroundImage: toBase64Svg(bg), sliderImage: toBase64Svg(piece), type: 'SLIDER' };
}

// ==================== 缓存监控数据 ====================

const cacheInstances = [
  { id: 9001, appName: 'infinite-system', instanceId: '192.168.1.10:8080', tenantId: 0, groupName: 'default', cacheName: 'user', cacheType: 'REMOTE', clientType: 'lettuce', keyPrefix: 'system:user:', expireMs: 1800000, status: 1, lastHeartbeat: now(), createTime: now() },
  { id: 9002, appName: 'infinite-system', instanceId: '192.168.1.10:8080', tenantId: 0, groupName: 'default', cacheName: 'oauth2', cacheType: 'REMOTE', clientType: 'lettuce', keyPrefix: 'system:oauth2:', expireMs: 600000, status: 1, lastHeartbeat: now(), createTime: now() },
  { id: 9003, appName: 'infinite-infrabase', instanceId: '192.168.1.11:8081', tenantId: 0, groupName: 'default', cacheName: 'config', cacheType: 'MIXED', clientType: 'jedis', keyPrefix: 'infra:config:', expireMs: 3600000, status: 1, lastHeartbeat: now(), createTime: now() },
  { id: 9004, appName: 'infinite-infrabase', instanceId: '192.168.1.12:8081', tenantId: 0, groupName: 'default', cacheName: 'dict', cacheType: 'LOCAL', clientType: 'caffeine', keyPrefix: undefined, expireMs: 600000, status: 0, lastHeartbeat: '2026-12-16 08:00:00', createTime: now() },
];

interface MockCacheOverride {
  appName: string;
  group: string;
  cacheName: string;
  expireMs?: number;
  cacheNullValue?: boolean;
  penetrationProtect?: boolean;
  penetrationProtectTimeoutMs?: number;
  enabled?: boolean;
}

const cacheOverrides: MockCacheOverride[] = [];

interface MockNamespace {
  id: number;
  appName: string;
  groupName: string;
  cacheName: string;
  status: number;
  remark?: string;
  approveTime?: string;
  createTime: string;
}

const cacheNamespaces: MockNamespace[] = cacheInstances.map((c, i) => ({
  id: 9101 + i,
  appName: c.appName,
  groupName: c.groupName,
  cacheName: c.cacheName,
  status: 0,
  createTime: now(),
}));

const governanceModes: Record<string, string> = {};

// ==================== 权限信息 ====================

function rolePermissions(roleIds: number[]): string[] {
  const perms = new Set<string>();
  for (const rid of roleIds) {
    for (const mid of roleMenus.get(rid) ?? []) {
      const menu = menus.find((m) => m.id === mid);
      if (menu?.type === 2 && menu.permission) perms.add(menu.permission);
      if (menu?.type === 1) perms.add(`${menu.permission ?? ''}:query`);
    }
  }
  return [...perms].filter(Boolean);
}

function buildPermissionInfo(userId: number) {
  const user = users.find((u) => u.id === userId);
  if (!user) return null;
  const rids = userRoles.get(userId) ?? [];
  const roleCodes = rids
    .map((rid) => roles.find((r) => r.id === rid)?.code)
    .filter((c): c is string => !!c);
  const isSuper = rids.includes(1);
  const permissions = isSuper
    ? ['*:*:*']
    : rolePermissions(rids);

  // 菜单树（不含按钮）
  interface MenuNode {
    id: number;
    parentId: number;
    name: string;
    path?: string;
    component?: string;
    componentName?: string;
    icon?: string;
    visible?: boolean;
    keepAlive?: boolean;
    alwaysShow?: boolean;
    children: MenuNode[];
  }
  const visibleMenuIds = new Set<number>();
  for (const rid of rids) {
    for (const mid of roleMenus.get(rid) ?? []) visibleMenuIds.add(mid);
  }
  const menuVOs: MenuNode[] = menus
    .filter((m) => m.type !== 2 && (isSuper || visibleMenuIds.has(m.id)) && m.status === 1 && m.visible)
    .map((m) => ({
      id: m.id,
      parentId: m.parentId,
      name: m.name,
      path: m.path,
      component: m.component,
      componentName: m.componentName,
      icon: m.icon,
      visible: m.visible,
      keepAlive: m.keepAlive,
      alwaysShow: m.alwaysShow,
      children: [] as MenuNode[],
    }));
  const tree: MenuNode[] = [];
  const map = new Map<number, MenuNode>(menuVOs.map((m) => [m.id, { ...m }]));
  for (const node of map.values()) {
    if (node.parentId && map.has(node.parentId)) {
      map.get(node.parentId)!.children.push(node);
    } else {
      tree.push(node);
    }
  }

  return {
    user: { id: user.id, username: user.username, nickname: user.nickname, avatar: undefined, deptId: user.deptId, email: user.email },
    roles: roleCodes,
    permissions,
    menus: tree,
  };
}

// ==================== 中间件 ====================

function parseBody(req: MockReq): Promise<Record<string, unknown>> {
  return new Promise((resolve) => {
    const chunks: Buffer[] = [];
    req.on('data', (chunk) => {
      if (chunk) chunks.push(chunk);
    });
    req.on('end', () => {
      if (chunks.length === 0) return resolve({});
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf-8')));
      } catch {
        resolve({});
      }
    });
  });
}

function ok(res: MockRes, data: unknown) {
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.end(JSON.stringify({ code: 0, msg: 'success', data }));
}

function fail(res: MockRes, code: number, msg: string) {
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.statusCode = 200;
  res.end(JSON.stringify({ code, msg, data: null }));
}

function currentUserId(req: MockReq): number | null {
  const auth = req.headers?.['authorization'];
  const token = Array.isArray(auth) ? auth[0] : auth;
  if (!token) return null;
  const t = token.replace(/^Bearer\s+/i, '');
  return sessions.get(t)?.userId ?? null;
}

function paginate<T>(list: T[], page: number, size: number) {
  const start = (page - 1) * size;
  return {
    records: list.slice(start, start + size),
    pageNumber: page,
    pageSize: size,
    totalRow: list.length,
    totalPage: Math.ceil(list.length / size),
  };
}

function createSession(userId: number) {
  const accessToken = `mock-token-${userId}-${Math.random().toString(36).slice(2)}`;
  const refreshToken = `mock-refresh-${userId}-${Math.random().toString(36).slice(2)}`;
  const expiresTime = Date.now() + 8 * 3600_000;
  sessions.set(accessToken, { userId, refreshToken, expiresTime });
  return { userId, accessToken, refreshToken, expiresTime };
}

function match(path: string, pattern: string): RegExpMatchArray | null {
  const re = new RegExp('^' + pattern.replace(/:[^/]+/g, '([^/]+)') + '$');
  return path.match(re);
}

export function mockMiddleware(req: MockReq, res: MockRes, next: Next) {
  const method = (req.method ?? 'GET').toUpperCase();
  const rawUrl = req.url ?? '';
  const path = rawUrl.split('?')[0];
  const query = new URLSearchParams(rawUrl.split('?')[1] ?? '');

  // 异步处理
  void (async () => {
    const body = await parseBody(req);

    // ---------- 验证码 ----------
    if (method === 'GET' && path === '/system/captcha/get') {
      return ok(res, makeCaptcha());
    }

    // ---------- 租户识别（Mock 未开启租户功能：登录 / 注册无需识别企业） ----------
    if (method === 'GET' && path === '/system/tenant/resolve') {
      return ok(res, { tenantEnabled: false, tenant: null });
    }

    // ---------- 租户管理（Mock 未开启租户功能：返回空数据） ----------
    if (method === 'POST' && path === '/system/tenant/query/page') {
      return ok(res, { records: [], pageNumber: 1, pageSize: 10, totalRow: 0, totalPage: 0 });
    }

    if (method === 'GET' && path === '/system/tenant-package/list') {
      return ok(res, []);
    }

    // ---------- 认证 ----------
    if (method === 'POST' && path === '/system/auth/login') {
      const { username, password, captchaKey, captchaVerification } = body as Record<string, string>;
      const captcha = captchaKey ? captchas.get(captchaKey) : undefined;
      if (!captcha) {
        return fail(res, 400, '验证码已过期，请刷新后重试');
      }
      const answer = Number(captchaVerification);
      if (!Number.isFinite(answer) || Math.abs(answer - captcha.answer) > 6) {
        captchas.delete(captchaKey!);
        return fail(res, 400, '验证码不正确，请刷新后重试');
      }
      captchas.delete(captchaKey!);
      const user = users.find((u) => u.username === username);
      if (!user || user.password !== password) {
        return fail(res, 400, '账号或密码不正确');
      }
      if (user.status !== 1) {
        return fail(res, 403, '账号已被禁用或锁定，请联系管理员');
      }
      user.loginDate = now();
      return ok(res, createSession(user.id));
    }

    if (method === 'POST' && path === '/system/auth/sms-login') {
      const { mobile, code } = body as Record<string, string>;
      if (code !== '1234') {
        return fail(res, 400, '短信验证码不正确（演示环境固定为 1234）');
      }
      const user = users.find((u) => u.mobile === mobile);
      if (!user) {
        return fail(res, 400, '该手机号尚未注册');
      }
      if (user.status !== 1) {
        return fail(res, 403, '账号已被禁用或锁定');
      }
      user.loginDate = now();
      return ok(res, createSession(user.id));
    }

    if (method === 'POST' && path === '/system/auth/register') {
      const { username, password, nickname, captchaKey, captchaVerification } = body as Record<string, string>;
      const captcha = captchaKey ? captchas.get(captchaKey) : undefined;
      if (!captcha) {
        return fail(res, 400, '验证码已过期，请刷新后重试');
      }
      const answer = Number(captchaVerification);
      if (!Number.isFinite(answer) || Math.abs(answer - captcha.answer) > 6) {
        captchas.delete(captchaKey!);
        return fail(res, 400, '验证码不正确，请刷新后重试');
      }
      captchas.delete(captchaKey!);
      if (users.some((u) => u.username === username)) {
        return fail(res, 400, '用户名已存在');
      }
      const user: MockUser = {
        id: nextId(),
        username,
        nickname: nickname || username,
        password,
        postIds: [],
        sex: 0,
        status: 1,
        createTime: now(),
      };
      users.push(user);
      userRoles.set(user.id, [4]);
      return ok(res, createSession(user.id));
    }

    // ---------- 三方登录（演示：模拟平台授权完成后直接回跳前端回调页） ----------
    if (method === 'GET' && path === '/system/auth/social-auth-url') {
      const type = query.get('type') ?? '';
      // 与后端 SocialTypeEnum 对齐：GITHUB=10 / GOOGLE=20 / DINGTALK=30 / LARK=40
      if (!['10', '20', '30', '40'].includes(type)) {
        return fail(res, 400, '不支持的社交平台类型: ' + (type || '(空)'));
      }
      // 真实链路：后端经 JustAuth 生成平台授权链接（含写入 Redis 的 state）。
      // Mock 环境无平台凭据，直接生成一次性 code + state 并回跳前端回调页，
      // 模拟"用户已在平台侧点击同意授权"。
      const code = 'mock-code-' + Math.random().toString(36).slice(2, 12);
      const state = 'mock-state-' + Math.random().toString(36).slice(2, 12);
      return ok(res, '/social-login/' + type + '?code=' + encodeURIComponent(code) + '&state=' + encodeURIComponent(state));
    }

    if (method === 'POST' && path === '/system/auth/social-login') {
      const { code, state } = body as Record<string, string>;
      if (!code || !state) {
        return fail(res, 400, '回调参数缺少 code 或 state');
      }
      // 真实链路：RPC 到 infrabase 用 code 换取社交用户并查绑定关系，
      // 未绑定时报 4007（AUTH_THIRD_LOGIN_NOT_BIND）。Mock 视任意有效
      // code/state 为已绑定 admin（西施惠）的社交账号，直接发放会话。
      const user = users.find((u) => u.id === 1);
      if (!user) return fail(res, 401, '用户不存在');
      user.loginDate = now();
      return ok(res, createSession(user.id));
    }

    if (method === 'POST' && path === '/system/auth/logout') {
      const auth = req.headers?.['authorization'];
      const token = (Array.isArray(auth) ? auth[0] : auth)?.replace(/^Bearer\s+/i, '');
      if (token) sessions.delete(token);
      return ok(res, true);
    }

    if (method === 'POST' && path === '/system/auth/refresh-token') {
      const refreshToken = query.get('refreshToken') ?? '';
      for (const [token, session] of sessions) {
        if (session.refreshToken === refreshToken) {
          sessions.delete(token);
          return ok(res, createSession(session.userId));
        }
      }
      return fail(res, 401, '刷新令牌无效');
    }

    if (method === 'GET' && path === '/system/auth/get-permission-info') {
      const userId = currentUserId(req);
      if (!userId) return fail(res, 401, '访问令牌无效');
      const info = buildPermissionInfo(userId);
      if (!info) return fail(res, 401, '用户不存在');
      return ok(res, info);
    }

    // ---------- 以下接口需要登录 ----------
    const loginUserId = currentUserId(req);
    if (!loginUserId) {
      return fail(res, 401, '访问令牌无效');
    }

    // ---------- 用户 ----------
    let m: RegExpMatchArray | null;

    if (method === 'POST' && path === '/system/users/query/page') {
      const { page = 1, size = 10, username, nickName, mobile, status, deptId } = body as Record<string, number | string | undefined>;
      let list = users.map(({ password: _pwd, ...rest }) => rest);
      if (username) list = list.filter((u) => u.username.includes(String(username)));
      if (nickName) list = list.filter((u) => u.nickname.includes(String(nickName)));
      if (mobile) list = list.filter((u) => (u.mobile ?? '').includes(String(mobile)));
      if (status !== undefined && status !== null && status !== '') list = list.filter((u) => u.status === Number(status));
      if (deptId) list = list.filter((u) => u.deptId === Number(deptId));
      return ok(res, paginate(list, Number(page), Number(size)));
    }

    if (method === 'POST' && path === '/system/users') {
      const { username, password, nickName, sex, email, mobile, remark, deptId, postIds } = body as Record<string, never>;
      if (users.some((u) => u.username === username)) {
        return fail(res, 400, '用户名已存在');
      }
      users.push({
        id: nextId(),
        username: String(username),
        password: String(password),
        nickname: String(nickName ?? username),
        remark: remark ? String(remark) : undefined,
        deptId: deptId ? Number(deptId) : undefined,
        postIds: (postIds as unknown as number[]) ?? [],
        email: email ? String(email) : undefined,
        mobile: mobile ? String(mobile) : undefined,
        sex: Number(sex ?? 0),
        status: 1,
        createTime: now(),
      });
      return ok(res, nextId());
    }

    m = match(path, '/system/users/:id');
    if (m) {
      const userId = Number(m[1]);
      const user = users.find((u) => u.id === userId);
      if (method === 'GET') {
        if (!user) return fail(res, 404, '用户不存在');
        const { password: _pwd, ...rest } = user;
        return ok(res, rest);
      }
      if (method === 'PUT') {
        if (!user) return fail(res, 404, '用户不存在');
        const { nickName, sex, email, mobile, remark, deptId, postIds } = body as Record<string, never>;
        if (nickName !== undefined) user.nickname = String(nickName);
        if (sex !== undefined) user.sex = Number(sex);
        if (email !== undefined) user.email = email ? String(email) : undefined;
        if (mobile !== undefined) user.mobile = mobile ? String(mobile) : undefined;
        if (remark !== undefined) user.remark = remark ? String(remark) : undefined;
        if (deptId !== undefined) user.deptId = deptId ? Number(deptId) : undefined;
        if (postIds !== undefined) user.postIds = (postIds as unknown as number[]) ?? [];
        return ok(res, true);
      }
      if (method === 'DELETE') {
        if (userId === 1) return fail(res, 400, '超级管理员不允许删除自己');
        const idx = users.findIndex((u) => u.id === userId);
        if (idx >= 0) users.splice(idx, 1);
        return ok(res, true);
      }
    }

    if (method === 'DELETE' && path === '/system/users/batch') {
      const ids = body as unknown as number[];
      for (const id of ids) {
        if (id !== 1) {
          const idx = users.findIndex((u) => u.id === id);
          if (idx >= 0) users.splice(idx, 1);
        }
      }
      return ok(res, true);
    }

    m = match(path, '/system/users/:id/password');
    if (m && method === 'PUT') {
      const userId = Number(m[1]);
      const user = users.find((u) => u.id === userId);
      if (!user) return fail(res, 404, '用户不存在');
      const { oldPassword, newPassword } = body as Record<string, string>;
      if (oldPassword !== user.password) return fail(res, 400, '旧密码不正确');
      user.password = newPassword;
      return ok(res, true);
    }

    m = match(path, '/system/users/:id/kick');
    if (m && method === 'PUT') {
      const userId = Number(m[1]);
      const user = users.find((u) => u.id === userId);
      if (!user) {
        return fail(res, 4004, '用户不存在');
      }
      return ok(res, true);
    }

    m = match(path, '/system/users/:id/password/reset');
    if (m && method === 'PUT') {
      const userId = Number(m[1]);
      const user = users.find((u) => u.id === userId);
      if (!user) return fail(res, 404, '用户不存在');
      user.password = query.get('newPassword') ?? '123456';
      return ok(res, true);
    }

    m = match(path, '/system/users/:id/status');
    if (m && method === 'PUT') {
      const userId = Number(m[1]);
      const user = users.find((u) => u.id === userId);
      if (!user) return fail(res, 404, '用户不存在');
      const operation = Number(body.operation);
      if (operation === 3) user.status = 1; // 解锁
      else user.status = operation;
      return ok(res, true);
    }

    // ---------- 角色 ----------
    if (method === 'POST' && path === '/system/roles/query/page') {
      const { page = 1, size = 10, name, code, status } = body as Record<string, number | string | undefined>;
      let list = [...roles];
      if (name) list = list.filter((r) => r.name.includes(String(name)));
      if (code) list = list.filter((r) => r.code.includes(String(code)));
      if (status !== undefined && status !== null && status !== '') list = list.filter((r) => r.status === Number(status));
      return ok(res, paginate(list, Number(page), Number(size)));
    }

    if (method === 'GET' && path === '/system/roles/query/simple-list') {
      return ok(res, roles.filter((r) => r.status === 1).map((r) => ({ id: r.id, name: r.name, code: r.code, sort: r.sort })));
    }

    if (method === 'POST' && path === '/system/roles') {
      const { code, name, sort, type, dataScope, remark } = body as Record<string, never>;
      if (roles.some((r) => r.code === code)) return fail(res, 400, '角色编码已存在');
      roles.push({
        id: nextId(),
        code: String(code),
        name: String(name),
        sort: Number(sort ?? 0),
        type: Number(type ?? 2),
        dataScope: Number(dataScope ?? 0),
        status: 1,
        remark: remark ? String(remark) : undefined,
        createTime: now(),
      });
      return ok(res, nextId());
    }

    m = match(path, '/system/roles/:id');
    if (m) {
      const roleId = Number(m[1]);
      const role = roles.find((r) => r.id === roleId);
      if (method === 'GET') {
        if (!role) return fail(res, 404, '角色不存在');
        return ok(res, role);
      }
      if (method === 'PUT') {
        if (!role) return fail(res, 404, '角色不存在');
        const { name, code, sort, type, dataScope, remark } = body as Record<string, never>;
        if (name !== undefined) role.name = String(name);
        if (code !== undefined) role.code = String(code);
        if (sort !== undefined) role.sort = Number(sort);
        if (type !== undefined) role.type = Number(type);
        if (dataScope !== undefined) role.dataScope = Number(dataScope);
        if (remark !== undefined) role.remark = remark ? String(remark) : undefined;
        return ok(res, true);
      }
      if (method === 'DELETE') {
        if (role?.type === 1) return fail(res, 400, '系统内置角色不允许删除');
        const idx = roles.findIndex((r) => r.id === roleId);
        if (idx >= 0) roles.splice(idx, 1);
        return ok(res, true);
      }
    }

    if (method === 'DELETE' && path === '/system/roles/batch') {
      const ids = body as unknown as number[];
      for (let i = roles.length - 1; i >= 0; i--) {
        if (ids.includes(roles[i].id) && roles[i].type !== 1) roles.splice(i, 1);
      }
      return ok(res, true);
    }

    // ---------- 缓存治理（P3 审批） ----------
    if (path.startsWith('/system/cache/governance')) {
      if (method === 'GET' && path === '/system/cache/governance/namespaces') {
        const appName = query.get('appName');
        return ok(res, appName ? cacheNamespaces.filter((n) => n.appName === appName) : cacheNamespaces);
      }
      if (method === 'GET' && path === '/system/cache/governance/mode') {
        return ok(res, governanceModes[query.get('appName') ?? ''] ?? 'OBSERVE');
      }
      if (method === 'POST' && ['/system/cache/governance/approve', '/system/cache/governance/reject', '/system/cache/governance/disable', '/system/cache/governance/enable'].includes(path)) {
        const { id, remark } = body as Record<string, never>;
        const ns = cacheNamespaces.find((n) => n.id === Number(id));
        if (!ns) return fail(res, 404, '命名空间记录不存在');
        if (path.endsWith('/approve') || path.endsWith('/enable')) ns.status = 1;
        else if (path.endsWith('/reject')) ns.status = 2;
        else ns.status = 3;
        if (remark !== undefined && remark !== null) ns.remark = String(remark);
        ns.approveTime = now();
        return ok(res, true);
      }
      if (method === 'POST' && path === '/system/cache/governance/mode') {
        const { appName, mode } = body as Record<string, never>;
        if (mode !== 'OBSERVE' && mode !== 'ENFORCE') return fail(res, 400, '治理模式仅支持 OBSERVE / ENFORCE');
        governanceModes[String(appName)] = String(mode);
        return ok(res, true);
      }
    }

    // ---------- 缓存监控（P1 只读 + P2 参数覆盖） ----------
    if (path.startsWith('/system/cache/config')) {
      if (method === 'GET' && path === '/system/cache/config/list') {
        const appName = query.get('appName');
        return ok(res, cacheOverrides.filter((o) => o.appName === appName));
      }
      if (method === 'POST' && path === '/system/cache/config/update') {
        const { instanceId, expireMs, cacheNullValue, penetrationProtect, penetrationProtectTimeoutMs, enabled } = body as Record<string, never>;
        const inst = cacheInstances.find((c) => c.id === Number(instanceId));
        if (!inst) return fail(res, 404, '缓存实例记录不存在');
        let ov = cacheOverrides.find((o) => o.appName === inst.appName && o.group === inst.groupName && o.cacheName === inst.cacheName);
        if (!ov) {
          ov = { appName: inst.appName, group: inst.groupName, cacheName: inst.cacheName };
          cacheOverrides.push(ov);
        }
        if (expireMs !== undefined && expireMs !== null) ov.expireMs = Number(expireMs);
        if (cacheNullValue !== undefined && cacheNullValue !== null) ov.cacheNullValue = Boolean(cacheNullValue);
        if (penetrationProtect !== undefined && penetrationProtect !== null) ov.penetrationProtect = Boolean(penetrationProtect);
        if (penetrationProtectTimeoutMs !== undefined && penetrationProtectTimeoutMs !== null) ov.penetrationProtectTimeoutMs = Number(penetrationProtectTimeoutMs);
        if (enabled !== undefined && enabled !== null) ov.enabled = Boolean(enabled);
        // demo：让列表 TTL 反映覆盖
        if (ov.expireMs !== undefined) inst.expireMs = ov.expireMs;
        return ok(res, true);
      }
      if (method === 'POST' && path === '/system/cache/config/reset') {
        const { instanceId } = body as Record<string, never>;
        const inst = cacheInstances.find((c) => c.id === Number(instanceId));
        if (!inst) return fail(res, 404, '缓存实例记录不存在');
        const idx = cacheOverrides.findIndex((o) => o.appName === inst.appName && o.group === inst.groupName && o.cacheName === inst.cacheName);
        if (idx >= 0) cacheOverrides.splice(idx, 1);
        return ok(res, true);
      }
    }

    if (path.startsWith('/system/cache/query')) {

      if (method === 'GET' && path === '/system/cache/query/apps') {
        return ok(res, [...new Set(cacheInstances.map((c) => c.appName))]);
      }

      if (method === 'POST' && path === '/system/cache/query/instance/page') {
        const { appName, cacheName, cacheType, status, page, size } = body as Record<string, never>;
        let list = [...cacheInstances];
        if (appName) list = list.filter((c) => c.appName === appName);
        if (cacheName) list = list.filter((c) => c.cacheName.includes(String(cacheName)));
        if (cacheType) list = list.filter((c) => c.cacheType === cacheType);
        if (status !== undefined && status !== null && status !== '') list = list.filter((c) => c.status === Number(status));
        return ok(res, paginate(list, Number(page ?? 1), Number(size ?? 10)));
      }

      m = match(path, '/system/cache/query/instance/:id/detail');
      if (m && method === 'GET') {
        const inst = cacheInstances.find((c) => c.id === Number(m![1]));
        if (!inst) return fail(res, 404, '缓存实例记录不存在');
        return ok(res, {
          ...inst,
          declareMethods: [
            { method: 'UserService#getUserById', keyExpression: "'user:' + #userId", expireMs: inst.expireMs, cacheType: inst.cacheType, enabled: true, cacheNullValue: false },
          ],
          currentStats: [
            { group: inst.groupName, cacheName: inst.cacheName, getHitCount: 8200, getMissCount: 1300, getExpireCount: 40, getFailCount: 0, putSuccessCount: 1300, putFailCount: 0, removeSuccessCount: 60, removeFailCount: 0, loadSuccessCount: 1260, loadFailCount: 0, avgGetTime: 1.2, avgPutTime: 2.1, avgRemoveTime: 1.0, avgLoadTime: 12.5, hitRate: 0.863, qps: 158.3, putTps: 21.7 },
          ],
        });
      }

      if (method === 'POST' && path === '/system/cache/query/stat/history') {
        const { startTime, endTime } = body as Record<string, never>;
        const start = new Date(String(startTime)).getTime();
        const end = new Date(String(endTime)).getTime();
        const step = 60_000;
        const points = [];
        for (let t = Math.max(start, end - 24 * 3600_000); t <= end; t += step) {
          const wave = Math.sin(t / 600_000);
          points.push({
            instanceId: '192.168.1.10:8080',
            statStart: new Date(t - step).toISOString(),
            statEnd: new Date(t).toISOString(),
            hitRate: 0.85 + 0.08 * wave,
            qps: 140 + 40 * wave,
            putTps: 20 + 6 * wave,
            avgGetTime: 1.2 + 0.3 * wave,
            avgPutTime: 2.1,
            getHitCount: 8000, getMissCount: 1200, getExpireCount: 30, getFailCount: 0,
            putSuccessCount: 1200, putFailCount: 0,
          });
        }
        return ok(res, points);
      }

      if (method === 'POST' && path === '/system/cache/query/keys/browse') {
        const { instanceId, pattern, cursor, limit } = body as Record<string, never>;
        const inst = cacheInstances.find((c) => c.id === Number(instanceId));
        if (!inst) return fail(res, 404, '缓存实例记录不存在');
        const prefix = inst.keyPrefix ?? '';
        const all = Array.from({ length: 120 }, (_, i) => `${prefix}user:${1000 + i}`);
        const glob = String(pattern ?? '');
        const re = new RegExp('^' + glob.replace(/[.+^${}()|[\]\\]/g, '\\$&').replace(/\*/g, '.*').replace(/\?/g, '.') + '$');
        const matched = glob ? all.filter((k) => re.test(k.slice(prefix.length))) : all;
        const offset = Number(cursor ?? 0);
        const capped = Math.min(Number(limit ?? 50), 500);
        const keys = matched.slice(offset, offset + capped).map((key) => ({ key, ttlMillis: 1500000, sizeBytes: 256 }));
        const hasMore = offset + capped < matched.length;
        return ok(res, { keys, nextCursor: hasMore ? String(offset + capped) : undefined, hasMore });
      }

      if (method === 'POST' && path === '/system/cache/query/keys/preview') {
        const { key } = body as Record<string, never>;
        // mock 同样演示脱敏：敏感字段替换为 ***
        return ok(res, {
          key: String(key), exists: true, previewable: true, truncated: false,
          ttlMillis: 1500000, sizeBytes: 256,
          valueJson: JSON.stringify({ id: 1001, name: '西施惠', password: '***', phone: '***', remark: '岛屿管理员' }),
        });
      }
    }

    // ---------- 菜单 ----------
    if (method === 'GET' && path === '/system/menus/query/list') {
      // 后端此接口直接返回裸 List（无 BaseResponse 包装），Mock 保持同构
      const name = query.get('name');
      const status = query.get('status');
      let list = [...menus];
      if (name) list = list.filter((mn) => mn.name.includes(name));
      if (status !== null && status !== '') list = list.filter((mn) => mn.status === Number(status));
      res.setHeader('Content-Type', 'application/json; charset=utf-8');
      res.end(JSON.stringify(list));
      return;
    }

    if (method === 'GET' && path === '/system/menus/query/simple-list') {
      return ok(res, menus.filter((mn) => mn.type !== 2).map((mn) => ({ id: mn.id, name: mn.name, parentId: mn.parentId, type: mn.type, sort: mn.sort })));
    }

    if (method === 'POST' && path === '/system/menus') {
      const { name, type, parentId, permission, sort, path: menuPath, icon, component, componentName } = body as Record<string, never>;
      menus.push({
        id: nextId(),
        name: String(name),
        permission: permission ? String(permission) : undefined,
        type: Number(type ?? 1),
        sort: Number(sort ?? 0),
        parentId: Number(parentId ?? 0),
        path: menuPath ? String(menuPath) : undefined,
        icon: icon ? String(icon) : undefined,
        component: component ? String(component) : undefined,
        componentName: componentName ? String(componentName) : undefined,
        status: 1,
        visible: true,
        keepAlive: false,
        alwaysShow: false,
        createTime: now(),
      });
      return ok(res, nextId());
    }

    m = match(path, '/system/menus/:id');
    if (m) {
      const menuId = Number(m[1]);
      const menu = menus.find((mn) => mn.id === menuId);
      if (method === 'GET') {
        if (!menu) return fail(res, 404, '菜单不存在');
        return ok(res, menu);
      }
      if (method === 'PUT') {
        if (!menu) return fail(res, 404, '菜单不存在');
        const { name, type, parentId, permission, sort, path: menuPath, icon, component, componentName } = body as Record<string, never>;
        if (name !== undefined) menu.name = String(name);
        if (type !== undefined) menu.type = Number(type);
        if (parentId !== undefined) menu.parentId = Number(parentId);
        if (permission !== undefined) menu.permission = permission ? String(permission) : undefined;
        if (sort !== undefined) menu.sort = Number(sort);
        if (menuPath !== undefined) menu.path = menuPath ? String(menuPath) : undefined;
        if (icon !== undefined) menu.icon = icon ? String(icon) : undefined;
        if (component !== undefined) menu.component = component ? String(component) : undefined;
        if (componentName !== undefined) menu.componentName = componentName ? String(componentName) : undefined;
        return ok(res, true);
      }
      if (method === 'DELETE') {
        if (menus.some((mn) => mn.parentId === menuId)) {
          return fail(res, 400, '存在子菜单，无法删除');
        }
        const idx = menus.findIndex((mn) => mn.id === menuId);
        if (idx >= 0) menus.splice(idx, 1);
        return ok(res, true);
      }
    }

    // ---------- 部门 ----------
    if (method === 'GET' && path === '/system/depts/list') {
      const name = query.get('name');
      let list = [...depts];
      if (name) list = list.filter((d) => d.name.includes(name));
      return ok(res, list);
    }

    if (method === 'GET' && path === '/system/depts/simple-list') {
      return ok(res, depts.map((d) => ({ id: d.id, name: d.name, parentId: d.parentId, sort: d.sort })));
    }

    if (method === 'POST' && path === '/system/depts') {
      const { name, parentId, sort, phone, email } = body as Record<string, never>;
      depts.push({
        id: nextId(),
        name: String(name),
        parentId: Number(parentId ?? 0),
        sort: Number(sort ?? 0),
        phone: phone ? String(phone) : undefined,
        email: email ? String(email) : undefined,
        status: 1,
        createTime: now(),
      });
      return ok(res, nextId());
    }

    m = match(path, '/system/depts/:id');
    if (m) {
      const deptId = Number(m[1]);
      const dept = depts.find((d) => d.id === deptId);
      if (method === 'GET') {
        if (!dept) return fail(res, 404, '部门不存在');
        return ok(res, dept);
      }
      if (method === 'PUT') {
        if (!dept) return fail(res, 404, '部门不存在');
        const { name, parentId, sort, phone, email } = body as Record<string, never>;
        if (name !== undefined) dept.name = String(name);
        if (parentId !== undefined) dept.parentId = Number(parentId);
        if (sort !== undefined) dept.sort = Number(sort);
        if (phone !== undefined) dept.phone = phone ? String(phone) : undefined;
        if (email !== undefined) dept.email = email ? String(email) : undefined;
        return ok(res, true);
      }
    }

    if (method === 'POST' && path === '/system/depts/batch') {
      const ids = (query.get('ids') ?? '').split(',').map(Number).filter((n) => !Number.isNaN(n));
      for (let i = depts.length - 1; i >= 0; i--) {
        if (ids.includes(depts[i].id)) depts.splice(i, 1);
      }
      return ok(res, true);
    }

    // ---------- 岗位 ----------
    if (method === 'POST' && path === '/system/posts/query/page') {
      const { page = 1, size = 10, name, code, status } = body as Record<string, number | string | undefined>;
      let list = [...posts];
      if (name) list = list.filter((p) => p.name.includes(String(name)));
      if (code) list = list.filter((p) => p.code.includes(String(code)));
      if (status !== undefined && status !== null && status !== '') list = list.filter((p) => p.status === Number(status));
      return ok(res, paginate(list, Number(page), Number(size)));
    }

    if (method === 'GET' && path === '/system/posts/query/simple-list') {
      // 后端此接口直接返回裸 List（无 BaseResponse 包装）
      res.setHeader('Content-Type', 'application/json; charset=utf-8');
      res.end(JSON.stringify(posts.filter((p) => p.status === 1).map((p) => ({ id: p.id, code: p.code, name: p.name, sort: p.sort }))));
      return;
    }

    if (method === 'POST' && path === '/system/posts') {
      const { code, name, sort, status, remark } = body as Record<string, never>;
      if (posts.some((p) => p.code === code)) return fail(res, 400, '岗位编码已存在');
      posts.push({
        id: nextId(),
        code: String(code),
        name: String(name),
        sort: Number(sort ?? 0),
        status: Number(status ?? 1),
        remark: remark ? String(remark) : undefined,
        createTime: now(),
      });
      return ok(res, nextId());
    }

    m = match(path, '/system/posts/:id');
    if (m) {
      const postId = Number(m[1]);
      const post = posts.find((p) => p.id === postId);
      if (method === 'GET') {
        if (!post) return fail(res, 404, '岗位不存在');
        return ok(res, post);
      }
      if (method === 'PUT') {
        if (!post) return fail(res, 404, '岗位不存在');
        const { code, name, sort, status, remark } = body as Record<string, never>;
        if (code !== undefined) post.code = String(code);
        if (name !== undefined) post.name = String(name);
        if (sort !== undefined) post.sort = Number(sort);
        if (status !== undefined) post.status = Number(status);
        if (remark !== undefined) post.remark = remark ? String(remark) : undefined;
        return ok(res, true);
      }
      if (method === 'DELETE') {
        const idx = posts.findIndex((p) => p.id === postId);
        if (idx >= 0) posts.splice(idx, 1);
        return ok(res, true);
      }
    }

    if (method === 'DELETE' && path === '/system/posts/batch') {
      const ids = body as unknown as number[];
      for (let i = posts.length - 1; i >= 0; i--) {
        if (ids.includes(posts[i].id)) posts.splice(i, 1);
      }
      return ok(res, true);
    }

    // ---------- 权限分配 ----------
    if (method === 'GET' && path === '/system/permissions/query/role-menus') {
      const roleId = Number(query.get('roleId'));
      return ok(res, roleMenus.get(roleId) ?? []);
    }

    if (method === 'GET' && path === '/system/permissions/query/user-roles') {
      const userId = Number(query.get('userId'));
      return ok(res, userRoles.get(userId) ?? []);
    }

    if (method === 'POST' && path === '/system/permissions/assign-role-menu') {
      const { roleId, menuIds } = body as { roleId?: number; menuIds?: number[] };
      roleMenus.set(Number(roleId), (menuIds ?? []).map(Number));
      return ok(res, true);
    }

    if (method === 'POST' && path === '/system/permissions/assign-user-role') {
      const { userId, roleIds } = body as { userId?: number; roleIds?: number[] };
      userRoles.set(Number(userId), (roleIds ?? []).map(Number));
      return ok(res, true);
    }

    // 未命中：交给下一个中间件（或 404）
    next();
  })().catch(() => {
    fail(res, 500, 'Mock 内部错误');
  });
}
