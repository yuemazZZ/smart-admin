# SmartAdmin 管理端前端（Vue 3 + TypeScript）

SmartAdmin 管理端前端，基于 **Vue 3.4 + TypeScript 5.6 + Vite 5 + Pinia + Ant Design Vue 4**，对接 `smart-admin-api-java17-springboot3` 后端，提供动态路由菜单、权限按钮、系统管理、业务支撑及示例业务页面。

---

## 技术栈

| 类别 | 技术 / 版本 |
| --- | --- |
| 语言 | TypeScript 5.6.3 |
| 框架 | Vue 3.4.27 |
| 构建工具 | Vite 5.2.12 |
| 状态管理 | Pinia 2.1.7 |
| 路由 | Vue Router 4.3.2 |
| UI 组件 | Ant Design Vue 4.2.5 |
| 请求 | Axios 1.6.8 |
| 国际化 | vue-i18n 9.13.1 |
| 富文本 | wangEditor 5.6.34 |
| 其他 | dayjs、lodash、echarts、clipboard、crypto-js、sm-crypto、uuid |

---

## 目录结构

```text
smart-admin-web-typescript
├── public                  # 静态资源
├── src
│   ├── api                 # 接口定义（system / support / business / base-model）
│   ├── assets              # 图片、样式等资源
│   ├── components          # 公共组件
│   ├── config              # 前端配置
│   ├── constants           # 常量、枚举、localStorage key
│   ├── directives          # 自定义指令（权限指令等）
│   ├── i18n                # 国际化
│   ├── layout              # 布局（侧边栏 / 顶部 / 混合 / 顶部展开）
│   ├── lib                 # axios、加密、水印、Sentry 等基础库
│   ├── plugins             # 权限、字典、枚举插件
│   ├── router              # 路由与动态路由守卫
│   ├── store               # Pinia store
│   ├── theme               # 主题配置
│   ├── types               # 类型声明
│   ├── utils               # 工具函数（localStorage、SSE 等）
│   └── views               # 页面（system / support / business）
├── .env.localhost          # 本地环境
├── .env.development        # 开发环境
├── .env.test               # 测试环境
├── .env.pre                # 预发布环境
├── .env.production         # 生产环境
├── vite.config.ts
├── tsconfig.json
└── package.json
```

---

## 功能模块

### 系统管理（`src/views/system`）

- 登录、登录页多套皮肤
- 首页工作台
- 员工、部门、角色、菜单、岗位
- 角色菜单权限、角色员工、角色数据范围
- 个人中心、修改密码

### 业务支撑（`src/views/support`）

- 数据字典、系统参数
- 文件管理、代码生成
- 帮助文档、意见反馈、更新日志
- 缓存管理、接口加解密演示
- 三级等保配置、登录失败记录
- 登录日志、操作日志
- SmartReload、服务心跳、单号生成、定时任务、站内消息

### 示例业务（`src/views/business`）

- ERP：商品管理、类目管理
- OA：企业、通知公告

---

## 请求与权限

### 接口请求

请求封装位于 [src/lib/axios.ts](./src/lib/axios.ts)：

- 基础地址：`import.meta.env.VITE_APP_API_URL`
- Token 请求头：`Authorization: Bearer <token>`
- 自动处理响应错误码，如 `30007` 登录失效、`30010` 登录失败提醒、`30012` 活跃超时等
- 支持响应数据加密解密（`src/lib/encrypt.ts`）

### 登录与路由

- 登录成功后保存 Token 到本地，`src/main.ts` 启动时调用 `getLoginInfo` 获取用户信息、菜单与字典
- 后端返回菜单动态生成路由
- `src/plugins/privilege-plugin.ts` 提供按钮权限控制
- `src/plugins/dict-plugin.ts` 提供数据字典翻译
- `src/plugins/smart-enums-plugin.ts` 提供枚举展示

---

## SSE 推送

SSE 工具位于 [src/utils/sse.ts](./src/utils/sse.ts)：

- 使用 `fetch + ReadableStream` 携带 `Authorization` 请求头连接后端，避免 Token 暴露在 URL
- 连接地址：`GET /client/sse/connect?channel=admin&clientId=xxx`
- 支持事件解析、心跳注释忽略、`connected` 事件、`message` / `notice` 消息通知
- 断线最多重试 5 次，每次间隔 5 秒
- 消息默认通过 Ant Design Vue `notification` 提示，也可通过 `addSseListener` / `onMessage` 注册业务处理
- [src/layout/index.vue](./src/layout/index.vue) 在布局挂载时初始化 SSE，卸载时关闭
- [src/store/modules/system/user.ts](./src/store/modules/system/user.ts) 在退出登录时关闭 SSE

相关环境变量：

```env
VITE_APP_SSE=true
VITE_APP_SSE_CHANNEL=admin
```

---

## 环境配置

各环境文件位于项目根目录：

| 文件 | 用途 | 默认接口地址 |
| --- | --- | --- |
| `.env.localhost` | 本地环境 | `http://127.0.0.1:1024` |
| `.env.development` | 开发环境 | `http://127.0.0.1:1024` |
| `.env.test` | 测试环境 | `http://127.0.0.1:1024` |
| `.env.pre` | 预发布环境 | `https://preview.smartadmin.vip/smart-admin-api` |
| `.env.production` | 生产环境 | `https://preview.smartadmin.vip/smart-admin-api` |

主要变量：

```env
VITE_APP_TITLE='SmartAdmin 开发环境(Dev)'
VITE_APP_API_URL='http://127.0.0.1:1024'
VITE_APP_SSE=true
VITE_APP_SSE_CHANNEL=admin
```

---

## 快速开始

### 环境要求

- Node.js >= 18
- npm（或 pnpm / yarn）

### 安装与启动

```bash
npm install
npm run dev
```

开发服务默认端口 `8081`（见 `vite.config.ts`），登录前请确保后端已启动。

### 常用命令

| 命令 | 说明 |
| --- | --- |
| `npm run localhost` | 使用 localhost 环境启动 |
| `npm run dev` | 开发环境启动 |
| `npm run build:test` | 构建测试环境（base 为 `/admin/`） |
| `npm run build:pre` | 构建预发布环境 |
| `npm run build:prod` | 构建生产环境 |

构建产物输出到 `dist/`。

---

## 打包部署

- 构建后使用 Nginx 托管 `dist/`，配置 history 路由回退：
  ```nginx
  location / {
    try_files $uri $uri/ /index.html;
  }
  ```
- 若前端与后端不同源，有两种方式：
  1. 将 `.env.*` 中 `VITE_APP_API_URL` 配置为后端完整地址，并确保后端跨域配置允许前端来源；
  2. 通过 Nginx 反向代理后端接口。
- SSE 接口需要关闭代理缓冲：
  ```nginx
  location /client/sse/ {
    proxy_buffering off;
    proxy_read_timeout 3600s;
    proxy_http_version 1.1;
  }
  ```
- 后端默认端口 `1024`；如使用测试环境构建，注意 `build:test` 的 `--base=/admin/`。

---

## 相关链接

- 根目录说明：[README.md](../README.md)
- 后端说明：[smart-admin-api-java17-springboot3/README.md](../smart-admin-api-java17-springboot3/README.md)
- 移动端说明：[smart-app/README.md](../smart-app/README.md)
- 官网：<https://smartadmin.vip>
