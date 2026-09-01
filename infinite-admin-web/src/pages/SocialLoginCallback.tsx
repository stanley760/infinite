import { useEffect, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Loading, Notification } from 'animal-island-ui';
import { useIslandLoading } from '@/components/IslandLoading';
import { socialLogin } from '@/api/auth';
import { ApiError } from '@/api/request';
import { useAuth } from '@/store/auth';
import { SOCIAL_TYPE, type SocialType } from '@/types/api';

const SOCIAL_NAMES: Record<SocialType, string> = {
  [SOCIAL_TYPE.GITHUB]: 'GitHub',
  [SOCIAL_TYPE.GOOGLE]: 'Google',
  [SOCIAL_TYPE.DINGTALK]: '钉钉',
  [SOCIAL_TYPE.LARK]: '飞书',
};

/**
 * 三方登录回调页：路由 /social-login/:type
 *
 * 各平台后台配置的 redirect-uri 指向本页并携带各自的类型码，例如：
 * - GitHub  -> https://<front-host>/social-login/10
 * - Google -> https://<front-host>/social-login/20
 * - 钉钉   -> https://<front-host>/social-login/30
 * - 飞书   -> https://<front-host>/social-login/40
 *
 * 平台授权完成后回跳本页（query 携带 code + state），本页用它们调
 * POST /admin-api/system/auth/social-login 换取本系统登录态。
 */
export default function SocialLoginCallback() {
  const { type } = useParams<{ type: string }>();
  const navigate = useNavigate();
  const { login: onLoginSuccess } = useAuth();
  const { play } = useIslandLoading();
  const [status, setStatus] = useState<'exchanging' | 'error'>('exchanging');
  // 逻辑只执行一次（防 StrictMode 双执行 effect 重复提交）
  const attempted = useRef(false);

  useEffect(() => {
    if (attempted.current) return;
    attempted.current = true;

    const search = new URLSearchParams(window.location.search);
    const code = search.get('code');
    const state = search.get('state');
    const errorDesc = search.get('error_description') ?? search.get('error');
    const socialType = Number(type) as SocialType;
    const platformName = SOCIAL_NAMES[socialType];

    const bail = (message: string, description: string) => {
      setStatus('error');
      Notification.error({ message, description });
      setTimeout(() => navigate('/login', { replace: true }), 1800);
    };

    if (!platformName) {
      bail('三方登录失败', `不支持的平台类型: ${type ?? '(空)'}`);
      return;
    }
    if (errorDesc) {
      bail(`${platformName} 授权失败`, decodeURIComponent(errorDesc));
      return;
    }
    if (!code || !state) {
      bail(`${platformName} 授权失败`, '回调参数缺少 code 或 state，请重新发起三方登录。');
      return;
    }

    void (async () => {
      try {
        const resp = await socialLogin({ type: socialType, code, state });
        onLoginSuccess(resp);
        Notification.success({
          message: '登岛成功！',
          description: `已通过 ${platformName} 账号登岛，开始愉快的管理之旅吧。`,
        });
        navigate('/', { replace: true });
        void play(1600);
      } catch (e) {
        const desc = e instanceof ApiError ? e.message : '未知错误，请稍后重试';
        bail(`${platformName} 登录失败`, desc);
      }
    })();
  }, [type, navigate, onLoginSuccess, play]);

  // 换取登录态期间显示全屏小岛动画，与登录过场风格一致
  return (
    <div style={{ minHeight: '100vh', position: 'relative' }}>
      <Loading active />
    </div>
  );
}
