import { useState } from 'react';
import {
  Button,
  Card,
  Divider,
  Form,
  FormItem,
  Icon,
  Input,
  Notification,
  Tag,
  Title,
} from 'animal-island-ui';
import { useAuth } from '@/store/auth';
import { changePassword } from '@/api/system';
import { ApiError } from '@/api/request';

interface PasswordFormValues {
  [key: string]: unknown;
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export default function Profile() {
  const { permissionInfo } = useAuth();
  const [form] = Form.useForm<PasswordFormValues>();
  const [submitting, setSubmitting] = useState(false);

  const user = permissionInfo?.user;
  const roles = permissionInfo?.roles ?? [];
  const permissions = permissionInfo?.permissions ?? [];

  const infoItems: Array<{ label: string; value: string }> = [
    { label: '用户名', value: user?.username ?? '-' },
    { label: '昵称', value: user?.nickname ?? '-' },
    { label: '邮箱', value: user?.email ?? '-' },
    { label: '用户ID', value: user?.id != null ? String(user.id) : '-' },
  ];

  const onSubmit = async (values: PasswordFormValues) => {
    if (!user?.id) return;
    setSubmitting(true);
    try {
      await changePassword(user.id, {
        oldPassword: values.oldPassword,
        newPassword: values.newPassword,
      });
      Notification.success({ message: '密码修改成功', description: '下次登录请使用新密码。' });
      form.resetFields();
    } catch (e) {
      Notification.error({
        message: '密码修改失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <Title size="middle" color="app-teal">
        岛民档案
      </Title>
      <Card>
        <div style={{ display: 'flex', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
          <div
            style={{
              width: 72,
              height: 72,
              borderRadius: '999px',
              background: 'var(--animal-primary-bg-color, #e6f9f6)',
              border: '2px solid var(--animal-primary-color, #19c8b9)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Icon name="icon-camera" size={38} />
          </div>
          <div>
            <div style={{ fontSize: 20, fontWeight: 900 }}>{user?.nickname ?? '岛民'}</div>
            <div style={{ fontSize: 13, color: 'var(--animal-text-color-secondary, #a38b6a)' }}>
              @{user?.username ?? '-'}
            </div>
          </div>
        </div>
        <Divider type="wave-yellow" />
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 12 }}>
          {infoItems.map((item) => (
            <div key={item.label}>
              <div style={{ fontSize: 12, color: 'var(--animal-text-color-secondary, #a38b6a)' }}>{item.label}</div>
              <div style={{ fontSize: 15, fontWeight: 700 }}>{item.value}</div>
            </div>
          ))}
        </div>
        <Divider type="dashed-brown" />
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: permissions.length ? 10 : 0 }}>
          {roles.length > 0 ? (
            roles.map((role) => (
              <Tag key={role} color="app-teal" variant="soft">
                {role}
              </Tag>
            ))
          ) : (
            <Tag>暂无角色</Tag>
          )}
        </div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {permissions.slice(0, 18).map((perm) => (
            <Tag key={perm} variant="outlined" color="default">
              {perm}
            </Tag>
          ))}
          {permissions.length > 18 ? <Tag>+{permissions.length - 18} 项</Tag> : null}
        </div>
      </Card>

      <Title size="middle" color="app-yellow">
        修改密码
      </Title>
      <Card>
        <Form
          form={form}
          layout="vertical"
          onFinish={(values) => onSubmit(values as unknown as PasswordFormValues)}
          style={{ maxWidth: 420 }}
        >
          <FormItem label="旧密码" name="oldPassword" rules={[{ required: true, message: '请输入旧密码' }]}>
            <Input type="password" placeholder="请输入旧密码" size="large" />
          </FormItem>
          <FormItem
            label="新密码"
            name="newPassword"
            rules={[{ required: true, message: '请输入新密码' }, { min: 6, message: '密码至少 6 位' }]}
          >
            <Input type="password" placeholder="至少 6 位" size="large" />
          </FormItem>
          <FormItem
            label="确认新密码"
            name="confirmPassword"
            dependencies={['newPassword']}
            rules={[
              { required: true, message: '请再次输入新密码' },
              ({ getFieldValue }) => ({
                validator: (_, value) => {
                  if (!value || getFieldValue('newPassword') === value) return Promise.resolve();
                  return Promise.reject(new Error('两次输入的密码不一致'));
                },
              }),
            ]}
          >
            <Input type="password" placeholder="再输入一次新密码" size="large" />
          </FormItem>
          <FormItem>
            <Button type="primary" htmlType="submit" loading={submitting}>
              确认修改
            </Button>
          </FormItem>
        </Form>
      </Card>
    </>
  );
}
