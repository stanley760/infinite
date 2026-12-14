import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Button,
  Card,
  Divider,
  Footer,
  Form,
  FormItem,
  Input,
  Notification,
  Title,
} from 'animal-island-ui';
import CaptchaModal from '@/components/CaptchaModal';
import TenantGate from '@/components/TenantGate';
import { useIslandLoading } from '@/components/IslandLoading';
import type { CaptchaValue } from '@/components/SliderCaptcha';
import { register } from '@/api/auth';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';

interface RegisterFormValues {
  [key: string]: unknown;
  username: string;
  nickname: string;
  password: string;
  confirmPassword: string;
}

export default function Register() {
  const navigate = useNavigate();
  const { login: onLoginSuccess } = useAuth();
  const { play } = useIslandLoading();
  const [captchaOpen, setCaptchaOpen] = useState(false);
  const [formValues, setFormValues] = useState<RegisterFormValues | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // 表单校验通过后，先弹出滑块验证码再提交注册
  const onSubmit = (values: RegisterFormValues) => {
    setFormValues(values);
    setCaptchaOpen(true);
  };

  const handleCaptchaVerify = async (captcha: CaptchaValue) => {
    if (!formValues) return;
    setCaptchaOpen(false);
    setSubmitting(true);
    try {
      const resp = await register({
        username: formValues.username,
        password: formValues.password,
        nickname: formValues.nickname,
        captchaKey: captcha.captchaKey,
        captchaVerification: captcha.captchaVerification,
      });
      onLoginSuccess(resp);
      Notification.success({ message: '欢迎登岛！', description: '新岛民账号创建成功，正在进入小岛。' });
      navigate('/', { replace: true });
      void play(1600);
    } catch (e) {
      if (e instanceof ApiError) {
        Notification.error({ message: '注册失败', description: e.message });
      } else {
        Notification.error({ message: '注册失败', description: '未知错误，请稍后重试' });
      }
    } finally {
      setSubmitting(false);
      setFormValues(null);
    }
  };

  return (
    <div className="auth-scene">
      <span className="auth-scene__cloud auth-scene__cloud--1" />
      <span className="auth-scene__cloud auth-scene__cloud--2" />
      <span className="auth-scene__cloud auth-scene__cloud--3" />

      <div className="auth-panel">
        <Title size="large" color="app-yellow">
          注册新岛民
        </Title>
        <div style={{ height: 6 }} />
        <Card>
          <div className="auth-card-body auth-card-body--register">
            {/* 注册始终发生在已识别的企业下：未识别时先输入企业代码，企业关闭注册时不展示表单 */}
            <TenantGate verb="注册到" requireRegister>
              <Form layout="vertical" onFinish={(values) => onSubmit(values as unknown as RegisterFormValues)}>
                <FormItem
                  label="用户名"
                  name="username"
                  rules={[
                    { required: true, message: '请输入用户名' },
                    { min: 4, max: 30, message: '账号长度为 4-30 位' },
                  ]}
                >
                  <Input placeholder="4-30 位，登录时使用" allowClear size="large" />
                </FormItem>
                <FormItem label="昵称" name="nickname" rules={[{ required: true, message: '请输入昵称' }]}>
                  <Input placeholder="岛上大家怎么称呼你？" allowClear size="large" />
                </FormItem>
                <FormItem
                  label="密码"
                  name="password"
                  rules={[
                    { required: true, message: '请输入密码' },
                    { min: 6, message: '密码至少 6 位' },
                  ]}
                >
                  <Input type="password" placeholder="至少 6 位" size="large" />
                </FormItem>
                <FormItem
                  label="确认密码"
                  name="confirmPassword"
                  dependencies={['password']}
                  rules={[
                    { required: true, message: '请再次输入密码' },
                    ({ getFieldValue }) => ({
                      validator: (_, value) => {
                        if (!value || getFieldValue('password') === value) return Promise.resolve();
                        return Promise.reject(new Error('两次输入的密码不一致'));
                      },
                    }),
                  ]}
                >
                  <Input type="password" placeholder="再输入一次密码" size="large" />
                </FormItem>
                <FormItem>
                  <Button type="primary" htmlType="submit" block size="large" loading={submitting}>
                    成为岛民
                  </Button>
                </FormItem>
              </Form>
            </TenantGate>

            <div className="auth-card-footer">
              <Divider type="dashed-brown" />
              <div className="auth-form-footer">
                <span>已经是岛民了？</span>
                <Link to="/login" style={{ color: 'var(--animal-primary-color, #19c8b9)', fontWeight: 700 }}>
                  返回登录
                </Link>
              </div>
            </div>
          </div>
        </Card>
      </div>

      {/* 滑块验证码弹窗：点击“成为岛民”后才弹出，不直接显示在页面上 */}
      <CaptchaModal
        open={captchaOpen}
        scene="register"
        onVerify={(captcha) => void handleCaptchaVerify(captcha)}
        onClose={() => {
          setCaptchaOpen(false);
          setFormValues(null);
        }}
      />

      <div style={{ position: 'absolute', bottom: 0, left: 0, right: 0, zIndex: 0 }}>
        <Footer type="sea" />
      </div>
    </div>
  );
}
