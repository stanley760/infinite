const app = getApp();

Page({
  data: {
    h5Url: '',
  },

  onLoad() {
    // H5 端（本仓库主体）通过 web-view 加载。
    // 开发：微信开发者工具中勾选「不校验合法域名」即可加载 http://内网IP:5173
    // 生产：将 H5 部署到 https 域名并在小程序后台配置业务域名后替换此地址。
    this.setData({ h5Url: app.h5Url || 'http://192.168.1.100:5173' });
  },

  /** 接收 H5 通过 wx.miniProgram.postMessage 发来的消息（如退出登录通知） */
  onMessage(e) {
    const data = e.detail && e.detail.data && e.detail.data[0];
    if (data && data.action === 'logout') {
      // 可选：退出登录时返回小程序首页或做原生处理
      console.log('H5 logout message', data);
    }
  },

  onError(e) {
    console.error('web-view 加载失败', e.detail);
    wx.showToast({ title: '页面加载失败，请检查网络', icon: 'none' });
  },
});
