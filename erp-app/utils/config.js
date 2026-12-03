/**
 * 全局配置
 * 后端服务地址集中在这里，切换环境只改本文件
 */

// 开发环境：真机调试时 127.0.0.1 指向手机自己，必须换成电脑的局域网 IP（如 http://192.168.1.2:8082）
// MuMu 模拟器用 10.0.2.2 访问宿主机（VirtualBox NAT 网关）
// H5 在电脑浏览器本地调试时用 127.0.0.1
const DEV_BASE_URL = 'http://127.0.0.1:8082';

// 生产环境：必须是 https，否则 Android 9+ 与 iOS ATS 会拦截明文请求
const PROD_BASE_URL = 'https://erp-api.jiemids.com';

// HBuilderX 发行打包时为 production，开发运行为 development
export const BASE_URL = process.env.NODE_ENV === 'development' ? DEV_BASE_URL : PROD_BASE_URL;

// 请求超时（毫秒）
export const TIMEOUT = 15000;

// token 在本地存储中的 key（全项目唯一，token.js 也从这里读取）
export const TOKEN_KEY = 'erp_token';
