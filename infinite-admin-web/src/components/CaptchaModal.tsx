import { Modal } from 'animal-island-ui';
import SliderCaptcha, { type CaptchaValue } from './SliderCaptcha';

interface CaptchaModalProps {
  open: boolean;
  /** 验证码场景：登录 / 注册 */
  scene?: 'login' | 'register';
  title?: string;
  /** 拖动验证码成功后回调（每次打开都会加载一张新验证码） */
  onVerify: (value: CaptchaValue) => void;
  onClose: () => void;
}

/**
 * 滑块验证码弹窗 —— 不直接占用页面布局，
 * 由父页面在点击“登录/注册”按钮时弹出，拖动成功后回调并关闭。
 */
export default function CaptchaModal({
  open,
  scene = 'login',
  title = '安全验证',
  onVerify,
  onClose,
}: CaptchaModalProps) {
  return (
    <Modal
      open={open}
      title={title}
      width={360}
      maskClosable={false}
      typewriter={false}
      footer={null}
      onClose={onClose}
    >
      {/* open 时才挂载，保证每次弹出都是一张新验证码 */}
      {open ? (
        <SliderCaptcha
          scene={scene}
          onChange={(value) => {
            if (value) {
              onVerify(value);
            }
          }}
        />
      ) : null}
    </Modal>
  );
}
