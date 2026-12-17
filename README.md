# SmartAdmin

SmartAdmin 是由 **1024创新实验室** 开源的快速开发平台，后端基于 **Java 17 + Spring Boot 3.5 + Sa-Token + MyBatis-Plus**，管理端基于 **Vue 3 + TypeScript + Vite + Ant Design Vue**，移动端基于 **uni-app（Vue 3）**，并提供完整的 MySQL / PostgreSQL 数据库脚本。

项目以「高质量代码」为核心，内置登录鉴权、角色菜单、数据范围、三级等保安全能力、代码生成、Redis、RabbitMQ、SSE 推送、对象存储（OSS / MinIO）、多数据源、定时任务、数据变更记录等企业级基础能力。

---

## 项目结构

```text
smart-admin
├── smart-admin-api-java17-springboot3   # 后端服务（Java 17 + Spring Boot 3）
├── smart-admin-web-typescript           # 管理端前端（Vue 3 + TypeScript + Ant Design Vue）
├── smart-app                            # 移动端（uni-app，支持 H5 / App / 小程序）
├── 数据库SQL脚本                         # MySQL / PostgreSQL 初始化与增量脚本
├── AGENTS.md                            # AI 协作入口与开发规范入口
├── LICENSE
└── README.md
```

各子项目说明：

- 后端：[smart-admin-api-java17-springboot3/README.md](./smart-admin-api-java17-springboot3/README.md)
- 管理端：[smart-admin-web-typescript/README.md](./smart-admin-web-typescript/README.md)
- 移动端：[smart-app/README.md](./smart-app/README.md)
- 后端开发规范：[smart-admin-api-java17-springboot3/CODING_STANDARDS.md](./smart-admin-api-java17-springboot3/CODING_STANDARDS.md)

---

## 技术栈

| 端 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.5.4、Sa-Token 1.44.0、MyBatis-Plus 3.5.12、Druid、dynamic-datasource、Redis / Redisson、RabbitMQ、Spring MVC SSE、Knife4j、Log4j2 |
| 管理端 | Vue 3.4、TypeScript 5.6、Vite 5、Pinia、Vue Router、Ant Design Vue 4、Axios、vue-i18n |
| 移动端 | uni-app（Vue 3）、uni-ui、Pinia、crypto-js、sm-crypto、dayjs |
| 数据库 | MySQL 8+（默认）、PostgreSQL，可适配国产数据库 |
| 文件存储 | 本地存储、S3 兼容对象存储（阿里云 OSS、MinIO 等） |

---

## 主要功能

### 系统管理

- 登录 / 退出、图形验证码、邮箱验证码、双因子登录、登录失败锁定
- 员工管理、部门管理、岗位管理
- 角色管理、菜单管理、角色菜单权限、角色员工、角色数据范围
- 后台用户 / 散户两类用户，按设备类型区分登录会话
- 接口鉴权：后台接口仅后台用户可访问，`/client/**` 客户端接口后台用户与散户均可访问

### 业务支撑

- 数据字典、系统参数、文件管理（本地 / OSS / MinIO）
- 操作日志、登录日志、数据变更记录、更新日志
- 代码生成（表配置、代码预览、代码下载）
- SmartReload 动态加载、SmartJob 定时任务、服务心跳
- 单号生成、表格自定义列、帮助文档、意见反馈
- 接口请求 / 响应加解密、数据脱敏、三级等保安全配置
- Redis 缓存与工具封装、RabbitMQ 消息队列（普通 / 延迟 / 死信示例）
- SSE 服务端推送（单机与 Redis Pub/Sub 多实例、Token 联动关闭）
- 多数据源（dynamic-datasource，`@DS` 切换）

### 示例业务

- ERP：商品、类目
- OA：企业、企业员工、银行信息、发票、通知公告
- RabbitMQ 示例：普通消息、延迟消息、死信消息
- SSE 示例：客户端连接、心跳、测试推送

---

## 快速开始

### 环境要求

- JDK 17
- Maven 3.8+
- MySQL 8.0+
- Redis 6.0+
- Node.js 18+
- RabbitMQ（可选，启用消息队列时需要）
- MinIO（可选，使用 S3 兼容对象存储时需要）

### 1. 初始化数据库

首次部署执行 [mysql/smart_admin_v3.sql](./数据库SQL脚本/mysql/smart_admin_v3.sql)；已有数据库按版本执行 [mysql/sql-update-log](./数据库SQL脚本/mysql/sql-update-log) 下的增量脚本。PostgreSQL 脚本位于 [postgreSQL](./数据库SQL脚本/postgreSQL)。

### 2. 启动后端

修改 `smart-admin-api-java17-springboot3/sa-base/src/main/resources/dev/sa-base.yaml` 中的 MySQL、Redis、RabbitMQ、文件存储等配置，然后：

```bash
cd smart-admin-api-java17-springboot3
mvn clean install -DskipTests
mvn -pl sa-admin spring-boot:run
```

或在 IDE 中运行 `net.lab1024.sa.admin.AdminApplication`。

后端默认地址：

- 接口地址：`http://127.0.0.1:1024`
- Knife4j 文档：`http://127.0.0.1:1024/doc.html`
- Swagger UI：`http://127.0.0.1:1024/swagger-ui/index.html`

### 3. 启动管理端

```bash
cd smart-admin-web-typescript
npm install
npm run dev
```

默认访问 `http://127.0.0.1:8081`，通过 `.env.development` 中的 `VITE_APP_API_URL` 连接后端。

### 4. 启动移动端

使用 HBuilderX 导入 `smart-app`，或使用命令行：

```bash
cd smart-app
npm install
npm run dev:h5      # H5
npm run dev:app     # App
```

详细配置与打包说明分别见管理端和移动端 README。

---

## 配置说明

### 多环境配置

- 后端：`dev / test / pre / prod`，配置位于 `sa-base/src/main/resources/{env}/sa-base.yaml` 与 `sa-admin/src/main/resources/{env}/application.yaml`
- 管理端：`.env.localhost / .env.development / .env.test / .env.pre / .env.production`
- 移动端：`.env.localhost / .env.development / .env.test / .env.pre / .env.production`

### 常用环境变量

| 变量 | 说明 |
| --- | --- |
| `VITE_APP_API_URL` | 后端接口地址 |
| `VITE_APP_SSE` | 是否启用 SSE，`true` / `false` |
| `VITE_APP_SSE_CHANNEL` | SSE 频道，管理端默认 `admin`，移动端默认 `app` |

### 后端配置重点

- 数据源：`spring.datasource.dynamic.*`，支持多数据源
- Redis：`spring.data.redis.*`，缓存实现 `spring.cache.type=redis`
- RabbitMQ：`spring.rabbitmq.*`
- 对象存储：`file.storage.mode=local|cloud`，MinIO 需设置 `path-style-access: true`
- SSE：`smart.sse.*`（开关、超时、心跳、重连、最大连接数）
- Sa-Token：`sa-token.*`（Token、有效期、并发登录、设备顶号范围）

---

## 安全与认证

- 基于 **Sa-Token** 统一认证授权，`SaInterceptor + SaRouter` 完成登录、用户类型与权限校验
- 需要登录的接口通过请求头携带：

  ```http
  Authorization: Bearer <token>
  ```

- 后台用户 `user_type=1`：可登录后台与客户端，可访问后台接口和 `/client/**`
- 散户 `user_type=2`：只能登录客户端，只能访问 `/client/**`
- 同账号按设备类型（`LoginDeviceEnum`）区分：同一设备类型互踢，不同设备类型可同时在线
- 退出登录、被踢下线、被顶号、账号禁用时同步关闭对应 SSE 连接
- 支持三级等保：登录失败锁定、密码复杂度、活跃超时、双因子登录、接口加解密、数据脱敏

---

## 数据库脚本

| 目录 | 说明 |
| --- | --- |
| [mysql](./数据库SQL脚本/mysql) | MySQL 初始化脚本及增量升级脚本 |
| [postgreSQL](./数据库SQL脚本/postgreSQL) | PostgreSQL 初始化脚本及增量升级脚本 |
| [sql-update-log](./数据库SQL脚本/mysql/sql-update-log) | 按版本号执行的增量更新脚本 |

---

## 相关链接

- 官网：<https://smartadmin.vip>
- 电脑在线预览：<https://preview.smartadmin.vip>
- 移动端在线预览：<https://app.smartadmin.vip>
- 后端说明：[smart-admin-api-java17-springboot3/README.md](./smart-admin-api-java17-springboot3/README.md)
- 管理端说明：[smart-admin-web-typescript/README.md](./smart-admin-web-typescript/README.md)
- 移动端说明：[smart-app/README.md](./smart-app/README.md)

## 许可证

本项目遵循根目录 [LICENSE](./LICENSE) 中的开源协议。
