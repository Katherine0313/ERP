import { getToken, setToken, clearToken } from "./token.js"
/**
 * 全局配置
 * 后端服务地址集中在这里，切换环境只改本文件
 */

// 后端服务地址
// 真机调试时 127.0.0.1 指向手机自己，必须换成电脑的局域网 IP（如 http://192.168.1.2:8082）
// MuMu 模拟器用 10.0.2.2 访问宿主机（VirtualBox NAT 网关）
// H5 在电脑浏览器本地调试时改回 127.0.0.1
export const BASE_URL = 'http://127.0.0.1:8082';
export const PROD_BASE_URL = 'http://erp-api.jiemids.com';
// 请求超时（毫秒）
export const TIMEOUT = 15000;

// token 在本地存储中的 key
export const TOKEN_KEY = 'erp_token';
