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
  Table,
  Tag,
  Title,
  type TableColumn,
} from 'animal-island-ui';
import ConfirmModal from '@/components/ConfirmModal';
import StatusTag from '@/components/StatusTag';
import { formatDateTime } from '@/utils/format';
import { ApiError } from '@/api/request';
import { queryMenuList } from '@/api/system';
import {
  createTenant,
  deletePackage,
  deleteTenant,
  queryPackageList,
  queryTenantPage,
  savePackage,
  updateTenant,
  updateTenantStatus,
} from '@/api/tenant';
import { useAuth } from '@/store/auth';
import type { MenuItem, TenantItem, TenantPackageItem } from '@/types/api';

interface SearchValues {
  [key: string]: unknown;
  name: string;
  code: string;
}

interface TenantFormValues {
  [key: string]: unknown;
  code?: string;
  name?: string;
  contactName?: string;
  contactMobile?: string;
  packageId?: number;
  expireTime?: string;
  accountCount?: string;
  registerType?: number;
  adminUsername?: string;
  adminPassword?: string;
  adminNickname?: string;
}

interface PackageFormValues {
  [key: string]: unknown;
  name?: string;
  remark?: string;
}

const PAGE_SIZE = 10;

/** 新建租户的默认过期时间：一年后 */
function defaultExpireDate(): string {
  return new Date(Date.now() + 365 * 24 * 3600 * 1000).toISOString().slice(0, 10);
}

function errMsg(e: unknown, fallback: string): string {
  return e instanceof ApiError ? e.message : fallback;
}

/**
 * 租户管理（权限由后端的权限标识控制）
 *
 * 创建租户时后端会在新租户下同时创建一个管理员账号；更换套餐后后端会收回该租户超出新套餐的菜单。
 * 套餐决定租户的角色最多可以分配哪些菜单。
 */
export default function TenantPage() {
  const { hasPermission } = useAuth();
  const [searchForm] = Form.useForm<SearchValues>();
  const [tenantForm] = Form.useForm<TenantFormValues>();
  const [packageForm] = Form.useForm<PackageFormValues>();

  const [rows, setRows] = useState<TenantItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState<{ name?: string; code?: string }>({});

  const [packages, setPackages] = useState<TenantPackageItem[]>([]);
  const [menus, setMenus] = useState<MenuItem[]>([]);

  // 租户新增 / 编辑
  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<TenantItem | null>(null);
  const [saving, setSaving] = useState(false);

  // 停用 / 启用、删除
  const [statusTarget, setStatusTarget] = useState<TenantItem | null>(null);
  const [statusSaving, setStatusSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<TenantItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  // 套餐编辑
  const [packageOpen, setPackageOpen] = useState(false);
  const [editingPackage, setEditingPackage] = useState<TenantPackageItem | null>(null);
  const [packageMenuIds, setPackageMenuIds] = useState<number[]>([]);
  const [packageSaving, setPackageSaving] = useState(false);
  const [packageDeleteTarget, setPackageDeleteTarget] = useState<TenantPackageItem | null>(null);

  const fetchPackages = useCallback(async () => {
    try {
      setPackages(await queryPackageList());
    } catch (e) {
      Notification.error({ message: '套餐列表加载失败', description: errMsg(e, '未知错误') });
    }
  }, []);

  const fetchPage = useCallback(
    async (p: number, query = search) => {
      setLoading(true);
      try {
        const result = await queryTenantPage({ page: p, size: PAGE_SIZE, ...query });
        setRows(result.records ?? []);
        setTotal(result.totalRow ?? 0);
        setPage(p);
      } catch (e) {
        Notification.error({ message: '租户列表加载失败', description: errMsg(e, '未知错误') });
      } finally {
        setLoading(false);
      }
    },
    [search],
  );

  useEffect(() => {
    void fetchPage(1);
    void fetchPackages();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onSearch = (values: SearchValues) => {
    const next = { name: values.name || undefined, code: values.code || undefined };
    setSearch(next);
    void fetchPage(1, next);
  };

  const onReset = () => {
    searchForm.resetFields();
    const next = {};
    setSearch(next);
    void fetchPage(1, next);
  };

  const openCreate = () => {
    setEditing(null);
    tenantForm.resetFields();
    tenantForm.setFieldsValue({
      registerType: 1,
      expireTime: defaultExpireDate(),
      accountCount: '50',
      packageId: packages[0]?.id,
    });
    setEditOpen(true);
  };

  const openEdit = (record: TenantItem) => {
    setEditing(record);
    tenantForm.resetFields();
    tenantForm.setFieldsValue({
      name: record.name,
      contactName: record.contactName,
      contactMobile: record.contactMobile,
      packageId: record.packageId,
      expireTime: record.expireTime,
      accountCount: String(record.accountCount),
      registerType: record.registerType,
    });
    setEditOpen(true);
  };

  const onSave = async (values: TenantFormValues) => {
    setSaving(true);
    try {
      const base = {
        name: values.name!,
        contactName: values.contactName!,
        contactMobile: values.contactMobile,
        packageId: values.packageId!,
        expireTime: values.expireTime,
        accountCount: Number(values.accountCount),
        registerType: values.registerType ?? 1,
      };
      if (editing) {
        await updateTenant({ ...base, id: editing.id });
        Notification.success({ message: '更新成功', description: `租户 ${editing.name} 已更新。` });
      } else {
        await createTenant({
          ...base,
          code: values.code!,
          adminUsername: values.adminUsername!,
          adminPassword: values.adminPassword!,
          adminNickname: values.adminNickname,
        });
        Notification.success({
          message: '创建成功',
          description: `租户 ${values.name} 已创建，管理员账号 ${values.adminUsername} 可以用企业代码 ${values.code} 登录。`,
        });
      }
      setEditOpen(false);
      void fetchPage(page);
    } catch (e) {
      Notification.error({ message: '保存失败', description: errMsg(e, '未知错误') });
    } finally {
      setSaving(false);
    }
  };

  const onToggleStatus = async () => {
    if (!statusTarget) return;
    setStatusSaving(true);
    try {
      const next = statusTarget.status === 1 ? 0 : 1;
      await updateTenantStatus(statusTarget.id, next);
      Notification.success({
        message: next === 1 ? '已启用' : '已停用',
        description: `租户 ${statusTarget.name} 已${next === 1 ? '启用' : '停用'}。`,
      });
      setStatusTarget(null);
      void fetchPage(page);
    } catch (e) {
      Notification.error({ message: '操作失败', description: errMsg(e, '未知错误') });
    } finally {
      setStatusSaving(false);
    }
  };

  const onDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await deleteTenant(deleteTarget.id);
      Notification.success({ message: '删除成功', description: `租户 ${deleteTarget.name} 已删除。` });
      setDeleteTarget(null);
      void fetchPage(page);
    } catch (e) {
      Notification.error({ message: '删除失败', description: errMsg(e, '未知错误') });
    } finally {
      setDeleting(false);
    }
  };

  // ============ 套餐 ============

  const openPackage = (pkg?: TenantPackageItem) => {
    setEditingPackage(pkg ?? null);
    packageForm.resetFields();
    packageForm.setFieldsValue({ name: pkg?.name, remark: pkg?.remark });
    setPackageMenuIds(pkg?.menuIds ?? []);
    if (menus.length === 0) {
      queryMenuList()
        .then(setMenus)
        .catch(() => Notification.error({ message: '菜单列表加载失败' }));
    }
    setPackageOpen(true);
  };

  const onSavePackage = async (values: PackageFormValues) => {
    if (packageMenuIds.length === 0) {
      Notification.error({ message: '保存失败', description: '请至少为套餐选择一个菜单。' });
      return;
    }
    setPackageSaving(true);
    try {
      await savePackage({
        id: editingPackage?.id,
        name: values.name!,
        remark: values.remark,
        menuIds: packageMenuIds,
      });
      Notification.success({ message: '保存成功', description: `套餐 ${values.name} 已保存。` });
      setPackageOpen(false);
      void fetchPackages();
    } catch (e) {
      Notification.error({ message: '保存失败', description: errMsg(e, '未知错误') });
    } finally {
      setPackageSaving(false);
    }
  };

  const onDeletePackage = async () => {
    if (!packageDeleteTarget) return;
    try {
      await deletePackage(packageDeleteTarget.id);
      Notification.success({ message: '删除成功', description: `套餐 ${packageDeleteTarget.name} 已删除。` });
      setPackageDeleteTarget(null);
      void fetchPackages();
    } catch (e) {
      Notification.error({ message: '删除失败', description: errMsg(e, '未知错误') });
    }
  };

  const packageName = (id: number) => (id === 0 ? '系统内置（全部菜单）' : packages.find((p) => p.id === id)?.name ?? `套餐 ${id}`);

  const columns: TableColumn<TenantItem>[] = [
    { title: 'ID', dataIndex: 'id', width: 64 },
    { title: '企业代码', dataIndex: 'code', width: 130 },
    {
      title: '租户名称',
      dataIndex: 'name',
      width: 180,
      render: (v, record) => (
        <>
          {String(v)}
          {record.systemTenant ? (
            <Tag color="app-yellow" variant="soft" style={{ marginLeft: 8 }}>
              系统内置
            </Tag>
          ) : null}
        </>
      ),
    },
    { title: '套餐', dataIndex: 'packageId', width: 150, render: (v) => packageName(Number(v)) },
    { title: '状态', dataIndex: 'status', width: 84, render: (v) => <StatusTag status={v as number} /> },
    { title: '过期时间', dataIndex: 'expireTime', width: 120 },
    {
      title: '注册',
      dataIndex: 'registerType',
      width: 84,
      render: (v) => (Number(v) === 0 ? '开放' : '关闭'),
    },
    { title: '创建时间', dataIndex: 'createTime', width: 140, render: (v) => formatDateTime(v as string) },
    {
      title: '操作',
      width: 200,
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::tenant:update') ? (
            <Button size="small" onClick={() => openEdit(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::tenant:update') && !record.systemTenant ? (
            <Button size="small" onClick={() => setStatusTarget(record)}>
              {record.status === 1 ? '停用' : '启用'}
            </Button>
          ) : null}
          {hasPermission('system::tenant:delete') && !record.systemTenant ? (
            <Button size="small" danger onClick={() => setDeleteTarget(record)}>
              删除
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  const packageColumns: TableColumn<TenantPackageItem>[] = [
    { title: 'ID', dataIndex: 'id', width: 64 },
    { title: '套餐名称', dataIndex: 'name', width: 180 },
    {
      title: '菜单数量',
      dataIndex: 'menuIds',
      width: 100,
      render: (v) => String((v as number[])?.length ?? 0),
    },
    { title: '备注', dataIndex: 'remark', render: (v) => (v ? String(v) : '-') },
    {
      title: '操作',
      width: 160,
      render: (_, record) => (
        <div className="table-actions">
          {hasPermission('system::package:update') ? (
            <Button size="small" onClick={() => openPackage(record)}>
              编辑
            </Button>
          ) : null}
          {hasPermission('system::package:delete') ? (
            <Button size="small" danger onClick={() => setPackageDeleteTarget(record)}>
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
        租户管理
      </Title>

      <Card>
        <div className="page-toolbar">
          <Form form={searchForm} layout="inline" onFinish={(values) => onSearch(values as unknown as SearchValues)} initialValues={{ name: '', code: '' }}>
            <div className="page-toolbar__search">
              <FormItem name="name" noStyle>
                <Input placeholder="租户名称" allowClear />
              </FormItem>
              <FormItem name="code" noStyle>
                <Input placeholder="企业代码" allowClear />
              </FormItem>
            </div>
            <div className="page-toolbar__actions">
              <Button type="primary" htmlType="submit">
                搜索
              </Button>
              <Button onClick={onReset} type="primary" ghost>
                重置
              </Button>
              {hasPermission('system::tenant:create') ? (
                <Button type="primary" onClick={openCreate}>
                  新增租户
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
          emptyText="还没有租户"
          scroll={{ x: 1100 }}
        />
        <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 12 }}>
          <Pagination total={total} current={page} pageSize={PAGE_SIZE} showTotal onChange={(p) => void fetchPage(p)} />
        </div>
      </Card>

      {/* 租户新增 / 编辑 */}
      <Modal
        open={editOpen}
        title={editing ? `编辑租户 · ${editing.name}` : '新增租户'}
        onClose={() => setEditOpen(false)}
        width={560}
        typewriter={false}
        footer={null}
      >
        <Form form={tenantForm} layout="vertical" onFinish={(values) => onSave(values as unknown as TenantFormValues)}>
          {editing ? null : (
            <FormItem
              label="企业代码"
              name="code"
              rules={[
                { required: true, message: '请输入企业代码' },
                { pattern: /^[a-z0-9][a-z0-9-]{0,30}[a-z0-9]$/, message: '须为 2-32 位小写字母、数字或中划线' },
              ]}
            >
              <Input placeholder="如：acme（登录页用它识别租户，创建后不可修改）" allowClear />
            </FormItem>
          )}
          <FormItem label="租户名称" name="name" rules={[{ required: true, message: '请输入租户名称' }, { max: 30, message: '最多 30 个字符' }]}>
            <Input placeholder="如：Acme 公司" allowClear />
          </FormItem>
          <FormItem label="联系人" name="contactName" rules={[{ required: true, message: '请输入联系人' }, { max: 30, message: '最多 30 个字符' }]}>
            <Input placeholder="联系人姓名" allowClear />
          </FormItem>
          <FormItem label="联系手机" name="contactMobile" rules={[{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
            <Input placeholder="可选" allowClear />
          </FormItem>
          <FormItem label="套餐" name="packageId" rules={[{ required: true, message: '请选择套餐' }]}>
            <Radio options={packages.map((p) => ({ label: p.name, value: p.id }))} />
            <p className="tenant-form__hint">套餐决定该租户的角色最多可以分配哪些菜单</p>
          </FormItem>
          <FormItem
            label="过期时间"
            name="expireTime"
            rules={[{ required: true, message: '请输入过期时间' }, { pattern: /^\d{4}-\d{2}-\d{2}$/, message: '格式为 YYYY-MM-DD' }]}
          >
            <Input placeholder="如：2030-12-31" allowClear />
          </FormItem>
          <FormItem label="账号数量上限" name="accountCount" rules={[{ required: true, message: '请输入账号数量上限' }, { pattern: /^[1-9]\d*$/, message: '请输入正整数' }]}>
            <Input placeholder="如：50" allowClear />
          </FormItem>
          <FormItem label="注册策略" name="registerType" rules={[{ required: true }]}>
            <Radio options={[{ label: '开放注册', value: 0 }, { label: '关闭注册', value: 1 }]} />
          </FormItem>

          {editing ? null : (
            <>
              <FormItem
                label="租户管理员账号"
                name="adminUsername"
                rules={[{ required: true, message: '请输入管理员账号' }, { min: 4, max: 30, message: '长度为 4-30 个字符' }]}
              >
                <Input placeholder="4-30 位；创建租户时同时创建该管理员，拥有套餐内全部菜单" allowClear />
              </FormItem>
              <FormItem label="租户管理员密码" name="adminPassword" rules={[{ required: true, message: '请输入管理员密码' }, { min: 6, max: 30, message: '长度为 6-30 个字符' }]}>
                <Input type="password" placeholder="至少 6 位" />
              </FormItem>
              <FormItem label="管理员昵称" name="adminNickname" rules={[{ max: 30, message: '最多 30 个字符' }]}>
                <Input placeholder="可选，默认与管理员账号相同" allowClear />
              </FormItem>
            </>
          )}

          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setEditOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={saving}>
                {editing ? '保存修改' : '创建租户'}
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!statusTarget}
        title={statusTarget?.status === 1 ? '停用这个租户？' : '启用这个租户'}
        danger={statusTarget?.status === 1}
        loading={statusSaving}
        confirmText="确认"
        onClose={() => setStatusTarget(null)}
        onConfirm={() => void onToggleStatus()}
        content={
          statusTarget?.status === 1 ? (
            <>
              停用后 <strong>{statusTarget?.name}</strong> 的所有用户都无法登录和访问，直至重新启用。
            </>
          ) : (
            <>
              启用后 <strong>{statusTarget?.name}</strong> 的用户可以重新登录。
            </>
          )
        }
      />

      <ConfirmModal
        open={!!deleteTarget}
        title="删除这个租户？"
        danger
        loading={deleting}
        confirmText="确认删除"
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => void onDelete()}
        content={<>确定要删除租户 <strong>{deleteTarget?.name}</strong> 吗？该租户的用户将无法再登录。</>}
      />

      {/* 套餐 */}
      {hasPermission('system::package:query') ? (
        <Card title="租户套餐">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <span style={{ color: 'var(--animal-text-color-secondary)' }}>套餐决定租户的角色最多可以分配哪些菜单</span>
            {hasPermission('system::package:create') ? (
              <Button type="primary" onClick={() => openPackage()}>
                新增套餐
              </Button>
            ) : null}
          </div>
          <Table columns={packageColumns as unknown as TableColumn[]}
            dataSource={packages as unknown as Record<string, unknown>[]}
            rowKey="id"
            emptyText="还没有套餐"
          />
        </Card>
      ) : null}

      <Modal
        open={packageOpen}
        title={editingPackage ? `编辑套餐 · ${editingPackage.name}` : '新增套餐'}
        onClose={() => setPackageOpen(false)}
        width={480}
        typewriter={false}
        footer={null}
      >
        <Form form={packageForm} layout="vertical" onFinish={(values) => onSavePackage(values as unknown as PackageFormValues)}>
          <FormItem label="套餐名称" name="name" rules={[{ required: true, message: '请输入套餐名称' }, { max: 30, message: '最多 30 个字符' }]}>
            <Input placeholder="如：标准版" allowClear />
          </FormItem>
          <FormItem label="备注" name="remark">
            <Input placeholder="可选" allowClear />
          </FormItem>
          <FormItem label="包含的菜单" required>
            {menus.length > 0 ? (
              <Checkbox
                // 按钮型菜单（type = 2）承载接口权限，必须可以勾选；名称前加缩进以示层级
                options={menus.map((m) => ({
                  label: m.type === 2 ? `　└ ${m.name}` : m.name,
                  value: m.id,
                }))}
                value={packageMenuIds}
                onChange={(v) => setPackageMenuIds((v as number[]) ?? [])}
                direction="vertical"
              />
            ) : (
              <p style={{ margin: 0 }}>菜单加载中…</p>
            )}
          </FormItem>
          <FormItem>
            <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end' }}>
              <Button onClick={() => setPackageOpen(false)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={packageSaving}>
                保存套餐
              </Button>
            </div>
          </FormItem>
        </Form>
      </Modal>

      <ConfirmModal
        open={!!packageDeleteTarget}
        title="删除这个套餐？"
        danger
        confirmText="确认删除"
        onClose={() => setPackageDeleteTarget(null)}
        onConfirm={() => void onDeletePackage()}
        content={<>确定要删除套餐 <strong>{packageDeleteTarget?.name}</strong> 吗？仍有租户在使用时无法删除。</>}
      />
    </>
  );
}
