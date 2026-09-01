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
  Select,
  Table,
  Title,
  Tag,
  type TableColumn,
} from 'animal-island-ui';
import StatusTag from '@/components/StatusTag';
import ConfirmModal from '@/components/ConfirmModal';
import { formatDateTime } from '@/utils/format';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import {
  assignRoleMenus,
  createRole,
  deleteRole,
  queryMenuSimpleList,
  queryRoleMenus,
  queryRolePage,
  updateRole,
} from '@/api/system';
import type { RoleItem, SimpleItem } from '@/types/api';

interface SearchValues {
  [key: string]: unknown;
  name: string;
  code: string;
}

interface EditFormValues {
  [key: string]: unknown;
  name?: string;
  code?: string;
  sort?: string;
  type?: string;
  dataScope?: string;
  remark?: string;
}

const PAGE_SIZE = 10;

const DATA_SCOPES: Record<number, string> = {
  0: '本人',
  1: '本部门及以下',
  2: '本部门',
  3: '自定义',
  4: '全部',
};

export default function RolePage() {
  const { hasPermission } = useAuth();
  const [searchForm] = Form.useForm<SearchValues>();
  const [editForm] = Form.useForm<EditFormValues>();

  const [rows, setRows] = useState<RoleItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState<{ name?: string; code?: string }>({});

  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<RoleItem | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<RoleItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const [menuTarget, setMenuTarget] = useState<RoleItem | null>(null);
  const [menus, setMenus] = useState<SimpleItem[]>([]);
  const [menuIds, setMenuIds] = useState<Array<string | number>>([]);
  const [menuSaving, setMenuSaving] = useState(false);

  const fetchPage = useCallback(
    async (p: number, query = search) => {
      setLoading(true);
      try {
        const result = await queryRolePage({ page: p, size: PAGE_SIZE, ...query });
        setRows(result.records ?? []);
        setTotal(result.totalRow ?? 0);
        setPage(p);
      } catch (e) {
        Notification.error({ message: '角色列表加载失败', description: e instanceof ApiError ? e.message : '未知错误' });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    fetchPage(1);
    queryMenuSimpleList().then(setMenus).catch(() => setMenus([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onSearch = (values: SearchValues) => {
    const next = { name: values.name || undefined, code: values.code || undefined };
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

  const openEdit = (record: RoleItem) => {
    setEditing(record);
    editForm.setFieldsValue({
      name: record.name,
      code: record.code,
      sort: record.sort != null ? String(record.sort) : '0',
      type: String(record.type ?? 2),
      dataScope: String(record.dataScope ?? 0),
      remark: record.remark,
    });
    setEditOpen(true);
  };

  const onSave = async (values: EditFormValues) => {
    setSaving(true);
    try {
      const payload = {
        name: values.name!,
        code: values.code!,
        sort: values.sort ? Number(values.sort) : 0,
        type: values.type ? Number(values.type) : 2,
        dataScope: values.dataScope ? Number(values.dataScope) : 0,
        remark: values.remark,
      };
      if (editing) {
        await updateRole(editing.id, { ...payload });
        Notification.success({ message: '更新成功', description: `角色 ${editing.name} 已更新。` });
      } else {
        await createRole(payload);
        Notification.success({ message: '创建成功', description: `角色 ${values.name} 已创建。` });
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
      await deleteRole(deleteTarget.id);
      Notification.success({ message: '删除成功', description: `角色 ${deleteTarget.name} 已删除。` });
      setDeleteTarget(null);
      fetchPage(page);
    } catch (e) {
      Notification.error({ message: '删除失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setDeleting(false);
    }
  };

  const openAssignMenus = async (record: RoleItem) => {
    setMenuTarget(record);
    setMenuIds([]);
    try {
      const ids = await queryRoleMenus(record.id);
      setMenuIds((ids ?? []).map(String));
    } catch {
      setMenuIds([]);
    }
  };

  const onAssignMenus = async () => {
    if (!menuTarget) return;
    setMenuSaving(true);
    try {
      await assignRoleMenus(menuTarget.id, menuIds.map(Number));
      Notification.success({ message: '菜单权限已更新', description: `角色 ${menuTarget.name} 的菜单权限已保存。` });
      setMenuTarget(null);
    } catch (e) {
      Notification.error({ message: '保存失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setMenuSaving(false);
    }
  };

  const columns: TableColumn<RoleItem>[] = [
    { title: 'ID', dataIndex: 'id', width: 64 },
    { title: '角色名称', dataIndex: 'name', width: 130 },
    { title: '角色编码', dataIndex: 'code', width: 130 },
    { title: '类型', dataIndex: 'type', width: 96, render: (v) => (v === 1 ? <Tag color="app-yellow" variant="soft">系统内置</Tag> : <Tag color="app-blue" variant="soft">自定义</Tag>) },
    { title: '数据权限', dataIndex: 'dataScope', width: 120, render: (v) => DATA_SCOPES[v as number] ?? '-' },
    { title: '排序', dataIndex: 'sort', width: 70 },
    { title: '状态', dataIndex: 'status', width: 84, render: (v) => <StatusTag status={v as number} /> },
    { title: '备注', dataIndex: 'remark', width: 140, render: (v) => (v ? String(v) : '-') },
    { title: '创建时间', dataIndex: 'createTime', width: 140, render: (v) => formatDateTime(v as string) },
    {
      title: '操作',
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::role:update') ? (
            <Button size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::role:update') ? (
            <Button size="small" onClick={() => openAssignMenus(record)}>
              分配菜单
            </Button>
          ) : null}
          {hasPermission('system::role:delete') ? (
            <Button size="small" danger onClick={() => setDeleteTarget(record)}>
              删除
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  return (
    <>
      <Title size="middle" color="app-yellow">
        角色管理
      </Title>

      <Card>
        <div className="page-toolbar">
          <Form form={searchForm} layout="inline" onFinish={(values) => onSearch(values as unknown as SearchValues)} initialValues={{ name: '', code: '' }}>
            <div className="page-toolbar__search">
              <FormItem name="name" noStyle>
                <Input placeholder="角色名称" allowClear />
              </FormItem>
              <FormItem name="code" noStyle>
                <Input placeholder="角色编码" allowClear />
              </FormItem>
            </div>
            <div className="page-toolbar__actions">
              <Button type="primary" htmlType="submit">
                搜索
              </Button>
              <Button onClick={onReset} type="primary" ghost>重置</Button>
              {hasPermission('system::role:create') ? (
                <Button type="primary" onClick={openCreate}>
                  新增角色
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
          emptyText="还没有角色"
          scroll={{ x: 1000 }}
        />
        <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 12 }}>
          <Pagination total={total} current={page} pageSize={PAGE_SIZE} showTotal onChange={(p) => fetchPage(p)} />
        </div>
      </Card>

      <Modal
        open={editOpen}
        title={editing ? `编辑角色 · ${editing.name}` : '新增角色'}
        onClose={() => setEditOpen(false)}
        width={520}
        typewriter={false}
        footer={null}
      >
        <Form form={editForm} layout="vertical" onFinish={(values) => onSave(values as unknown as EditFormValues)}>
          <FormItem label="角色名称" name="name" rules={[{ required: true, message: '请输入角色名称' }]}>
            <Input placeholder="如：岛屿管理员" allowClear />
          </FormItem>
          <FormItem label="角色编码" name="code" rules={[{ required: true, message: '请输入角色编码' }]}>
            <Input placeholder="如：island_admin" allowClear />
          </FormItem>
          <FormItem label="显示顺序" name="sort" initialValue="0">
            <Input placeholder="数字越小越靠前" allowClear />
          </FormItem>
          <FormItem label="角色类型" name="type" initialValue="2">
            <Select
              options={[{ key: '2', label: '自定义' }, { key: '1', label: '系统内置' }]}
              value={undefined as unknown as string}
              onChange={() => {}}
            />
          </FormItem>
          <FormItem label="数据权限范围" name="dataScope" initialValue="0">
            <Select
              options={Object.entries(DATA_SCOPES).map(([k, v]) => ({ key: k, label: v }))}
              value={undefined as unknown as string}
              onChange={() => {}}
            />
          </FormItem>
          <FormItem label="备注" name="remark">
            <Input placeholder="备注（可选）" allowClear />
          </FormItem>
          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setEditOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={saving}>
                {editing ? '保存修改' : '创建角色'}
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!deleteTarget}
        title="删除这个角色？"
        danger
        loading={deleting}
        confirmText="确认删除"
        onClose={() => setDeleteTarget(null)}
        onConfirm={onDelete}
        content={<>确定要删除角色 <strong>{deleteTarget?.name}</strong> 吗？该操作不可撤销。</>}
      />

      <Modal
        open={!!menuTarget}
        title={`分配菜单 · ${menuTarget?.name ?? ''}`}
        onClose={() => setMenuTarget(null)}
        typewriter={false}
        width={480}
        footer={
          <>
            <Button onClick={() => setMenuTarget(null)}>取消</Button>
            <Button type="primary" loading={menuSaving} onClick={onAssignMenus}>
              保存
            </Button>
          </>
        }
      >
        {menus.length > 0 ? (
          <Checkbox
            options={menus.map((m) => ({ label: m.name, value: m.id }))}
            value={menuIds}
            onChange={setMenuIds}
            direction="vertical"
          />
        ) : (
          <p style={{ margin: 0 }}>暂无可分配的菜单。</p>
        )}
      </Modal>
    </>
  );
}
