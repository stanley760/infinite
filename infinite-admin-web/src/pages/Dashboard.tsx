import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Card,
  Divider,
  Icon,
  Skeleton,
  Tag,
  Title,
  Typewriter,
  Wallet,
  type CardColor,
} from 'animal-island-ui';
import { useAuth } from '@/store/auth';
import { queryUserPage } from '@/api/system';
import { queryRolePage } from '@/api/system';
import { queryDeptList } from '@/api/system';
import { queryPostPage } from '@/api/system';
import { NAV_ITEMS } from '@/config/nav';

interface Stats {
  users: number;
  roles: number;
  depts: number;
  posts: number;
}

const ROLE_TAG_COLORS = ['app-teal', 'app-yellow', 'app-pink', 'app-blue', 'app-green', 'purple'] as const;

export default function Dashboard() {
  const { permissionInfo, hasPermission } = useAuth();
  const [stats, setStats] = useState<Stats | null>(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      queryUserPage({ page: 1, size: 1 }).then((r) => r.totalRow),
      queryRolePage({ page: 1, size: 1 }).then((r) => r.totalRow),
      queryDeptList().then((r) => r.length),
      queryPostPage({ page: 1, size: 1 }).then((r) => r.totalRow),
    ])
      .then(([users, roles, depts, posts]) => {
        if (!cancelled) setStats({ users, roles, depts, posts });
      })
      .catch(() => {
        if (!cancelled) setFailed(true);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const user = permissionInfo?.user;
  const nickname = user?.nickname || user?.username || '岛民';
  const roles = permissionInfo?.roles ?? [];
  const permissions = permissionInfo?.permissions ?? [];

  const statCards: Array<{ label: string; value?: number; icon: 'icon-chat' | 'icon-variant' | 'icon-helicopter' | 'icon-diy'; color: CardColor }> = [
    { label: '岛民用户', value: stats?.users, icon: 'icon-chat', color: 'app-teal' },
    { label: '角色', value: stats?.roles, icon: 'icon-variant', color: 'app-yellow' },
    { label: '部门', value: stats?.depts, icon: 'icon-helicopter', color: 'app-blue' },
    { label: '岗位', value: stats?.posts, icon: 'icon-diy', color: 'app-green' },
  ];

  return (
    <>
      <Card color="app-teal">
        <div className="dash-welcome">
          <div>
            <h2 className="dash-welcome__hello">
              <Typewriter speed={50}>你好，{nickname}！今天岛上天气晴朗。</Typewriter>
            </h2>
            <p className="dash-welcome__sub">
              这是 infinite 后台管理系统的动物之森风格工作台，左侧可以前往各个功能小岛。
            </p>
          </div>
          <Wallet value={stats ? Number(stats.users) + Number(stats.roles) + Number(stats.depts) + Number(stats.posts) : 0} size="medium" />
        </div>
      </Card>

      <Title size="middle" color="app-yellow">
        小岛概况
      </Title>
      <div className="dash-grid">
        {statCards.map((item) => (
          <Card key={item.label} color={item.color}>
            <div className="dash-stat">
              <Icon name={item.icon} size={40} bounce />
              <div>
                {item.value === undefined ? (
                  <Skeleton variant="text" width={64} active />
                ) : (
                  <div className="dash-stat__value">{item.value}</div>
                )}
                <div className="dash-stat__label">{item.label}</div>
              </div>
            </div>
          </Card>
        ))}
      </div>
      {failed ? (
        <Card type="dashed">
          <p style={{ margin: 0, fontSize: 13 }}>
            小岛概况数据暂时拉取不到（后端未启动？），本地 Mock 模式下刷新页面即可恢复。
          </p>
        </Card>
      ) : null}

      <Title size="middle" color="app-pink">
        快捷通道
      </Title>
      <Card>
        <div className="quick-links">
          {NAV_ITEMS.filter((n) => n.path !== '/' && hasPermission(n.permission)).map((item) => (
            <Link key={item.path} to={item.path} className="quick-link">
              <Icon name={item.icon} size={22} />
              {item.title}
            </Link>
          ))}
        </div>
        <Divider type="wave-yellow" />
        <p style={{ margin: 0, fontSize: 13, color: 'var(--animal-text-color-secondary, #a38b6a)' }}>
          三端适配提示：本页面在 PC 浏览器、手机浏览器 / App（Capacitor）、微信小程序 web-view 中均可正常运行，布局自动切换。
        </p>
      </Card>

      <Title size="middle" color="app-blue">
        我的身份
      </Title>
      <Card>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 10 }}>
          {roles.length > 0 ? (
            roles.map((role, i) => (
              <Tag key={role} color={ROLE_TAG_COLORS[i % ROLE_TAG_COLORS.length]} variant="soft">
                {role}
              </Tag>
            ))
          ) : (
            <Tag>暂无角色</Tag>
          )}
        </div>
        <Divider type="dashed-teal" />
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {permissions.slice(0, 24).map((perm) => (
            <Tag key={perm} variant="outlined" color="default">
              {perm}
            </Tag>
          ))}
          {permissions.length > 24 ? <Tag>+{permissions.length - 24} 项</Tag> : null}
          {permissions.length === 0 ? <Tag>暂无权限标识</Tag> : null}
        </div>
      </Card>
    </>
  );
}
