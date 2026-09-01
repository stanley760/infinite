import { useCallback, useEffect, useRef, useState } from 'react';
import { Button, Icon, Notification, Skeleton } from 'animal-island-ui';
import { getCaptcha } from '@/api/captcha';
import { ApiError } from '@/api/request';

export interface CaptchaValue {
  captchaKey: string;
  captchaVerification: string;
}

interface SliderCaptchaProps {
  scene?: 'login' | 'register';
  /** 拖动完成后回调（携带验证码 key + 滑块偏移量答案，随登录请求提交） */
  onChange?: (value: CaptchaValue | null) => void;
  /** 父组件递增该数字可强制刷新验证码（如登录失败后） */
  refreshSignal?: number;
}

/**
 * 手柄宽度：与拼图块同宽（后端拼图块约 44-50px）。
 * 商用滑块（腾讯防水墙等）的可达性保证：手柄与轨道完全贴合起步，
 * 满行程 = 轨道宽 - 手柄宽；由于"缺口位置 + 拼图块自身宽度 ≤ 画布宽"，
 * 手柄宽度 ≈ 拼图块宽度时满行程必然覆盖任意缺口位置。
 * 必须与 global.css 中 .slider-captcha__handle 的 width 保持一致。
 */
const HANDLE_WIDTH = 44;

/**
 * 滑块拼图验证码 —— 对接 infinite /admin-api/system/captcha/get。
 * 后端返回背景图 + 拼图块（Base64），用户拖动滑块到缺口位置，
 * captchaVerification = 拼图块相对背景图左缘的横向偏移（背景图原始像素）。
 * 拖动采用商用标准逻辑：拼图块与手柄 1:1 同步位移，所见即所得。
 */
export default function SliderCaptcha({ scene = 'login', onChange, refreshSignal = 0 }: SliderCaptchaProps) {
  const [captchaKey, setCaptchaKey] = useState('');
  const [bgSrc, setBgSrc] = useState('');
  const [pieceSrc, setPieceSrc] = useState('');
  const [loading, setLoading] = useState(true);
  const [dragX, setDragX] = useState(0);
  const [dragging, setDragging] = useState(false);
  const [status, setStatus] = useState<'idle' | 'done'>('idle');

  const canvasRef = useRef<HTMLDivElement>(null);
  const trackRef = useRef<HTMLDivElement>(null);
  const naturalWidthRef = useRef(1);
  const startRef = useRef({ pointerX: 0, baseX: 0 });
  // 拖动过程中用 ref 保存最新偏移，避免 pointerup 闭包读到过期的 dragX
  const dragXRef = useRef(0);

  const load = useCallback(async () => {
    setLoading(true);
    setStatus('idle');
    setDragX(0);
    dragXRef.current = 0;
    onChange?.(null);
    try {
      const resp = await getCaptcha(scene);
      setCaptchaKey(resp.captchaKey);
      setBgSrc(resp.backgroundImage);
      setPieceSrc(resp.sliderImage);
    } catch (e) {
      const msg = e instanceof ApiError ? e.message : '验证码加载失败';
      Notification.error({ message: '验证码加载失败', description: msg });
    } finally {
      setLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [scene, refreshSignal]);

  useEffect(() => {
    load();
  }, [load]);

  // Pointer 拖拽（PC 鼠标 / 移动端触摸统一处理）
  // 商用滑块标准逻辑：拼图块与手柄 1:1 同步位移（手跟拼图走，所见即所得），
  // 手柄从轨道最左贴合起步、拖到最右贴合结束（maxX = 轨道宽 - 手柄宽）
  useEffect(() => {
    if (!dragging) return;

    const onMove = (e: PointerEvent) => {
      const track = trackRef.current;
      if (!track) return;
      const maxX = Math.max(0, track.clientWidth - HANDLE_WIDTH);
      const dx = e.clientX - startRef.current.pointerX;
      const next = Math.min(maxX, Math.max(0, startRef.current.baseX + dx));
      dragXRef.current = next;
      setDragX(next);
    };

    const onUp = () => {
      setDragging(false);
      setStatus('done');
      const canvas = canvasRef.current;
      const displayW = canvas?.clientWidth ?? 1;
      const naturalW = naturalWidthRef.current || displayW;
      // 换算为背景图原始像素坐标：1:1 拖动下该值即拼图块左缘的实际位置
      const verification = Math.round((dragXRef.current / Math.max(1, displayW)) * naturalW);
      onChange?.({ captchaKey, captchaVerification: String(verification) });
    };

    window.addEventListener('pointermove', onMove);
    window.addEventListener('pointerup', onUp);
    return () => {
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerup', onUp);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [dragging, captchaKey]);

  const onHandleDown = (e: React.PointerEvent) => {
    if (loading) return;
    e.preventDefault();
    startRef.current = { pointerX: e.clientX, baseX: dragXRef.current };
    setDragging(true);
  };

  return (
    <div className="slider-captcha">
      <div className="slider-captcha__canvas" ref={canvasRef}>
        {loading ? (
          <Skeleton variant="rect" widthValue="100%" heightValue={150} active />
        ) : (
          <>
            <img
              className="slider-captcha__bg"
              src={bgSrc}
              alt="验证码背景"
              draggable={false}
              onLoad={(e) => {
                naturalWidthRef.current = e.currentTarget.naturalWidth || 1;
              }}
            />
            {pieceSrc ? (
              <img
                className="slider-captcha__piece"
                src={pieceSrc}
                alt=""
                draggable={false}
                style={{ transform: `translateX(${dragX}px)` }}
              />
            ) : null}
          </>
        )}
      </div>

      <div
        className={`slider-captcha__track ${status === 'done' ? 'slider-captcha__track--ok' : ''}`}
        ref={trackRef}
      >
        {status === 'done' ? '已就位，提交时自动校验' : '按住滑块拖动拼图到缺口处'}
        <button
          type="button"
          className="slider-captcha__handle"
          style={{ transform: `translateX(${dragX}px)` }}
          onPointerDown={onHandleDown}
          aria-label="拖动滑块完成验证"
        >
          <Icon name="icon-variant" size={20} />
        </button>
      </div>

      <div className="slider-captcha__toolbar">
        <span>看不清？换一张试试</span>
        <Button type="link" size="small" onClick={load} disabled={loading}>
          刷新验证码
        </Button>
      </div>
    </div>
  );
}
