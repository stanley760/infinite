// Infinite Admin 小程序壳：web-view 承载 H5 管理后台
App({
  onLaunch() {
    // H5 地址：开发环境为 Vite 本机地址（需在微信开发者工具中关闭域名校验），
    // 生产环境替换为已配置业务域名的正式部署地址。
    this.h5Url = 'http://192.168.1.100:5173';
  },
});
