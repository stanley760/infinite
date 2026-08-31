import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Notification,
  Select,
  Table,
  Title,
  type TableColumn,
} from 'animal-island-ui';
import StatusTag from '@/components/StatusTag';
import ConfirmModal from '@/components/ConfirmModal';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import { createDept, deleteDept, queryDeptList, updateDept } from '@/api/system';
import type { DeptItem, SimpleItem } from '@/types/api';

interface SearchValues {
  [key: string]: unknown;
  name: string;
}

interface EditFormValues {
  [key: string]: unknown;
  name?: string;
  parentId?: string;
  sort?: string;
  phone?: string;
  email?: string;
}

interface DeptRow extends DeptItem {
  depth: number;
}

function flatten(depts: DeptItem[], depth = 0): DeptRow[] {
  const sorted = [...depts].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0));
  const out: DeptRow[] = [];
  for (const d of sorted) {
    out.push({ ...d, depth });
    if (d.children?.length) {
      out.push(...flatten(d.children, depth + 1));
    }
  }
  return out;
}

function buildTree(list: DeptItem[]): DeptItem[] {
  const map = new Map<number, DeptItem>();
  const roots: DeptItem[] = [];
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

export default function DeptPage() {
  const { hasPermission } = useAuth();
  const [searchForm] = Form.useForm<SearchValues>();
  const [editForm] = Form.useForm<EditFormValues>();

  const [rows, setRows] = useState<DeptRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState<{ name?: string }>({});

  const [parents, setParents] = useState<SimpleItem[]>([]);

  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<DeptItem | null>(null);
  const [childParent, setChildParent] = useState<SimpleItem | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<DeptItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const fetchList = useCallback(
    async (query = search) => {
      setLoading(true);
      try {
        const list = await queryDeptList(query);
        const tree = buildTree(list ?? []);
        setRows(flatten(tree));
        setParents(toSimple(tree));
      } catch (e) {
        Notification.error({ message: '部门列表加载失败', description: e instanceof ApiError ? e.message : '未知错误' });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    fetchList();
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

  const openEdit = (record: DeptItem) => {
    setEditing(record);
    setChildParent(null);
    editForm.setFieldsValue({
      name: record.name,
      parentId: String(record.parentId ?? 0),
      sort: record.sort != null ? String(record.sort) : '0',
      phone: record.phone,
      email: record.email,
    });
    setEditOpen(true);
  };

  const onSave = async (values: EditFormValues) => {
    setSaving(true);
    try {
      const payload = {
        name: values.name!,
        parentId: values.parentId ? Number(values.parentId) : 0,
        sort: values.sort ? Number(values.sort) : 0,
        phone: values.phone,
        email: values.email,
      };
      if (editing) {
        await updateDept(editing.id, payload);
        Notification.success({ message: '更新成功', description: `部门 ${editing.name} 已更新。` });
      } else {
        await createDept(payload);
        Notification.success({ message: '创建成功', description: `部门 ${values.name} 已创建。` });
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
      await deleteDept([deleteTarget.id]);
      Notification.success({ message: '删除成功', description: `部门 ${deleteTarget.name} 已删除。` });
      setDeleteTarget(null);
      fetchList();
    } catch (e) {
      Notification.error({ message: '删除失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setDeleting(false);
    }
  };

  const columns: TableColumn<DeptRow>[] = [
    {
      title: '部门名称',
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
    { title: '排序', dataIndex: 'sort', width: 70 },
    { title: '联系电话', dataIndex: 'phone', width: 140, render: (v) => (v ? String(v) : '-') },
    { title: '邮箱', dataIndex: 'email', width: 180, render: (v) => (v ? String(v) : '-') },
    { title: '状态', dataIndex: 'status', width: 84, render: (v) => <StatusTag status={v as number} /> },
    {
      title: '操作',
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::dept:update') ? (
            <Button size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::dept:create') ? (
            <Button size="small" onClick={() => openCreate({ id: record.id, name: record.name })}>
              新增子部门
            </Button>
          ) : null}
          {hasPermission('system::dept:delete') ? (
            <Button size="small" danger onClick={() => setDeleteTarget(record)}>
              删除
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  const parentOptions = [
    { key: '0', label: '根部门' },
    ...parents.map((p) => ({ key: String(p.id), label: String(p.name) })),
  ];

  return (
    <>
      <Title size="middle" color="app-orange">
        部门管理
      </Title>

      <Card>
        <div className="page-toolbar">
          <Form form={searchForm} layout="inline" onFinish={(values) => onSearch(values as unknown as SearchValues)} initialValues={{ name: '' }}>
            <div className="page-toolbar__search">
              <FormItem name="name" noStyle>
                <Input placeholder="部门名称" allowClear />
              </FormItem>
            </div>
            <div className="page-toolbar__actions">
              <Button type="primary" htmlType="submit">
                搜索
              </Button>
              {hasPermission('system::dept:create') ? (
                <Button type="primary" onClick={() => openCreate()}>
                  新增部门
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
          emptyText="还没有部门"
        />
      </Card>

      <Modal
        open={editOpen}
        title={editing ? `编辑部门 · ${editing.name}` : childParent ? `新增子部门 · ${childParent.name}` : '新增部门'}
        onClose={() => setEditOpen(false)}
        width={520}
        typewriter={false}
        footer={null}
      >
        <Form form={editForm} layout="vertical" onFinish={(values) => onSave(values as unknown as EditFormValues)} initialValues={{ parentId: '0', sort: '0' }}>
          <FormItem label="上级部门" name="parentId">
            <Select options={parentOptions} value={undefined as unknown as string} onChange={() => {}} />
          </FormItem>
          <FormItem label="部门名称" name="name" rules={[{ required: true, message: '请输入部门名称' }]}>
            <Input placeholder="如：岛屿开发部" allowClear />
          </FormItem>
          <FormItem label="显示顺序" name="sort">
            <Input placeholder="数字越小越靠前" allowClear />
          </FormItem>
          <FormItem label="联系电话" name="phone">
            <Input placeholder="13800138000" allowClear />
          </FormItem>
          <FormItem label="邮箱" name="email" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
            <Input placeholder="dev@island.com" allowClear />
          </FormItem>
          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setEditOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={saving}>
                {editing ? '保存修改' : '创建部门'}
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!deleteTarget}
        title="删除这个部门？"
        danger
        loading={deleting}
        confirmText="确认删除"
        onClose={() => setDeleteTarget(null)}
        onConfirm={onDelete}
        content={<>确定要删除部门 <strong>{deleteTarget?.name}</strong> 吗？请先确认其下没有子部门。该操作不可撤销。</>}
      />
    </>
  );
}

function toSimple(tree: DeptItem[]): SimpleItem[] {
  const out: SimpleItem[] = [];
  const walk = (nodes: DeptItem[], prefix: string) => {
    for (const n of [...nodes].sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))) {
      out.push({ id: n.id, name: prefix + n.name });
      if (n.children?.length) walk(n.children, prefix + '　');
    }
  };
  walk(tree, '');
  return out;
}
