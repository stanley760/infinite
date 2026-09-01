import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  Card,
  Form,
  FormItem,
  Input,
  Modal,
  Notification,
  Pagination,
  Radio,
  Table,
  Title,
  type TableColumn,
} from 'animal-island-ui';
import StatusTag from '@/components/StatusTag';
import ConfirmModal from '@/components/ConfirmModal';
import { formatDateTime } from '@/utils/format';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import { createPost, deletePost, queryPostPage, updatePost } from '@/api/system';
import type { PostItem } from '@/types/api';

interface SearchValues {
  [key: string]: unknown;
  name: string;
  code: string;
}

interface EditFormValues {
  [key: string]: unknown;
  code?: string;
  name?: string;
  sort?: string;
  status?: number;
  remark?: string;
}

const PAGE_SIZE = 10;

export default function PostPage() {
  const { hasPermission } = useAuth();
  const [searchForm] = Form.useForm<SearchValues>();
  const [editForm] = Form.useForm<EditFormValues>();

  const [rows, setRows] = useState<PostItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState<{ name?: string; code?: string }>({});

  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<PostItem | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<PostItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const fetchPage = useCallback(
    async (p: number, query = search) => {
      setLoading(true);
      try {
        const result = await queryPostPage({ page: p, size: PAGE_SIZE, ...query });
        setRows(result.records ?? []);
        setTotal(result.totalRow ?? 0);
        setPage(p);
      } catch (e) {
        Notification.error({ message: '岗位列表加载失败', description: e instanceof ApiError ? e.message : '未知错误' });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    fetchPage(1);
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

  const openEdit = (record: PostItem) => {
    setEditing(record);
    editForm.setFieldsValue({
      code: record.code,
      name: record.name,
      sort: record.sort != null ? String(record.sort) : '0',
      status: record.status,
      remark: record.remark,
    });
    setEditOpen(true);
  };

  const onSave = async (values: EditFormValues) => {
    setSaving(true);
    try {
      const payload = {
        code: values.code!,
        name: values.name!,
        sort: values.sort ? Number(values.sort) : 0,
        status: values.status ?? 1,
        remark: values.remark,
      };
      if (editing) {
        await updatePost(editing.id, payload);
        Notification.success({ message: '更新成功', description: `岗位 ${editing.name} 已更新。` });
      } else {
        await createPost(payload);
        Notification.success({ message: '创建成功', description: `岗位 ${values.name} 已创建。` });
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
      await deletePost(deleteTarget.id);
      Notification.success({ message: '删除成功', description: `岗位 ${deleteTarget.name} 已删除。` });
      setDeleteTarget(null);
      fetchPage(page);
    } catch (e) {
      Notification.error({ message: '删除失败', description: e instanceof ApiError ? e.message : '未知错误' });
    } finally {
      setDeleting(false);
    }
  };

  const columns: TableColumn<PostItem>[] = [
    { title: 'ID', dataIndex: 'id', width: 64 },
    { title: '岗位编码', dataIndex: 'code', width: 130 },
    { title: '岗位名称', dataIndex: 'name', width: 130 },
    { title: '排序', dataIndex: 'sort', width: 70 },
    { title: '状态', dataIndex: 'status', width: 84, render: (v) => <StatusTag status={v as number} /> },
    { title: '备注', dataIndex: 'remark', width: 180, render: (v) => (v ? String(v) : '-') },
    { title: '创建时间', dataIndex: 'createTime', width: 140, render: (v) => formatDateTime(v as string) },
    {
      title: '操作',
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::post:update') ? (
            <Button size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::post:delete') ? (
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
      <Title size="middle" color="app-green">
        岗位管理
      </Title>

      <Card>
        <div className="page-toolbar">
          <Form form={searchForm} layout="inline" onFinish={(values) => onSearch(values as unknown as SearchValues)} initialValues={{ name: '', code: '' }}>
            <div className="page-toolbar__search">
              <FormItem name="name" noStyle>
                <Input placeholder="岗位名称" allowClear />
              </FormItem>
              <FormItem name="code" noStyle>
                <Input placeholder="岗位编码" allowClear />
              </FormItem>
            </div>
            <div className="page-toolbar__actions">
              <Button type="primary" htmlType="submit">
                搜索
              </Button>
              <Button onClick={onReset} type="primary" ghost>重置</Button>
              {hasPermission('system::post:create') ? (
                <Button type="primary" onClick={openCreate}>
                  新增岗位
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
          emptyText="还没有岗位"
          scroll={{ x: 900 }}
        />
        <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 12 }}>
          <Pagination total={total} current={page} pageSize={PAGE_SIZE} showTotal onChange={(p) => fetchPage(p)} />
        </div>
      </Card>

      <Modal
        open={editOpen}
        title={editing ? `编辑岗位 · ${editing.name}` : '新增岗位'}
        onClose={() => setEditOpen(false)}
        width={520}
        typewriter={false}
        footer={null}
      >
        <Form form={editForm} layout="vertical" onFinish={(values) => onSave(values as unknown as EditFormValues)} initialValues={{ status: 1, sort: '0' }}>
          <FormItem label="岗位编码" name="code" rules={[{ required: true, message: '请输入岗位编码' }]}>
            <Input placeholder="如：island_dev" allowClear />
          </FormItem>
          <FormItem label="岗位名称" name="name" rules={[{ required: true, message: '请输入岗位名称' }]}>
            <Input placeholder="如：岛屿开发工程师" allowClear />
          </FormItem>
          <FormItem label="显示顺序" name="sort">
            <Input placeholder="数字越小越靠前" allowClear />
          </FormItem>
          <FormItem label="状态" name="status">
            <Radio options={[{ label: '启用', value: 1 }, { label: '禁用', value: 0 }]} />
          </FormItem>
          <FormItem label="备注" name="remark">
            <Input placeholder="备注（可选）" allowClear />
          </FormItem>
          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setEditOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={saving}>
                {editing ? '保存修改' : '创建岗位'}
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!deleteTarget}
        title="删除这个岗位？"
        danger
        loading={deleting}
        confirmText="确认删除"
        onClose={() => setDeleteTarget(null)}
        onConfirm={onDelete}
        content={<>确定要删除岗位 <strong>{deleteTarget?.name}</strong> 吗？该操作不可撤销。</>}
      />
    </>
  );
}
