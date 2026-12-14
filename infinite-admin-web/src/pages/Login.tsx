import { useEffect, useState } from 'react';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import {
  Button,
  Card,
  Carousel,
  Divider,
  Footer,
  Form,
  FormItem,
  Icon,
  Input,
  Notification,
  Title,
  Tooltip,
  Typewriter,
} from 'animal-island-ui';
import githubIcon from '@/assets/icons/github.svg';
import googleIcon from '@/assets/icons/google.svg';
import dingtalkIcon from '@/assets/icons/dingtalk.svg';
import larkIcon from '@/assets/icons/lark.svg';
import { useIslandLoading } from '@/components/IslandLoading';
import CaptchaModal from '@/components/CaptchaModal';
import TenantGate from '@/components/TenantGate';
import type { CaptchaValue } from '@/components/SliderCaptcha';
import { login, smsLogin, socialAuthUrl } from '@/api/auth';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import type { AuthLoginResp, SocialType } from '@/types/api';
import { SOCIAL_TYPE } from '@/types/api';

interface LoginFormValues {
  [key: string]: unknown;
  /** 密码登录时为用户名；短信登录时为手机号 */
  account: string;
  password: string;
  code: string;
}

/** 点击后等待滑块验证码的动作：密码登录 / 发送短信验证码 */
type PendingAction = { type: 'password' } | { type: 'send-sms' } | null;

/** 小岛过场动画展示时长（之后光圈收合） */
const ISLAND_SHOW_MS = 1600;

/**
 * 登录页支持的三方登录平台（type 与后端 SocialTypeEnum 对齐：
 * GITHUB=10 / GOOGLE=20 / DINGTALK=30 / LARK=40）
 */
const SOCIAL_PROVIDERS: { type: SocialType; label: string; icon: string }[] = [
  { type: SOCIAL_TYPE.GITHUB, label: 'GitHub', icon: githubIcon },
  { type: SOCIAL_TYPE.GOOGLE, label: 'Google', icon: googleIcon },
  { type: SOCIAL_TYPE.DINGTALK, label: '钉钉', icon: dingtalkIcon },
  { type: SOCIAL_TYPE.LARK, label: '飞书', icon: larkIcon },
];

/** 左侧轮播图：小岛风景三连拍（文案与 animal-island-ui Carousel 文档示例同款） */
const ISLAND_SLIDES = [
  {
    title: '花园漫步',
    description: '在盛开的花丛间寻找今天的小惊喜。',
    image:
      'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=animal%20crossing%20flower%20garden%20tulips%20roses%20colorful%20hybrid%20flowers%20nintendo&image_size=landscape_16_9',
  },
  {
    title: '落日长滩',
    description: '阳光沙滩长椅人们都在享受假期的惬意',
    image:
      'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=animal%20crossing%20beach%20sunset%20palm%20trees%20coconut%20nintendo%20cute&image_size=landscape_16_9',
  },
  {
    title: '温暖小屋',
    description: '回到自己的房间，慢慢布置喜欢的家具。',
    image:
      'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=Animal%20Crossing%20style%20illustration%2C%20cozy%20wooden%20cottage%20interior%20with%20warm%20lamp%20light%2C%20green%20plants%20and%20soft%20furniture%2C%20soft%20pastel%20colors%2C%20cozy%20game%20art&image_size=landscape_4_3',
  },
];

export default function Login() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login: onLoginSuccess } = useAuth();
  const { play } = useIslandLoading();
  const [form] = Form.useForm();

  // false = 用户名 + 密码（账号登录）；true = 手机号 + 短信验证码（短信登录）
  const [smsMode, setSmsMode] = useState(false);
  const [captchaOpen, setCaptchaOpen] = useState(false);
  const [pending, setPending] = useState<PendingAction>(null);
  const [submitting, setSubmitting] = useState(false);
  const [smsCountdown, setSmsCountdown] = useState(0);
  // 正在获取授权链接的三方平台（按钮转圈，跳转后整页离开）
  const [socialLoading, setSocialLoading] = useState<SocialType | null>(null);

  const from = (location.state as { from?: string } | null)?.from ?? '/';

  // 短信验证码倒计时（每秒一步，卸载自动清理）
  useEffect(() => {
    if (smsCountdown <= 0) return;
    const timer = setTimeout(() => setSmsCountdown((c) => c - 1), 1000);
    return () => clearTimeout(timer);
  }, [smsCountdown]);

  const handleLoginSuccess = (resp: AuthLoginResp) => {
    onLoginSuccess(resp);
    Notification.success({ message: '登岛成功！', description: '欢迎来到 Infinite，开始愉快的管理之旅吧。' });
    // 立即切路由（守卫/深链跳转）；小岛过场由根级 Provider 播放，
    // 动画跨越路由切换覆盖在后台页面之上，光圈收合时"揭示"新页面
    navigate(from, { replace: true });
    void play(ISLAND_SHOW_MS);
  };

  const handleApiError = (e: unknown) => {
    if (e instanceof ApiError) {
      Notification.error({ message: '登录失败', description: e.message });
    } else {
      Notification.error({ message: '登录失败', description: '未知错误，请稍后重试' });
    }
  };

  const sendSmsCode = () => {
    setSmsCountdown(60);
    Notification.info({
      message: '验证码已发送',
      description: '演示环境验证码为 1234；接入真实短信通道后以手机短信为准。',
    });
  };

  /**
   * 三方登录：先向后端要授权链接（GET /social-auth-url，含 state 防 CSRF），
   * 拿到后整页跳转。用户在平台侧完成授权后带 code + state 回跳
   * /social-login/:type，由 SocialLoginCallback 页换取本系统登录态。
   */
  const handleSocialLogin = async (type: SocialType) => {
    setSocialLoading(type);
    try {
      const url = await socialAuthUrl(type);
      if (!url) {
        throw new ApiError(-2, '授权链接为空，请稍后重试');
      }
      window.location.href = url;
    } catch (e) {
      if (e instanceof ApiError) {
        Notification.error({ message: '三方登录失败', description: e.message });
      } else {
        Notification.error({ message: '三方登录失败', description: '未知错误，请稍后重试' });
      }
      setSocialLoading(null);
    }
  };

  /** 切换登录方式：账号字段在用户名 / 手机号之间切换，清空已输入内容与校验状态 */
  const toggleMode = () => {
    setSmsMode((v) => !v);
    form.resetFields(['account']);
  };

  /** 获取验证码：先校验手机号，再弹出滑块验证码，拖动成功后发送短信 */
  const handleGetSmsCode = async () => {
    try {
      await form.validateFields(['account']);
    } catch {
      // 校验失败：错误提示已显示在表单上
      return;
    }
    setPending({ type: 'send-sms' });
    setCaptchaOpen(true);
  };

  /** 点击“登岛”：密码模式先弹滑块验证码；短信模式直接提交 */
  const onSubmit = async (values: LoginFormValues) => {
    if (smsMode) {
      if (!values.code) return;
      setSubmitting(true);
      try {
        const resp = await smsLogin({ mobile: values.account, code: values.code });
        handleLoginSuccess(resp);
      } catch (e) {
        handleApiError(e);
      } finally {
        setSubmitting(false);
      }
      return;
    }

    setPending({ type: 'password' });
    setCaptchaOpen(true);
  };

  /** 滑块验证通过：按弹窗前的动作分流 */
  const handleCaptchaVerify = (captcha: CaptchaValue) => {
    const action = pending;
    setCaptchaOpen(false);
    setPending(null);
    if (!action) return;

    if (action.type === 'password') {
      void (async () => {
        const values = form.getFieldsValue() as LoginFormValues;
        setSubmitting(true);
        try {
          const resp = await login({
            username: values.account,
            password: values.password,
            captchaKey: captcha.captchaKey,
            captchaVerification: captcha.captchaVerification,
          });
          handleLoginSuccess(resp);
        } catch (e) {
          handleApiError(e);
        } finally {
          setSubmitting(false);
        }
      })();
      return;
    }

    // 发送短信验证码
    sendSmsCode();
  };

  return (
    <div className="auth-scene auth-scene--split">
      <span className="auth-scene__cloud auth-scene__cloud--1" />
      <span className="auth-scene__cloud auth-scene__cloud--2" />
      <span className="auth-scene__cloud auth-scene__cloud--3" />

      <div className="auth-panel">
        <Title size="large" color="app-teal">
          Infinite · 管理后台
        </Title>
        <div style={{ height: 6 }} />
        <Card>
          <div className="auth-card-body">
            {/* 租户识别先于认证：已识别企业后展示横幅与登录表单；未识别时先输入企业代码 */}
            <TenantGate verb="正在登录">
              <Typewriter speed={40}>
                <p className="auth-card__intro">欢迎回到小岛！请出示您的岛民证或手机号</p>
              </Typewriter>

              <Form
                layout="vertical"
                form={form}
                onFinish={(values) => onSubmit(values as unknown as LoginFormValues)}
                initialValues={{ account: '', password: '', code: '' }}
              >
                {smsMode ? (
                  <FormItem
                    label="手机号"
                    name="account"
                    rules={[
                      { required: true, message: '请输入手机号' },
                      { pattern: /^1\d{10}$/, message: '手机号格式不正确' },
                    ]}
                  >
                    <Input placeholder="请输入手机号" allowClear size="large" />
                  </FormItem>
                ) : (
                  <FormItem
                    label="用户名"
                    name="account"
                    rules={[
                      { required: true, message: '请输入用户名' },
                      { min: 4, max: 30, message: '账号长度为 4-30 位' },
                    ]}
                  >
                    <Input placeholder="请输入用户名（演示：admin）" allowClear size="large" />
                  </FormItem>
                )}

                {smsMode ? (
                  <FormItem
                    label="短信验证码"
                    name="code"
                    rules={[{ required: true, message: '请输入短信验证码' }]}
                  >
                    <Input
                      placeholder="短信验证码（演示：1234）"
                      size="large"
                      suffix={
                        <Button type="link" size="small" htmlType="button" onClick={handleGetSmsCode} disabled={smsCountdown > 0}>
                          {smsCountdown > 0 ? `${smsCountdown}s 后重发` : '获取验证码'}
                        </Button>
                      }
                    />
                  </FormItem>
                ) : (
                  <FormItem label="密码" name="password" rules={[{ required: true, message: '请输入密码' }]}>
                    <Input type="password" placeholder="请输入密码（演示：admin123）" size="large" />
                  </FormItem>
                )}

                <FormItem>
                  <Button type="primary" htmlType="submit" block size="large" loading={submitting}>
                    登岛
                  </Button>
                </FormItem>
              </Form>

              {/* 同一表单内切换：用户名+密码 <-> 手机号+短信验证码 */}
              <div className="auth-mode-link">
                <Button type="link" htmlType="button" onClick={toggleMode}>
                  {smsMode ? '使用账号密码登录' : '短信验证码登录'}
                </Button>
              </div>

              {/* 三方登录：获取授权链接后整页跳转，平台回跳 /social-login/:type 换取登录态 */}
              <div className="auth-social">
                <div className="auth-social__caption">或使用伙伴账号登岛</div>
                <div className="auth-social__list">
                  {SOCIAL_PROVIDERS.map((provider) => (
                    <Tooltip key={provider.type} title={`使用 ${provider.label} 账号登岛`} placement="top">
                      <Button
                        type="default"
                        htmlType="button"
                        className="auth-social__btn"
                        aria-label={`使用 ${provider.label} 账号登岛`}
                        loading={socialLoading === provider.type}
                        onClick={() => void handleSocialLogin(provider.type)}
                      >
                        <Icon src={provider.icon} size={22} />
                      </Button>
                    </Tooltip>
                  ))}
                </div>
              </div>
            </TenantGate>

            <div className="auth-card-footer">
              <Divider type="dashed-brown" />
              <div className="auth-form-footer">
                <span>第一次来岛上玩？</span>
                <Link to="/register" style={{ color: 'var(--animal-primary-color, #19c8b9)', fontWeight: 700 }}>
                  注册新岛民
                </Link>
              </div>
            </div>
          </div>
        </Card>
      </div>

      {/* 左侧小岛风景轮播：宽屏分栏展示（DOM 靠后、CSS order 摆到左侧，键盘用户优先聚焦表单），窄屏自动隐藏 */}
      <div className="auth-carousel">
        <Carousel autoplay interval={4000} loop aria-label="小岛风景轮播">
          {ISLAND_SLIDES.map((slide) => (
            <figure className="auth-carousel__slide" key={slide.title}>
              <img src={slide.image} alt={slide.title}/>
              <figcaption className="auth-carousel__caption">
                <strong>{slide.title}</strong>
                <span>{slide.description}</span>
              </figcaption>
            </figure>
          ))}
        </Carousel>
      </div>

      {/* 滑块验证码弹窗：密码登录 / 获取短信验证码时才弹出，不直接显示在页面上 */}
      <CaptchaModal
        open={captchaOpen}
        scene="login"
        onVerify={handleCaptchaVerify}
        onClose={() => {
          setCaptchaOpen(false);
          setPending(null);
        }}
      />

      <div style={{ position: 'absolute', bottom: 0, left: 0, right: 0, zIndex: 0 }}>
        <Footer type="sea" />
      </div>
    </div>
  );
}
