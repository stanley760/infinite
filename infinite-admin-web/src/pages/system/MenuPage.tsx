import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Notification,
  Radio,
  Select,
  Table,
  Tag,
  Title,
  type TableColumn,
} from 'animal-island-ui';
import ConfirmModal from '@/components/ConfirmModal';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import { createMenu, deleteMenu, queryMenuList, updateMenu } from '@/api/system';
import type { MenuItem, SimpleItem } from '@/types/api';

interface SearchValues {
  [key: string]: unknown;
  name: string;
  type: string;
}

interface EditFormValues {
  [key: string]: unknown;
  name?: string;
  type?: number;
  parentId?: string;
  permission?: string;
  sort?: string;
  path?: string;
  icon?: string;
  component?: string;
  componentName?: string;
}

const TYPE_TAG: Record<number, { text: string; color: 'app-teal' | 'app-yellow' | 'app-pink' }> = {
  0: { text: '目录', color: 'app-teal' },
  1: { text: '菜单', color: 'app-yellow' },
  2: { text: '按钮', color: 'app-pink' },
};

interface MenuRow extends MenuItem {
  depth: number;
}

/** 平铺为带缩进层级的行 */
function flatten(menus: MenuItem[], depth = 0): MenuRow[] {
  const sorted = [...menus].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0));
  const out: MenuRow[] = [];
  for (const m of sorted) {
    out.push({ ...m, depth });
    if (m.children?.length) {
      out.push(...flatten(m.children, depth + 1));
    }
  }
  return out;
}

export default function MenuPage() {
  const { hasPermission } = useAuth();
  const [searchForm] = Form.useForm<SearchValues>();
  const [editForm] = Form.useForm<EditFormValues>();

  const [rows, setRows] = useState<MenuRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState<{ name?: string }>({});

  const [parents, setParents] = useState<SimpleItem[]>([]);

  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<MenuItem | null>(null);
  const [childParent, setChildParent] = useState<SimpleItem | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<MenuItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const fetchList = useCallback(
    async (query = search) => {
      setLoading(true);
      try {
        const list = await queryMenuList(query);
        const menuTree = buildTree(list ?? []);
        setRows(flatten(menuTree));
      } catch (e) {
        Notification.error({ message: '菜单列表加载失败', description: e instanceof ApiError ? e.message : '未知错误' });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    fetchList();
    queryMenuList().then((list) => {
      setParents(listToSimple(list ?? []));
    }).catch(() => setParents([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onSearch = (values: SearchValues) => {
    const next = { name: values.name || undefined };
    setSearch(next);
    fetchList(next);
  };

  const openCreate = (parent?: SimpleItem) => {
    setEditing(null);
    setChildParent(parent ?? null);
    editForm.resetFields();
    setEditOpen(true);
  };

  const openEdit = (record: MenuItem) => {
    setEditing(record);
    setChildParent(null);
    editForm.setFieldsValue({
      name: record.name,
      type: record.type,
      parentId: String(record.parentId ?? 0),
      permission: record.permission,
      sort: record.sort != null ? String(record.sort) : '0',
      path: record.path,
      icon: record.icon,
      component: record.component,
      componentName: record.componentName,
    });
    setEditOpen(true);
  };

  const onSave = async (values: EditFormValues) => {
    setSaving(true);
    try {
      const payload = {
        name: values.name!,
        type: values.type ?? 1,
        parentId: values.parentId ? Number(values.parentId) : 0,
        permission: values.permission,
        sort: values.sort ? Number(values.sort) : 0,
        path: values.path,
        icon: values.icon,
        component: values.component,
        componentName: values.componentName,
      };
      if (editing) {
        await updateMenu(editing.id, payload);
        Notification.success({ message: '更新成功', description: `菜单 ${editing.name} 已更新。` });
      } else {
        await createMenu(payload);
        Notification.success({ message: '创建成功', description: `菜单 ${values.name} 已创建。` });
      }
      setEditOpen(false);
      fetchList();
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
      await deleteMenu(deleteTarget.id);
      Notification.success({ message: '删除成功', description: `菜单 ${deleteTarget.name} 已删除。` });
      setDeleteTarget(null);
      fetchList();
    } catch (e) {
      Notification.error({ message: '删除失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setDeleting(false);
    }
  };

  const columns: TableColumn<MenuRow>[] = [
    {
      title: '菜单名称',
      dataIndex: 'name',
      width: 220,
      render: (v, record) => (
        <span className="tree-indent">
          {Array.from({ length: record.depth }).map((_, i) => (
            <span key={i} className="tree-indent__space" />
          ))}
          <strong>{String(v)}</strong>
        </span>
      ),
    },
    {
      title: '类型',
      dataIndex: 'type',
      width: 90,
      render: (v) => {
        const tag = TYPE_TAG[v as number];
        return tag ? <Tag color={tag.color} variant="soft">{tag.text}</Tag> : '-';
      },
    },
    { title: '权限标识', dataIndex: 'permission', width: 180, render: (v) => (v ? String(v) : '-') },
    { title: '路由路径', dataIndex: 'path', width: 150, render: (v) => (v ? String(v) : '-') },
    { title: '排序', dataIndex: 'sort', width: 70 },
    {
      title: '操作',
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::menu:update') ? (
            <Button size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::menu:create') ? (
            <Button size="small" onClick={() => openCreate({ id: record.id, name: record.name })}>
              新增子项
            </Button>
          ) : null}
          {hasPermission('system::menu:delete') ? (
            <Button size="small" danger onClick={() => setDeleteTarget(record)}>
              删除
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  const parentOptions = [
    { key: '0', label: '根目录' },
    ...parents.map((p) => ({ key: String(p.id), label: String(p.name) })),
  ];

  return (
    <>
      <Title size="middle" color="app-blue">
        菜单管理
      </Title>

      <Card>
        <div className="page-toolbar">
          <Form form={searchForm} layout="inline" onFinish={(values) => onSearch(values as unknown as SearchValues)} initialValues={{ name: '', type: '' }}>
            <div className="page-toolbar__search">
              <FormItem name="name" noStyle>
                <Input placeholder="菜单名称" allowClear />
              </FormItem>
            </div>
            <div className="page-toolbar__actions">
              <Button type="primary" htmlType="submit">
                搜索
              </Button>
              {hasPermission('system::menu:create') ? (
                <Button type="primary" onClick={() => openCreate()}>
                  新增菜单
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
          emptyText="还没有菜单"
        />
      </Card>

      <Modal
        open={editOpen}
        title={editing ? `编辑菜单 · ${editing.name}` : childParent ? `新增子菜单 · ${childParent.name}` : '新增菜单'}
        onClose={() => setEditOpen(false)}
        width={560}
        typewriter={false}
        footer={null}
      >
        <Form form={editForm} layout="vertical" onFinish={(values) => onSave(values as unknown as EditFormValues)} initialValues={{ type: 1, parentId: '0', sort: '0' }}>
          <FormItem label="上级菜单" name="parentId">
            <Select options={parentOptions} value={undefined as unknown as string} onChange={() => {}} />
          </FormItem>
          <FormItem label="菜单类型" name="type">
            <Radio
              options={[
                { label: '目录', value: 0 },
                { label: '菜单', value: 1 },
                { label: '按钮', value: 2 },
              ]}
            />
          </FormItem>
          <FormItem label="菜单名称" name="name" rules={[{ required: true, message: '请输入菜单名称' }]}>
            <Input placeholder="如：用户管理" allowClear />
          </FormItem>
          <FormItem label="权限标识" name="permission">
            <Input placeholder="如：system::user:query" allowClear />
          </FormItem>
          <FormItem label="路由路径" name="path">
            <Input placeholder="如：/system/user" allowClear />
          </FormItem>
          <FormItem label="组件路径" name="component">
            <Input placeholder="如：system/user/index" allowClear />
          </FormItem>
          <FormItem label="组件名称" name="componentName">
            <Input placeholder="如：UserManagement" allowClear />
          </FormItem>
          <FormItem label="显示顺序" name="sort">
            <Input placeholder="数字越小越靠前" allowClear />
          </FormItem>
          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setEditOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={saving}>
                {editing ? '保存修改' : '创建菜单'}
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!deleteTarget}
        title="删除这个菜单？"
        danger
        loading={deleting}
        confirmText="确认删除"
        onClose={() => setDeleteTarget(null)}
        onConfirm={onDelete}
        content={<>确定要删除菜单 <strong>{deleteTarget?.name}</strong> 吗？请先确认其下没有子菜单。该操作不可撤销。</>}
      />
    </>
  );
}

// ==================== 工具函数 ====================

function buildTree(list: MenuItem[]): MenuItem[] {
  const map = new Map<number, MenuItem>();
  const roots: MenuItem[] = [];
  for (const item of list) {
    map.set(item.id, { ...item, children: [] });
  }
  for (const item of map.values()) {
    if (item.parentId && map.has(item.parentId)) {
      map.get(item.parentId)!.children!.push(item);
    } else {
      roots.push(item);
    }
  }
  return roots;
}

function listToSimple(list: MenuItem[]): SimpleItem[] {
  const out: SimpleItem[] = [];
  const walk = (nodes: MenuItem[], prefix: string) => {
    for (const n of [...nodes].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))) {
      out.push({ id: n.id, name: prefix + n.name });
      if (n.children?.length) walk(n.children, prefix + '　');
    }
  };
  walk(buildTree(list), '');
  return out;
}
