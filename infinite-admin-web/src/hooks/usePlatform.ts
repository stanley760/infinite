import { useEffect, useState } from 'react';

export type Platform = 'pc' | 'mobile';
export type RuntimeEnv = 'browser' | 'app' | 'miniprogram-webview';

function detectPlatform(width: number): Platform {
  return width >= 1024 ? 'pc' : 'mobile';
}

function detectRuntimeEnv(): RuntimeEnv {
  if (typeof window === 'undefined') return 'browser';
  const ua = navigator.userAgent.toLowerCase();
  // 微信小程序 web-view
  if (ua.includes('miniprogram') || window.__wxjs_environment === 'miniprogram') {
    return 'miniprogram-webview';
  }
  // Capacitor / WebView 壳（App 端）
  if (window.Capacitor?.isNativePlatform?.() || ua.includes('wv')) {
    return 'app';
  }
  return 'browser';
}

declare global {
  interface Window {
    __wxjs_environment?: string;
    Capacitor?: { isNativePlatform?: () => boolean };
  }
}

/** 三端适配核心钩子：断点 (<1024 为移动端布局) + 运行环境（浏览器/App/小程序 web-view） */
export function usePlatform() {
  const [platform, setPlatform] = useState<Platform>(() =>
    detectPlatform(typeof window === 'undefined' ? 1280 : window.innerWidth),
  );
  const [env] = useState<RuntimeEnv>(detectRuntimeEnv);

  useEffect(() => {
    const onResize = () => setPlatform(detectPlatform(window.innerWidth));
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  return { platform, isMobile: platform === 'mobile', env };
}
