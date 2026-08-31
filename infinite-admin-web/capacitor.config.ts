import type { CapacitorConfig } from '@capacitor/cli';

/**
 * App 端打包配置（Capacitor）。
 *
 * 使用方式：
 *   pnpm build                       # 先构建 Web 产物
 *   npm i -D @capacitor/cli && npm i @capacitor/core @capacitor/android
 *   npx cap init infinite-admin-web --web-dir=dist   # 首次（本文件已提供配置可跳过）
 *   npx cap add android
 *   npx cap sync
 *   npx cap open android             # Android Studio 打开并构建 APK
 *
 * 说明：App 端即本 H5 运行于原生 WebView，usePlatform() 会识别为 app 运行环境。
 */
const config: CapacitorConfig = {
  appId: 'io.adana.infinite.admin',
  appName: 'Infinite Admin',
  webDir: 'dist',
  server: {
    // 开发调试时可指向本机 Vite：如 android: { allowMixedContent: true },
    androidScheme: 'https',
  },
  android: {
    allowMixedContent: false,
  },
};

export default config;
