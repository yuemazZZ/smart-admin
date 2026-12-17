# SmartAdmin 后端（Java 17 + Spring Boot 3）

SmartAdmin 后端服务，是 [SmartAdmin](https://smartadmin.vip) 快速开发平台的服务端实现。项目基于 **Java 17 + Spring Boot 3.5 + Sa-Token + MyBatis-Plus**，采用 `sa-base`（公共能力）+ `sa-admin`（管理端业务）双模块结构，内置登录鉴权、权限菜单、数据范围、三级等保安全能力、代码生成、定时任务、文件存储、数据变更记录等企业级基础设施，可直接作为中后台项目的后端脚手架。

> 同仓库还提供 Java 8 + Spring Boot 2 版本，以及 Vue3（JavaScript / TypeScript）管理端和 Uni-App 移动端。

---

## 目录

- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [功能模块](#功能模块)
- [架构与代码规范](#架构与代码规范)
- [认证、权限与安全](#认证权限与安全)
- [配置说明](#配置说明)
- [快速开始](#快速开始)
- [接口约定](#接口约定)
- [开发指南](#开发指南)
- [构建与部署](#构建与部署)
- [相关链接](#相关链接)

---

## 技术栈

| 类别 | 技术 / 版本 |
| --- | --- |
| JDK | Java 17 |
| 构建工具 | Maven（多模块，Profile：dev / test / pre / prod） |
| 基础框架 | Spring Boot 3.5.4、Spring MVC、AOP、Validation |
| 认证鉴权 | Sa-Token 1.44.0（`sa-token-spring-boot3-starter`、`sa-token-redis-jackson`） |
| ORM | MyBatis-Plus 3.5.12（分页插件、字段自动填充、数据范围插件） |
| 数据库连接池 | Druid 1.2.25 |
| 数据库 | 默认 MySQL（`mysql-connector-j` 9.3.0），可适配 PostgreSQL 及国产数据库 |
| SQL 监控 | P6Spy 3.9.1（dev / test 环境） |
| 缓存 | Redis（Lettuce 连接池）、Redisson 3.50.0、Caffeine、Spring Cache |
| 接口文档 | SpringDoc OpenAPI 2.8.9 + Knife4j 4.6.0 |
| 日志 | Log4j2 |
| 工具库 | Lombok、Hutool 5.8.39、Guava、Apache Commons、Fastjson 2、Reflections、ip2region |
| 文件 / Excel | AWS SDK S3 2.42.6（对象存储，兼容 MinIO 等）、FastExcel 1.2.0、Apache POI 5.4.1、Tika |
| 模板引擎 | Velocity 2.4.1（代码生成）、FreeMarker |
| 加解密 | BouncyCastle 1.80（AES / SM4 等）、Spring Security Crypto（密码哈希） |
| 邮件 | spring-boot-starter-mail |
| 内部组件 | smartdb 1.2.0（数据变更记录） |

---

## 项目结构

```text
smart-admin-api-java17-springboot3
├── pom.xml                     # 父 POM：统一依赖版本、构建配置、多环境 Profile
├── sa-base                     # 公共基础模块：通用能力 + 业务支撑组件
│   ├── pom.xml
│   └── src/main
│       ├── java/net/lab1024/sa/base
│       │   ├── common        # 通用返回、错误码、分页、异常、校验、JSON 序列化、工具类
│       │   ├── config        # 数据源、MyBatis-Plus、Redis、缓存、CORS、Swagger、文件、线程池等配置
│       │   ├── constant      # 全局常量、缓存 Key、Swagger 分组
│       │   ├── handler       # 全局异常处理、MyBatis-Plus 字段自动填充
│       │   ├── listener      # 启动监听：日志变量、IP 归属地、Web 服务
│       │   └── module/support  # 业务支撑组件（见下表）
│       └── resources
│           ├── dev / test / pre / prod   # 各环境 sa-base.yaml 公共配置
│           ├── mapper/support            # MyBatis XML
│           ├── code-generator-template   # 代码生成模板（Java / JS / TS / Vue / SQL）
│           └── ip2region.xdb             # IP 地址库
└── sa-admin                    # 管理端业务模块（可执行业务服务）
    ├── pom.xml                 # 依赖 sa-base，打包为可执行 Jar
    └── src/main
        ├── java/net/lab1024/sa/admin
        │   ├── AdminApplication.java    # 启动类，扫描 net.lab1024.sa
        │   ├── config                  # MVC、操作日志切面配置
        │   ├── constant                # 缓存 Key、Swagger 分组
        │   ├── interceptor             # AdminInterceptor：登录与权限校验
        │   ├── util                    # AdminRequestUtil
        │   └── module
        │       ├── system              # 登录、员工、部门、角色、菜单、岗位、数据范围、消息、支撑接口
        │       └── business            # 业务示例：类目、商品、OA（企业、银行、发票、通知公告）
        └── resources
            ├── dev / test / pre / prod  # 各环境 application.yaml（端口、日志目录等独有配置）
            └── mapper                   # 业务模块 MyBatis XML
```

### 模块职责

| 模块 | 职责 |
| --- | --- |
| `sa-base` | 与具体业务无关的公共能力。包含统一响应、错误码、全局异常、分页、Sa-Token 集成、数据源与缓存配置、代码生成、文件服务、日志、定时任务、数据脱敏、接口加解密等。新项目可整体复用。 |
| `sa-admin` | 管理端具体业务。包含系统管理（登录、员工、部门、角色、菜单、岗位、数据范围等）与示例业务（商品、类目、OA 等），依赖 `sa-base`，最终打包为可执行 Jar。 |

### `sa-base/module/support` 支撑组件

| 包 | 能力 |
| --- | --- |
| `apiencrypt` | 接口请求 / 响应加解密，提供 AES、SM4 实现及 `@ApiEncrypt`、`@ApiDecrypt` 注解 |
| `cache` | 统一缓存接口，支持 Redis / Caffeine 两种实现 |
| `captcha` | 图形验证码 |
| `changelog` | 系统更新日志 |
| `codegenerator` | 基于数据库表的代码生成：表配置、预览、下载（Velocity 模板） |
| `config` | 系统参数配置 |
| `datamasking` | 字段级数据脱敏，`@DataMasking` + JSON 序列化器 |
| `datatracer` | 数据变更记录（基于注解采集字段变化并生成差异内容） |
| `dict` | 数据字典及字典项 |
| `feedback` | 意见反馈 |
| `file` | 文件上传、下载、URL 获取；支持本地存储与 S3 兼容云存储 |
| `heartbeat` | 服务心跳记录与监控 |
| `helpdoc` | 在线帮助文档及阅读记录 |
| `job` | SmartJob 数据库驱动的定时任务框架（支持动态刷新、立即执行、执行日志） |
| `loginlog` | 登录日志 |
| `mail` | 邮件服务与邮件模板 |
| `message` | 站内消息与消息模板 |
| `operatelog` | 操作日志（`@OperateLog` + AOP 切面） |
| `redis` | Redis / Redisson 封装 |
| `reload` | SmartReload 动态加载钩子（`@SmartReload`），不重启执行 reload 逻辑 |
| `repeatsubmit` | 防重复提交（`@RepeatSubmit`，内存 / Redis 票据） |
| `securityprotect` | 三级等保安全能力：登录失败锁定、密码复杂度、密码修改记录、登录活跃超时、双因子登录等 |
| `serialnumber` | 业务单号生成（支持 MySQL / Redis 策略） |
| `table` | 表格自定义列持久化 |

### `sa-admin` 业务模块

- **系统管理（`module/system`）**：登录（`login`）、员工（`employee`）、部门（`department`）、角色（`role`，含角色菜单 / 角色员工 / 角色数据范围）、菜单（`menu`）、岗位（`position`）、数据范围（`datascope`）、消息（`message`）、支撑接口（`support`，对 `sa-base` 能力的 HTTP 暴露）。
- **业务示例（`module/business`）**：
  - 商品与类目：`goods`、`category`
  - OA：`oa/enterprise`（企业及企业员工）、`oa/bank`（银行信息）、`oa/invoice`（发票信息）、`oa/notice`（通知公告及阅读记录）

> 每个业务模块统一采用 `controller / service / manager / dao / domain(entity, form, vo, dto) / constant` 分包；业务支撑接口统一以 `/support` 为前缀。

---

## 功能模块

### 系统管理

- 登录 / 退出 / 获取登录信息 / 图形验证码 / 邮箱验证码 / 双因子登录标识
- 员工管理：分页查询、新增、更新、个人中心、头像、启用禁用、批量删除、批量调整部门、修改 / 重置密码、密码复杂度开关
- 部门管理：部门树、增删改查
- 角色管理：角色增删改查、角色菜单权限、角色员工、角色数据范围
- 菜单管理：菜单树、增删改查、权限标识、请求路径
- 岗位管理
- 数据范围：按角色配置可见数据范围，通过 MyBatis 插件自动拼接 SQL
- 站内消息：发送、查询、删除、未读数、已读

### 业务支撑能力（`/support/**`）

- 缓存管理、验证码、系统参数、数据字典、文件管理、帮助文档、意见反馈、更新日志
- 操作日志、登录日志、数据变更记录、数据脱敏演示
- 单号生成器、服务心跳、SmartReload、SmartJob 定时任务
- 代码生成：查询表、编辑表配置、预览代码、下载代码
- 表格自定义列
- 三级等保安全配置与登录失败记录

---

## 架构与代码规范

### 四层架构

```text
Controller  →  Service  →  Manager  →  Dao (Mapper)
```

| 层 | 职责 |
| --- | --- |
| `controller` | 接收请求、参数校验、调用 Service、返回 `ResponseDTO`；不写业务逻辑 |
| `service` | 业务编排、事务控制、调用 Manager / Dao；是业务入口 |
| `manager` | 通用业务处理、缓存管理、跨模块复用逻辑（如 `EmployeeManager`、`CacheManager`） |
| `dao` | 数据访问接口，配合 MyBatis-Plus `BaseMapper` 与 XML Mapper |

### 领域对象（`domain`）

| 类型 | 用途 |
| --- | --- |
| `entity` | 数据库表映射实体 |
| `form` | 接口入参，使用 Jakarta Validation 注解校验 |
| `vo` | 接口出参 / 视图对象 |
| `dto` | 模块内部或跨模块传输对象 |

### 统一返回与错误码

所有接口返回 `ResponseDTO<T>`：

```json
{
  "code": 0,
  "level": null,
  "ok": true,
  "msg": "操作成功",
  "data": {},
  "dataType": 1
}
```

- 成功码固定为 `0`（`ResponseDTO.OK_CODE`）。
- 错误码分三类：系统错误（`10001`，`SystemErrorCode`）、用户级错误（`30001+`，`UserErrorCode`，如参数错误、未登录、无权限、重复提交）、未预期错误（`20001+`，`UnexpectedErrorCode`）。
- `level` 取值：`system` / `user` / `unexpected`，便于前端区分提示方式。
- 全局异常由 `GlobalExceptionHandler` 统一处理，业务异常可抛出 `BusinessException`；生产环境不向前端暴露异常堆栈。

### 分页

- 入参继承 `PageParam`：`pageNum`、`pageSize`（最大 500）、`searchCount`、`sortItemList`。
- 出参使用 `PageResult<T>`：列表 + 总数。

### 常用注解

| 注解 | 说明 |
| --- | --- |
| `@NoNeedLogin` | 接口无需登录即可访问 |
| `@SaCheckPermission` 等 Sa-Token 注解 | 接口权限校验；超级管理员自动跳过 |
| `@SaIgnore` | 跳过 Sa-Token 注解鉴权 |
| `@OperateLog` | 记录用户操作日志（类或方法） |
| `@RepeatSubmit` | 防重复提交，可配置间隔毫秒 |
| `@ApiEncrypt` / `@ApiDecrypt` | 响应加密 / 请求解密（AES、SM4） |
| `@DataMasking` | 字段脱敏输出 |
| `@DataTracerField*` | 数据变更记录字段描述 |
| `@DataScope` | 数据范围 SQL 控制 |
| `@SmartReload` | 注册 SmartReload 动态加载钩子 |

---

## 认证、权限与安全

### 登录与 Token

- 基于 **Sa-Token**，登录成功后返回 Token；后续请求携带请求头：

  ```http
  Authorization: Bearer <token>
  ```

- 默认配置：`token-name: Authorization`、`token-prefix: Bearer`、有效期 30 天、自动续签、同账号不允许同时在线（`is-concurrent: false`）。
- `AdminInterceptor` 统一拦截所有请求（Swagger 路径除外）：
  1. 根据 Token 获取登录员工信息，并更新活跃时间；
  2. 校验登录状态（`@NoNeedLogin` 放行）；
  3. 校验权限（超级管理员跳过）；
  4. 将当前用户写入 `SmartRequestUtil` 上下文，请求结束后清理。
- 登录态、权限、异常分别映射为 `UserErrorCode` 中的错误码（如 `LOGIN_STATE_INVALID`、`NO_PERMISSION`、`LOGIN_ACTIVE_TIMEOUT`）。
- `LoginService` 实现 `StpInterface`，从角色 / 菜单加载权限列表；登录过程支持验证码、密码加密传输、邮箱验证码 / 双因子登录、登录日志记录。

### 三级等保与安全能力

- 登录失败次数限制与锁定（`t_login_fail`）
- 密码复杂度校验、密码修改记录（`t_password_log`）
- 登录活跃超时、令牌过期与自动续签
- 接口请求参数解密 / 响应内容加密（AES / SM4）
- 数据脱敏
- 操作日志、登录日志、数据变更记录
- 生产环境隐藏异常堆栈；Druid 监控页仅在非生产环境注册

---

## 配置说明

### 多环境 Profile

父 POM 定义 `dev`（默认激活）、`test`、`pre`、`prod` 四个 Profile，分别加载对应目录下的配置：

| 环境 | `sa-admin` 端口 | 说明 |
| --- | --- | --- |
| `dev` | 1024 | 开发环境，默认激活 |
| `test` | 11024 | 测试环境 |
| `pre` | 1024 | 预发布环境 |
| `prod` | 1024 | 生产环境 |

### 配置文件分层

- `sa-base/src/main/resources/{env}/sa-base.yaml`：公共配置（数据源、Redis、邮件、Jackson、文件存储、Sa-Token、Swagger、心跳、SmartJob 等），由 `YamlProcessor` 通过 `classpath*:sa-*.yaml` 自动加载。
- `sa-admin/src/main/resources/{env}/application.yaml`：`sa-admin` 独有配置（项目名、日志目录、端口、上下文路径），可覆盖 `sa-base.yaml` 中的同名配置。
- 构建时 Maven 仅将当前 Profile 目录下的配置打入 Jar，并将 `spring.profiles.active` 替换为 `@profiles.active@`。

### 关键配置项（以 `dev/sa-base.yaml` 为例）

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `spring.datasource.url` | `jdbc:p6spy:mysql://127.0.0.1:3306/smart_admin_v3?...` | dev / test 使用 P6Spy 驱动；prod 直连 MySQL 驱动 |
| `spring.datasource.username / password` | `root / SmartAdmin666` | 修改为实际数据库账号 |
| `spring.data.redis` | `127.0.0.1:6379`，`database: 1` | Redis 连接 |
| `spring.cache.type` | `redis` | 缓存实现 |
| `file.storage.mode` | `local` | `local` 本地存储 / `cloud` S3 兼容云存储 |
| `file.storage.local.upload-path` | `/home/smart_admin_v3/upload/` | 本地文件上传目录 |
| `server.tomcat.accesslog` | 启用 | Tomcat 访问日志，位于 `${project.log-directory}/tomcat-logs` |
| `springdoc` / `knife4j` | 启用 | 接口文档开关与访问认证 |
| `access-control-allow-origin` | `*` | 跨域允许来源（生产环境请收紧） |
| `heart-beat.interval-seconds` | 300（dev）/ 60（prod） | 心跳间隔 |
| `reload.interval-seconds` | 300（dev）/ 60（prod） | SmartReload 间隔 |
| `smart.job.*` | 启用 | 定时任务初始化延迟、线程池、数据库刷新间隔 |
| `sa-token.*` | 见上 | Token 名称、前缀、有效期、并发登录等 |

> 生产部署前请务必修改数据库、Redis、邮件、文件存储凭证，收紧跨域配置，并关闭不必要的接口文档 / 监控入口。

---

## 快速开始

### 环境要求

- JDK 17
- Maven 3.8+
- MySQL 8.0+（默认端口 3306）
- Redis 6.0+（默认端口 6379）

### 1. 初始化数据库

首次部署执行 [smart_admin_v3.sql](../数据库SQL脚本/mysql/smart_admin_v3.sql) 即可；后续随版本升级，按版本号从小到大执行 [sql-update-log](../数据库SQL脚本/mysql/sql-update-log) 目录下的增量脚本。PostgreSQL 脚本位于 [postgreSQL](../数据库SQL脚本/postgreSQL)。

### 2. 修改配置

编辑 `sa-base/src/main/resources/dev/sa-base.yaml`，按实际环境调整：

- MySQL 地址、库名 `smart_admin_v3`、用户名与密码
- Redis 地址与密码
- 文件上传目录、邮件账号等（按需）

`sa-admin/src/main/resources/dev/application.yaml` 可调整端口（默认 `1024`）与日志目录。

### 3. 启动

IDE 中直接运行启动类：

```text
net.lab1024.sa.admin.AdminApplication
```

或命令行：

```bash
# 在项目根目录执行，先安装父模块与 sa-base
mvn clean install -DskipTests

# 启动 sa-admin
mvn -pl sa-admin spring-boot:run
```

### 4. 访问

- 接口根地址：`http://127.0.0.1:1024`
- Knife4j 文档：`http://127.0.0.1:1024/doc.html`
- Swagger UI：`http://127.0.0.1:1024/swagger-ui/index.html`
- OpenAPI JSON：`http://127.0.0.1:1024/v3/api-docs`
- 健康检查：`http://127.0.0.1:1024/actuator/health`
- Druid 监控（非生产环境）：`http://127.0.0.1:1024/druid/`

前端项目（`smart-admin-web-typescript` / `smart-admin-web-javascript`）默认通过代理访问上述后端地址；初始账号信息可在数据库 `t_employee` 表中查看。

---

## 接口约定

- 统一前缀：由 `server.servlet.context-path` 决定，默认 `/`；业务支撑接口前缀为 `/support`。
- 请求体：`application/json`；日期格式 `yyyy-MM-dd HH:mm:ss`，时区 `GMT+8`。
- 认证头：`Authorization: Bearer <token>`。
- 统一响应：`ResponseDTO<T>`，判断成功请使用 `ok == true` 或 `code == 0`。
- 分页查询：请求体继承 `PageParam`，响应 `PageResult<T>`。
- 常用状态码示例：`30001` 参数错误、`30005` 无权限、`30007` 登录失效、`30012` 活跃超时、`10001` 系统错误。

---

## 开发指南

### 新增一个业务模块

1. 在 `sa-admin/.../module` 下按业务域建包，如 `module/business/xxx`；
2. 创建 `controller / service / dao / domain(form, vo, entity) / constant`；
3. Mapper XML 放在 `sa-admin/src/main/resources/mapper/<业务域>/` 下，由 `classpath*:/mapper/**/*.xml` 自动加载；
4. 接口返回 `ResponseDTO`，入参使用 `@Valid` + Validation 注解；
5. 在菜单管理中配置菜单与权限标识，或在 Sa-Token 注解中声明所需权限；
6. 推荐直接使用 `/support/codeGenerator` 生成代码骨架。

### 使用代码生成器

- 接口：`/support/codeGenerator/table/queryTableList`、`/support/codeGenerator/table/getConfig/{table}`、`/support/codeGenerator/code/preview`、`/support/codeGenerator/code/download/{tableName}`；
- 模板位于 `sa-base/src/main/resources/code-generator-template`，包含 Java（controller / service / manager / dao / entity / form / vo / mapper / 菜单 SQL）与 JS / TS 前端代码模板；
- 生成前可配置字段、查询条件、新增 / 更新字段等表配置。

### 降低重复代码的注解

- 防重复提交：在 Controller 方法上加 `@RepeatSubmit(intervalMilliSecond = 3000)`；
- 操作日志：在需要记录的方法 / 类上加 `@OperateLog`；
- 数据变更记录：在实体字段上使用 `@DataTracerFieldLabel`、`@DataTracerFieldEnum`、`@DataTracerFieldDict`、`@DataTracerFieldSql` 等描述字段，修改时自动生成差异记录；
- 数据范围：在 Service 查询方法上加 `@DataScope(dataScopeType = ..., whereInType = ...)`，由 MyBatis 插件拼接范围条件；
- 接口加解密：Controller 方法加 `@ApiDecrypt`（请求体解密）或 `@ApiEncrypt`（响应加密）；
- 数据脱敏：在 VO 字段上加 `@DataMasking(DataMaskingTypeEnum.XXX)`；
- 动态加载钩子：实现 `AbstractSmartReloadCommand` 并加 `@SmartReload("命令标识")`，后台通过 `/support/reload/update` 触发；
- 定时任务：实现 `SmartJob` 接口并注册为 Spring Bean，在后台定时任务管理中添加 / 启停 / 立即执行。

### SmartJob 定时任务

- 由 `smart.job` 配置控制启用、初始化延迟、线程池大小、数据库刷新开关与间隔；
- 任务定义存储于数据库，支持 Cron 触发、立即执行、启停、执行日志查询；
- 示例实现见 `sa-base/.../module/support/job/sample/SmartJobSample1.java`。

---

## 构建与部署

### 打包

```bash
# 开发环境（默认）
mvn clean package -DskipTests

# 生产环境
mvn clean package -Pprod -DskipTests
```

产物为可执行 Jar：

```text
sa-admin/target/sa-admin-{profile}-3.0.0.jar
```

例如生产环境：`sa-admin/target/sa-admin-prod-3.0.0.jar`。

### 运行

```bash
java -jar sa-admin/target/sa-admin-prod-3.0.0.jar --spring.profiles.active=prod
```

### 部署注意事项

- 生产环境请使用 `-Pprod` 打包，并在 `prod/sa-base.yaml` 中配置正式数据源、Redis、文件存储和邮件信息；
- 跨域来源 `access-control-allow-origin` 建议改为具体域名；
- 如需网关联调，请保留 `Authorization` 请求头与 `X-Forwarded-For`；
- 日志目录在 `application.yaml` 的 `project.log-directory` 中配置，确保运行用户有写权限；
- 静态资源与前端建议由 Nginx 托管，后端仅提供接口服务。

---

## 相关链接

- 官网：<https://smartadmin.vip>
- 电脑在线预览：<https://preview.smartadmin.vip>
- 移动端在线预览：<https://app.smartadmin.vip>
- 项目主页：<https://gitee.com/lab1024/smart-admin>
- 根目录说明：[README.md](../README.md)

## 许可证

本项目遵循仓库根目录 [LICENSE](../LICENSE) 中的开源协议。
