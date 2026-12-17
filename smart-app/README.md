# SmartAdmin 移动端（uni-app + Vue 3）

SmartAdmin 移动端基于 **uni-app（Vue 3）+ uni-ui + Pinia**，对接 `smart-admin-api-java17-springboot3` 后端，支持打包为 **H5、App（Android / iOS）及各小程序**，提供首页、登录、消息、通知公告、企业、商品、个人中心等移动端页面。

---

## 技术栈

| 类别 | 技术 / 版本 |
| --- | --- |
| 框架 | uni-app 3.0.0-3090920231225001（Vue 3） |
| Vue | Vue 3.2.47 |
| 状态管理 | Pinia 2.0.36 |
| UI | uni-ui 1.5.0 |
| 国际化 | vue-i18n 9.1.9 |
| 请求 | `uni.request` 封装（`src/lib/smart-request.js`） |
| 加密 | crypto-js 4.1.1、sm-crypto 0.3.13 |
| 其他 | dayjs 1.11.10、lodash 4.17.21 |

---

## 目录结构

```text
smart-app
├── src
│   ├── api               # 接口（system / support / business）
│   ├── components        # 公共组件
│   ├── constants         # 常量、枚举、存储 key
│   ├── lib               # 请求、加密、SSE、Sentry 等基础库
│   ├── pages             # 页面
│   ├── plugins           # 枚举插件
│   ├── static            # 静态图片等资源
│   ├── store             # Pinia store
│   ├── theme             # 主题样式
│   ├── uni_modules       # uni-ui 等组件
│   ├── utils             # 工具函数
│   ├── App.vue           # 应用入口
│   ├── main.js           # 应用初始化
│   ├── manifest.json     # 应用配置（App / 小程序）
│   └── pages.json        # 页面路由与导航配置
├── .env.localhost
├── .env.development
├── .env.test
├── .env.pre
├── .env.production
├── vite.config.js
└── package.json
```

---

## 页面与功能

- **启动 / 登录**：`pages/login/login.vue`
  - 账号密码登录、图形验证码、邮箱验证码、双因子登录
  - 登录设备默认 `H5`
  - 登录成功后保存 Token 并连接 SSE
- **首页**：`pages/home/index.vue`
  - 统计、Banner、功能菜单、通知公告、商品
- **企业（客户线索）**：列表、表单、详情
- **通知公告**：列表、详情
- **商品**：列表与查询弹窗
- **消息**：站内消息列表
- **个人中心**：用户信息与菜单
- **支撑功能**：更新日志、意见反馈
- **示例页面**：列表、表单、订单详情、人员选择等

---

## 请求与登录

请求封装位于 [src/lib/smart-request.js](./src/lib/smart-request.js)：

- 后端地址：`import.meta.env.VITE_APP_API_URL`
- 请求头：`Authorization: Bearer <token>`
- 自动处理加密响应与错误码（如 `30007` 登录失效跳转登录页）
- 支持 `getRequest`、`postRequest`、`postEncryptRequest`、`uploadRequest`
- Token 存储在本地存储 `USER_TOKEN` 中，登录信息由 [src/store/modules/system/user.js](./src/store/modules/system/user.js) 管理

---

## SSE 推送

SSE 工具位于 [src/lib/smart-sse.js](./src/lib/smart-sse.js)：

- H5 / 支持 `EventSource` 的 WebView：
  - 使用 `EventSource` 连接后端；
  - 通过 Query 参数携带 Token（后端 Sa-Token 支持从请求参数读取 Token）；
  - 连接地址：`GET /client/sse/connect?Authorization=Bearer%20xxx&channel=app&clientId=xxx`
- 不支持 `EventSource` 时：
  - 降级使用 `uni.request` 的 `enableChunked + onChunkReceived` 流式读取，并携带 `Authorization` 请求头；
  - 若当前平台也不支持流式请求，会输出提示信息。
- 支持事件：`connected`、`message`、`notice`、`system`
- 断线最多重试 5 次，每次间隔 5 秒
- 收到 `message` / `notice` 时默认使用 `uni.showToast` 提示，也可通过 `addSseListener` / `onMessage` 注册业务处理
- 登录成功后自动初始化 SSE；退出登录或清理登录信息时自动关闭
- 关联文件：
  - [src/store/modules/system/user.js](./src/store/modules/system/user.js)（登录初始化 / 退出关闭）
  - [src/lib/smart-sse.js](./src/lib/smart-sse.js)

相关环境变量：

```env
VITE_APP_SSE=true
VITE_APP_SSE_CHANNEL=app
```

---

## 环境配置

| 文件 | 用途 | 默认接口地址 |
| --- | --- | --- |
| `.env.localhost` | 本地环境 | `http://127.0.0.1:1024` |
| `.env.development` | 开发环境 | `http://127.0.0.1:1024` |
| `.env.test` | 测试环境 | `http://127.0.0.1:1024` |
| `.env.pre` | 预发布环境 | `https://app.smartadmin.vip/smart-app-api` |
| `.env.production` | 生产环境 | `https://app.smartadmin.vip/smart-app-api` |

主要变量：

```env
VITE_APP_TITLE='SmartAdmin 开发环境(Dev)'
VITE_APP_API_URL='http://127.0.0.1:1024'
VITE_APP_SSE=true
VITE_APP_SSE_CHANNEL=app
```

---

## 快速开始

### 环境要求

- Node.js 18+
- HBuilderX（推荐用于 App 打包），或使用 uni-app CLI 命令运行 H5 / 小程序
- 后端服务已启动，并已初始化数据库

### 运行 H5

```bash
npm install
npm run dev:h5
```

### 使用 HBuilderX

1. 使用 HBuilderX 导入 `smart-app` 目录；
2. 配置 `src/manifest.json` 中的应用 AppID 与打包信息；
3. 运行到浏览器 / 手机模拟器 / 真机。

### 常用命令

| 命令 | 说明 |
| --- | --- |
| `npm run dev:h5` | 运行 H5 |
| `npm run dev:app` | 运行 App |
| `npm run dev:mp-weixin` | 运行微信小程序 |
| `npm run dev:mp-alipay` | 运行支付宝小程序 |
| `npm run build:h5` | 构建 H5 |
| `npm run build:app` | 构建 App |
| `npm run build:mp-weixin` | 构建微信小程序 |

其他平台命令见 `package.json` 中的 `scripts`。

---

## 打包与部署

- **H5**：执行 `npm run build:h5`，产物位于 `dist/build/h5`，使用 Nginx 托管并配置 history 回退。
- **App**：使用 HBuilderX 云打包或本地打包，需在 `src/manifest.json` 中配置应用名称、图标、权限、AppID 等信息。
- **小程序**：构建后使用对应小程序开发者工具导入产物，并在平台后台配置合法域名（需 HTTPS）。
- **后端地址**：生产环境修改 `.env.production` 的 `VITE_APP_API_URL`。
- **SSE 跨域 / 代理**：H5 通过 Nginx 代理后端 SSE 时需关闭缓冲（`proxy_buffering off`、`proxy_read_timeout 3600s`）；App 或小程序使用 `EventSource` 时需确保对应平台支持流式请求。
- **登录设备**：移动端登录表单默认 `loginDevice = H5`，如需与后台 Web 同账号同时在线，确保两端设备类型不同。

---

## 相关链接

- 根目录说明：[README.md](../README.md)
- 后端说明：[smart-admin-api-java17-springboot3/README.md](../smart-admin-api-java17-springboot3/README.md)
- 管理端说明：[smart-admin-web-typescript/README.md](../smart-admin-web-typescript/README.md)
- 官网：<https://smartadmin.vip>
