import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  Card,
  Checkbox,
  Form,
  FormItem,
  Input,
  Modal,
  Notification,
  Pagination,
  Radio,
  Select,
  Table,
  Title,
  type TableColumn,
} from 'animal-island-ui';
import StatusTag from '@/components/StatusTag';
import ConfirmModal from '@/components/ConfirmModal';
import { formatDateTime } from '@/utils/format';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import {
  changeUserStatus,
  createUser,
  deleteUser,
  queryDeptSimpleList,
  queryPostSimpleList,
  queryRoleSimpleList,
  queryUserPage,
  queryUserRoles,
  assignUserRoles,
  kickUser,
  resetPassword,
  updateUser,
} from '@/api/system';
import type { SimpleItem, UserItem, UserUpdateReq } from '@/types/api';

interface SearchValues {
  [key: string]: unknown;
  username: string;
  mobile: string;
  status: string;
  deptId: string;
}

interface EditFormValues {
  [key: string]: unknown;
  username?: string;
  password?: string;
  nickName?: string;
  sex?: number;
  email?: string;
  mobile?: string;
  remark?: string;
  deptId?: string;
  postIds?: Array<string | number>;
}

const PAGE_SIZE = 10;

export default function UserPage() {
  const { hasPermission, auth } = useAuth();
  const [searchForm] = Form.useForm<SearchValues>();
  const [editForm] = Form.useForm<EditFormValues>();
  const [rows, setRows] = useState<UserItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);

  const [depts, setDepts] = useState<SimpleItem[]>([]);
  const [posts, setPosts] = useState<SimpleItem[]>([]);
  const [roles, setRoles] = useState<SimpleItem[]>([]);

  const [search, setSearch] = useState<{ username?: string; mobile?: string; status?: number; deptId?: number }>({});

  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<UserItem | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<UserItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const [resetTarget, setResetTarget] = useState<UserItem | null>(null);
  const [newPassword, setNewPassword] = useState('');
  const [resetting, setResetting] = useState(false);

  // 踢下线：确认后让该用户所有设备的登录态失效
  const [kickTarget, setKickTarget] = useState<UserItem | null>(null);
  const [kicking, setKicking] = useState(false);

  const [roleTarget, setRoleTarget] = useState<UserItem | null>(null);
  const [roleIds, setRoleIds] = useState<Array<string | number>>([]);
  const [roleSaving, setRoleSaving] = useState(false);

  const fetchPage = useCallback(
    async (p: number, query = search) => {
      setLoading(true);
      try {
        const result = await queryUserPage({ page: p, size: PAGE_SIZE, ...query });
        setRows(result.records ?? []);
        setTotal(result.totalRow ?? 0);
        setPage(p);
      } catch (e) {
        Notification.error({ message: '用户列表加载失败', description: e instanceof ApiError ? e.message : '未知错误' });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    fetchPage(1);
    queryDeptSimpleList().then(setDepts).catch(() => setDepts([]));
    queryPostSimpleList().then(setPosts).catch(() => setPosts([]));
    queryRoleSimpleList().then(setRoles).catch(() => setRoles([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const deptName = useCallback(
    (deptId?: number) => depts.find((d) => d.id === deptId)?.name ?? (deptId ? `#${deptId}` : '-'),
    [depts],
  );

  const onSearch = (values: SearchValues) => {
    const next = {
      username: values.username || undefined,
      mobile: values.mobile || undefined,
      status: values.status ? Number(values.status) : undefined,
      deptId: values.deptId ? Number(values.deptId) : undefined,
    };
    setSearch(next);
    fetchPage(1, next);
  };

  const onReset = () => {
    searchForm.resetFields();
    const next = {};
    setSearch(next);
    fetchPage(1, next);
  };

  const openCreate = () => {
    setEditing(null);
    editForm.resetFields();
    setEditOpen(true);
  };

  const openEdit = (record: UserItem) => {
    setEditing(record);
    editForm.setFieldsValue({
      username: record.username,
      nickName: record.nickname,
      sex: record.sex,
      email: record.email,
      mobile: record.mobile,
      remark: record.remark,
      deptId: record.deptId != null ? String(record.deptId) : undefined,
      postIds: record.postIds ?? [],
    });
    setEditOpen(true);
  };

  const onSave = async (values: EditFormValues) => {
    setSaving(true);
    try {
      if (editing) {
        const data: UserUpdateReq = {
          nickName: values.nickName,
          sex: values.sex,
          email: values.email,
          mobile: values.mobile,
          remark: values.remark,
          deptId: values.deptId ? Number(values.deptId) : undefined,
          postIds: (values.postIds ?? []).map(Number),
        };
        await updateUser(editing.id, data);
        Notification.success({ message: '更新成功', description: `用户 ${editing.username} 已更新。` });
      } else {
        await createUser({
          username: values.username!,
          password: values.password!,
          nickName: values.nickName!,
          sex: values.sex,
          email: values.email,
          mobile: values.mobile,
          remark: values.remark,
          deptId: values.deptId ? Number(values.deptId) : undefined,
          postIds: (values.postIds ?? []).map(Number),
        });
        Notification.success({ message: '创建成功', description: `新岛民 ${values.username} 已登岛。` });
      }
      setEditOpen(false);
      fetchPage(page);
    } catch (e) {
      Notification.error({ message: '保存失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setSaving(false);
    }
  };

  const onDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await deleteUser(deleteTarget.id);
      Notification.success({ message: '删除成功', description: `用户 ${deleteTarget.username} 已离岛。` });
      setDeleteTarget(null);
      fetchPage(page);
    } catch (e) {
      Notification.error({ message: '删除失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setDeleting(false);
    }
  };

  const onToggleStatus = async (record: UserItem) => {
    const operation = record.status === 1 ? 0 : 1;
    try {
      await changeUserStatus(record.id, operation as 0 | 1);
      Notification.success({ message: '状态已更新', description: `${record.username} 已${operation === 1 ? '启用' : '禁用'}。` });
      fetchPage(page);
    } catch (e) {
      Notification.error({ message: '状态变更失败', description: e instanceof ApiError ? e.message : '未知错误' });
    }
  };

  const onResetPassword = async () => {
    if (!resetTarget) return;
    if (!newPassword || newPassword.length < 6) {
      Notification.warning({ message: '请输入至少 6 位的新密码' });
      return;
    }
    setResetting(true);
    try {
      await resetPassword(resetTarget.id, newPassword);
      Notification.success({ message: '密码已重置', description: `用户 ${resetTarget.username} 的密码已重置。` });
      setResetTarget(null);
      setNewPassword('');
    } catch (e) {
      Notification.error({ message: '重置失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setResetting(false);
    }
  };

  const onKick = async () => {
    if (!kickTarget) return;
    setKicking(true);
    try {
      await kickUser(kickTarget.id);
      Notification.success({ message: '已踢下线', description: `用户 ${kickTarget.username} 在所有设备上的登录态已失效。` });
      setKickTarget(null);
      fetchPage(page);
    } catch (e) {
      Notification.error({ message: '操作失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setKicking(false);
    }
  };

  const openAssignRoles = async (record: UserItem) => {
    setRoleTarget(record);
    setRoleIds([]);
    try {
      const ids = await queryUserRoles(record.id);
      setRoleIds((ids ?? []).map(String));
    } catch {
      setRoleIds([]);
    }
  };

  const onAssignRoles = async () => {
    if (!roleTarget) return;
    setRoleSaving(true);
    try {
      await assignUserRoles(roleTarget.id, roleIds.map(Number));
      Notification.success({ message: '角色已分配', description: `用户 ${roleTarget.username} 的角色已更新。` });
      setRoleTarget(null);
    } catch (e) {
      Notification.error({ message: '分配失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setRoleSaving(false);
    }
  };

  const columns: TableColumn<UserItem>[] = [
    { title: 'ID', dataIndex: 'id', width: 64 },
    { title: '用户名', dataIndex: 'username', width: 120 },
    { title: '昵称', dataIndex: 'nickname', width: 120 },
    { title: '部门', dataIndex: 'deptId', width: 110, render: (v) => deptName(v as number) },
    { title: '手机号', dataIndex: 'mobile', width: 130, render: (v) => (v ? String(v) : '-') },
    { title: '状态', dataIndex: 'status', width: 84, render: (v) => <StatusTag status={v as number} /> },
    { title: '最后登录', dataIndex: 'loginDate', width: 140, render: (v) => formatDateTime(v as string) },
    {
      title: '操作',
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::user:update') ? (
            <Button size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::user:update-pwd') ? (
            <Button size="small" onClick={() => setResetTarget(record)}>
              重置密码
            </Button>
          ) : null}
          {hasPermission('system::user:update') ? (
            <Button size="small" onClick={() => openAssignRoles(record)}>
              分配角色
            </Button>
          ) : null}
          {hasPermission('system::user:update') && record.status !== 2 ? (
            <Button size="small" onClick={() => onToggleStatus(record)}>
              {record.status === 1 ? '禁用' : '启用'}
            </Button>
          ) : null}
          {hasPermission('system::user:kick') && record.id !== auth?.userId ? (
            <Button size="small" onClick={() => setKickTarget(record)}>
              踢下线
            </Button>
          ) : null}
          {hasPermission('system::user:delete') ? (
            <Button size="small" danger onClick={() => setDeleteTarget(record)}>
              删除
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  const deptOptions = [{ key: '', label: '全部部门' }, ...depts.map((d) => ({ key: String(d.id), label: d.name }))];
  const statusOptions = [
    { key: '', label: '全部状态' },
    { key: '1', label: '启用' },
    { key: '0', label: '禁用' },
    { key: '2', label: '锁定' },
  ];

  return (
    <>
      <Title size="middle" color="app-teal">
        用户管理
      </Title>

      <Card>
        <div className="page-toolbar">
          <Form form={searchForm} layout="inline" onFinish={(values) => onSearch(values as unknown as SearchValues)} initialValues={{ username: '', mobile: '', status: '', deptId: '' }}>
            <div className="page-toolbar__search">
              <FormItem name="username" noStyle>
                <Input placeholder="用户名" allowClear />
              </FormItem>
              <FormItem name="mobile" noStyle>
                <Input placeholder="手机号" allowClear />
              </FormItem>
              <FormItem name="status" noStyle>
                <Select options={statusOptions} value={undefined as unknown as string} onChange={() => {}} placeholder="状态" />
              </FormItem>
              <FormItem name="deptId" noStyle>
                <Select options={deptOptions} value={undefined as unknown as string} onChange={() => {}} placeholder="部门" />
              </FormItem>
            </div>
            <div className="page-toolbar__actions">
              <Button type="primary" htmlType="submit">
                搜索
              </Button>
              <Button onClick={onReset} type="primary" ghost>重置</Button>
              {hasPermission('system::user:create') ? (
                <Button type="primary" onClick={openCreate}>
                  新增用户
                </Button>
              ) : null}
            </div>
          </Form>
        </div>
      </Card>

      <Card>
        <Table
          columns={columns as unknown as TableColumn[]}
          dataSource={rows as unknown as Record<string, unknown>[]}
          rowKey="id"
          loading={loading}
          emptyText="岛上还没有这位岛民"
          scroll={{ x: 900 }}
        />
        <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 12 }}>
          <Pagination
            total={total}
            current={page}
            pageSize={PAGE_SIZE}
            showTotal
            onChange={(p) => fetchPage(p)}
          />
        </div>
      </Card>

      <Modal
        open={editOpen}
        title={editing ? `编辑用户 · ${editing.username}` : '新增用户'}
        onClose={() => setEditOpen(false)}
        width={560}
        typewriter={false}
        footer={null}
      >
        <Form form={editForm} layout="vertical" onFinish={(values) => onSave(values as unknown as EditFormValues)}>
          {!editing ? (
            <>
              <FormItem label="用户名" name="username" rules={[{ required: true, message: '请输入用户名' }, { min: 4, max: 30, message: '账号长度为 4-30 位' }]}>
                <Input placeholder="登录用户名" allowClear />
              </FormItem>
              <FormItem label="初始密码" name="password" rules={[{ required: true, message: '请输入初始密码' }, { min: 6, message: '密码至少 6 位' }]}>
                <Input type="password" placeholder="至少 6 位" />
              </FormItem>
            </>
          ) : null}
          <FormItem label="昵称" name="nickName" rules={[{ required: true, message: '请输入昵称' }]}>
            <Input placeholder="昵称" allowClear />
          </FormItem>
          <FormItem label="性别" name="sex" initialValue={0}>
            <Radio options={[{ label: '男', value: 0 }, { label: '女', value: 1 }]} />
          </FormItem>
          <FormItem label="邮箱" name="email" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
            <Input placeholder="example@island.com" allowClear />
          </FormItem>
          <FormItem label="手机号" name="mobile" rules={[{ pattern: /^1\d{10}$/, message: '手机号格式不正确' }]}>
            <Input placeholder="13800138000" allowClear />
          </FormItem>
          <FormItem label="部门" name="deptId">
            <Select
              options={[{ key: '', label: '未分配' }, ...depts.map((d) => ({ key: String(d.id), label: d.name }))]}
              value={undefined as unknown as string}
              onChange={() => {}}
            />
          </FormItem>
          <FormItem label="岗位" name="postIds">
            <Checkbox options={posts.map((p) => ({ label: p.name, value: p.id }))} direction="horizontal" />
          </FormItem>
          <FormItem label="备注" name="remark">
            <Input placeholder="备注（可选）" allowClear />
          </FormItem>
          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setEditOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={saving}>
                {editing ? '保存修改' : '创建用户'}
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!deleteTarget}
        title="让这位岛民离岛？"
        danger
        loading={deleting}
        confirmText="确认删除"
        onClose={() => setDeleteTarget(null)}
        onConfirm={onDelete}
        content={
          <>
            确定要删除用户 <strong>{deleteTarget?.username}</strong>（{deleteTarget?.nickname}）吗？该操作不可撤销。
          </>
        }
      />

      <ConfirmModal
        open={!!kickTarget}
        title="让这位用户下线？"
        danger
        loading={kicking}
        confirmText="确认下线"
        onClose={() => setKickTarget(null)}
        onConfirm={onKick}
        content={
          <>
            用户 <strong>{kickTarget?.username}</strong>（{kickTarget?.nickname}）在所有设备上的登录态会立即失效，需要重新登录。
          </>
        }
      />

      <Modal
        open={!!resetTarget}
        title={`重置密码 · ${resetTarget?.username ?? ''}`}
        onClose={() => setResetTarget(null)}
        typewriter={false}
        width={420}
        footer={
          <>
            <Button onClick={() => setResetTarget(null)}>取消</Button>
            <Button type="primary" loading={resetting} onClick={onResetPassword}>
              重置
            </Button>
          </>
        }
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <p style={{ margin: 0, fontSize: 14 }}>为用户 {resetTarget?.username} 设置新密码：</p>
          <Input
            type="password"
            placeholder="新密码（至少 6 位）"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            size="large"
          />
        </div>
      </Modal>

      <Modal
        open={!!roleTarget}
        title={`分配角色 · ${roleTarget?.username ?? ''}`}
        onClose={() => setRoleTarget(null)}
        typewriter={false}
        width={480}
        footer={
          <>
            <Button onClick={() => setRoleTarget(null)}>取消</Button>
            <Button type="primary" loading={roleSaving} onClick={onAssignRoles}>
              保存
            </Button>
          </>
        }
      >
        {roles.length > 0 ? (
          <Checkbox
            options={roles.map((r) => ({ label: r.name, value: r.id }))}
            value={roleIds}
            onChange={setRoleIds}
            direction="vertical"
          />
        ) : (
          <p style={{ margin: 0 }}>暂无可分配的角色。</p>
        )}
      </Modal>
    </>
  );
}
