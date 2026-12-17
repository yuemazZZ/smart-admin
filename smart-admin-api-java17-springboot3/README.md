# SmartAdmin 后端（Java 17 + Spring Boot 3）

SmartAdmin 后端服务，是 [SmartAdmin](https://smartadmin.vip) 快速开发平台的服务端实现。项目基于 **Java 17 + Spring Boot 3.5 + Sa-Token + MyBatis-Plus**，采用 `sa-base`（公共能力）+ `sa-admin`（管理端业务）双模块结构，内置登录鉴权、权限菜单、数据范围、三级等保安全能力、代码生成、定时任务、文件存储、数据变更记录等企业级基础设施，可直接作为中后台项目的后端脚手架。

> 同仓库还提供 Java 8 + Spring Boot 2 版本，以及 Vue3（JavaScript / TypeScript）管理端和 Uni-App 移动端。

---

## 目录

- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [功能模块](#功能模块)
- [架构与代码规范](#架构与代码规范)
- [公共能力速查](#公共能力速查工具类枚举常量与支撑服务)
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
| 多数据源 | dynamic-datasource 4.3.1（`dynamic-datasource-spring-boot3-starter`，`@DS` 切换、`@DSTransactional` 本地多数据源事务） |
| 数据库连接池 | Druid 1.2.25 |
| 数据库 | 默认 MySQL（`mysql-connector-j` 9.3.0），可适配 PostgreSQL 及国产数据库 |
| SQL 监控 | P6Spy 3.9.1（dev / test 环境） |
| 缓存 | Redis（Lettuce 连接池）、Redisson 3.50.0、Caffeine、Spring Cache |
| 消息队列 | Spring AMQP（`spring-boot-starter-amqp`）/ RabbitMQ（JSON 消息、发送确认、死信队列、消费重试） |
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
        │   ├── interceptor             # SmartSaInterceptor：基于 Sa-Token 的拦截器（请求上下文清理）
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

## 公共能力速查（工具类、枚举、常量与支撑服务）

> 编码前请先查阅本章节；**禁止重复建立同一用处的工具类 / 枚举 / 常量 / 服务，优先复用已有实现，确实没有再新增**。完整开发规范见 [CODING_STANDARDS.md](./CODING_STANDARDS.md)。

### 通用工具类（`sa-base/.../common/util`）

| 类 | 作用 | 常用方法 / 常量 |
| --- | --- | --- |
| `SmartBeanUtil` | Bean 属性复制与手动校验 | `copyProperties(source, target)`、`copy(source, Class)`、`copyList(list, Class)`、`verify(obj)` |
| `SmartBigDecimalUtil` | BigDecimal 安全运算与比较（避免空指针、统一精度） | `add`、`subtract`、`multiply`、`divide`、`setScale`、`isGreaterThan`、`equals`、`percent`、`max`、`min` |
| `SmartDateFormatterEnum` | 统一日期格式枚举 | `YMD`、`YMD_HM`、`YMD_HMS`、`YM`、`MD`、`CHINESE_MD`、`YMDHMS`、`HMS`、`HM` |
| `SmartEnumUtil` | 枚举辅助工具 | `checkEnum`、`getEnumByValue`、`getEnumByDesc`、`getEnumByName`、`getEnumDesc`、`getEnumDescByValue`、`getEnumDescByValueList`、`differenceValueList`、`inject` |
| `SmartExcelUtil` | Excel 导出（基于 FastExcel / POI） | `exportExcel(response, fileName, sheetName, head, data)`、`exportExcelWithWatermark(...)` |
| `SmartIpUtil` | IP 归属地查询（ip2region）及本机 IP 获取 | `init`、`getRegion(ip)`、`getRegionList(ip)`、`getLocalIp`、`getLocalFirstIp` |
| `SmartLocalDateUtil` | LocalDate / LocalDateTime 格式化、解析与时间计算 | `format`、`parse`、`parseDate`、`getTimestamp`、`nowSecond`、`formatToChineseWeek`、`toLocalDateTime`、`getDayBalanceTime` |
| `SmartPageUtil` | MyBatis-Plus 分页与 `PageResult` 转换 | `convert2PageQuery`、`convert2PageResult`、`subListPage` |
| `SmartRequestUtil` | 当前请求用户上下文（由拦截器写入） | `setRequestUser`、`getRequestUser`、`getRequestUserId`、`remove` |
| `SmartResponseUtil` | 直接写响应、设置下载响应头 | `write(response, ResponseDTO)`、`setDownloadFileHeader(...)` |
| `SmartStringUtil` | 字符串拆分转换（Set / List / Array / 数值类型）等 | `splitConvertToSet`、`splitConvertToList`、`splitConvertToIntList`、`splitConvertToLongList`、`splitConvertToIntArray`、`upperCaseFirstChar`、`replace` |
| `SmartVerificationUtil` | 常用正则常量 | `PHONE_REGEXP`、`FIXED_PHONE_REGEXP`、`PWD_REGEXP`、`CAR_NUMBER`、`DATE`、`DATE_TIME`、`DATE_TIME_HM`、`YEAR_MONTH`、`TIME`、`TIME_SECTION`、`ID_CARD`、`URL`、`EMAIL`、`INTEGER`、`DOUBLE` |

### 公共枚举

#### 基础设施枚举（`sa-base/.../common/enumeration`、`constant`）

| 枚举 | 说明 / 取值 |
| --- | --- |
| `BaseEnum` | 所有业务枚举的父接口：`getValue()`、`getDesc()`、`equalsValue(Object)`、`equals(BaseEnum)` |
| `DataTypeEnum` | 返回数据类型：`NORMAL(1, 普通数据)`、`ENCRYPT(10, 加密数据)` |
| `GenderEnum` | 性别：`UNKNOWN(0)`、`MAN(1)`、`WOMAN(2)` |
| `SystemEnvironmentEnum` | 运行环境：`DEV`、`TEST`、`PRE`、`PROD` |
| `UserTypeEnum` | 用户类型：`ADMIN_EMPLOYEE(1, 后台用户)`、`CLIENT(2, 散户)` |
| `LoginDeviceEnum` | 登录设备：`PC(1)`、`ANDROID(2)`、`APPLE(3)`、`H5(4)`、`WEIXIN_MP(5)` |

#### 业务支撑枚举（`sa-base/.../module/support`）

| 枚举 | 说明 / 取值 |
| --- | --- |
| `DataMaskingTypeEnum` | 脱敏类型：`COMMON`、`PHONE`、`CHINESE_NAME`、`ID_CARD`、`FIXED_PHONE`、`ADDRESS`、`EMAIL`、`PASSWORD`、`CAR_LICENSE`、`BANK_CARD`、`USER_ID` |
| `FileFolderTypeEnum` | 文件目录：`COMMON`、`NOTICE`、`HELP_DOC`、`FEEDBACK` 等（区分 public / private 目录） |
| `LoginLogResultEnum` | 登录结果：`LOGIN_SUCCESS(0)`、`LOGIN_FAIL(1)`、`LOGIN_OUT(2)` |
| `DictDataStyleEnum` | 字典回显样式：`DEFAULT`、`PRIMARY`、`SUCCESS`、`INFO`、`WARNING`、`DANGER` |
| `ChangeLogTypeEnum` | 更新日志类型：`MAJOR_UPDATE(1)`、`FUNCTION_UPDATE(2)`、`BUG_FIX(3)` |
| `ConfigKeyEnum` | 系统参数 Key：`SUPER_PASSWORD("super_password")`、`LEVEL3_PROTECT_CONFIG("level3_protect_config")` |
| `MessageTypeEnum` | 消息类型：`MAIL(1, 站内信)`、`ORDER(2, 订单)` 等 |
| `MessageTemplateEnum` | 消息模板定义（模板编码、类型、模板内容） |
| `MailTemplateTypeEnum` | 邮件模板类型：`STRING`（字符串替换）、`FREEMARKER` |
| `MailTemplateCodeEnum` | 邮件模板编码（如登录验证码） |
| `SerialNumberRuleTypeEnum` | 单号周期：`NONE`、`YEAR("[yyyy]")`、`MONTH("[mm]")`、`DAY("[dd]")` |
| `SerialNumberIdEnum` | 内置单号定义：`ORDER(1)`、`CONTRACT(2)` 等 |
| `SmartJobTriggerTypeEnum` | 定时任务触发类型：`CRON("cron")`、`FIXED_DELAY("fixed_delay")` |
| `DataTracerTypeEnum` | 数据变更记录业务类型：`GOODS(1)`、`OA_NOTICE(2)`、`OA_ENTERPRISE(3)` 等，新业务需在此登记 |
| `CodeDeleteEnum` | 代码生成删除方式：`SINGLE`、`BATCH`、`SINGLE_AND_BATCH` |
| `CodeFrontComponentEnum` | 代码生成前端组件：`INPUT`、`INPUT_NUMBER`、`TEXTAREA`、`BOOLEAN_SELECT`、`ENUM_SELECT`、`DICT_SELECT`、`DATE`、`DATE_TIME`、`FILE_UPLOAD` 等 |
| `CodeGeneratorPageTypeEnum` | 代码生成页面类型：`MODAL`、`DRAWER`、`PAGE` |
| `CodeQueryFieldQueryTypeEnum` | 代码生成查询条件：`LIKE`、`EQUAL`、`DATE_RANGE`、`DATE`、`ENUM`、`DICT` 等 |

#### 管理端枚举（`sa-admin`）

| 枚举 | 说明 / 取值 |
| --- | --- |
| `MenuTypeEnum` | 菜单类型：`CATALOG(1, 目录)`、`MENU(2, 菜单)`、`POINTS(3, 功能点)` |
| `MenuPermsTypeEnum` | 权限模式：`SA_TOKEN(1, Sa-Token 模式)` |
| `DataScopeTypeEnum` | 数据范围业务类型（如 `NOTICE(1, 系统通知)`），新业务数据范围需登记 |
| `DataScopeViewTypeEnum` | 数据范围可见级别：`ME(0)`、`DEPARTMENT(1)`、`DEPARTMENT_AND_SUB(2)`、`ALL(10)` |
| `DataScopeWhereInTypeEnum` | 数据范围过滤方式：`EMPLOYEE(0)`、`DEPARTMENT(1)`、`CUSTOM_STRATEGY(2)` |
| `CategoryTypeEnum` | 类目类型：`GOODS(1)`、`CUSTOM(2)` |
| `GoodsStatusEnum` | 商品状态：`APPOINTMENT(1)`、`SELL(2)`、`SELL_OUT(3)` |
| `EnterpriseTypeEnum` | 企业类型：`NORMAL(1, 有限企业)`、`FOREIGN(2, 外资企业)` |
| `NoticeVisibleRangeDataTypeEnum` | 通知可见范围：`EMPLOYEE(1, 员工)`、`DEPARTMENT(2, 部门)` |

### 通用领域对象、错误码与常量

| 类 / 接口 | 位置 | 说明 |
| --- | --- | --- |
| `ResponseDTO<T>` | `common/domain` | 统一响应：`code`、`level`、`ok`、`msg`、`data`、`dataType`，成功码 `0` |
| `PageParam` / `PageResult<T>` | `common/domain` | 分页入参（`pageNum`、`pageSize`、`sortItemList` 等）/ 分页出参（`total`、`pages`、`list` 等） |
| `RequestUser` / `UserPermission` | `common/domain` | 当前请求用户上下文接口（用户 ID、名称、类型、IP、User-Agent）/ Sa-Token 权限与角色信息 |
| `SystemEnvironment` | `common/domain` | 当前环境信息（是否生产、项目名、`SystemEnvironmentEnum`） |
| `ValidateData<T>` / `ValidateList<E>` | `common/domain` | 数据 / 集合判空校验包装 |
| `RequestUrlVO` / `DataScopePlugin` | `common/domain` | 请求路径权限信息 / 数据范围 MyBatis 插件 |
| `ErrorCode` | `common/code` | 错误码接口，定义 `system` / `user` / `unexpected` 三级 |
| `SystemErrorCode` | `common/code` | 系统错误码（`SYSTEM_ERROR = 10001`） |
| `UserErrorCode` | `common/code` | 用户级错误码（`30001+`：参数错误、数据不存在、无权限、登录失效、重复提交等） |
| `UnexpectedErrorCode` | `common/code` | 未预期错误码（`20001+`） |
| `ErrorCodeRegister` / `ErrorCodeRangeContainer` | `common/code` | 错误码区间注册与快速查询 |
| `RequestHeaderConst` | `common/constant` | 请求头常量：`TOKEN = "Authorization"`、`USER_AGENT = "user-agent"` |
| `StringConst` | `common/constant` | 通用字符串常量（分隔符、空串、冒号等） |
| `CacheKeyConst` | `constant` | Spring Cache 缓存 Key 常量（如 `dict_data_cache`） |
| `RedisKeyConst` | `constant` | Redis Key 前缀常量（验证码、文件、单号、登录验证码等） |
| `ReloadConst` | `constant` | SmartReload 项目标识（`system_config`、`cache_service` 等） |
| `RabbitMqConst` | `constant` | RabbitMQ 默认交换机、队列、路由键及死信队列名称 |
| `SwaggerTagConst` | `constant` | Swagger 分组名称与 `/support` 前缀 |

### 注解、校验与 JSON 序列化

| 名称 | 位置 | 说明 |
| --- | --- | --- |
| `@NoNeedLogin` | `common/annoation` | 标记接口无需登录 |
| `@CheckEnum` + `EnumValidator` | `common/validator` | 校验字段值是否为指定 `BaseEnum` 的合法值 |
| `@SchemaEnum` + `SchemaEnumPropertyCustomizer` | `common/swagger` | 为 Swagger 字段生成枚举取值说明 |
| `@EnumSerialize` + `EnumSerializer` | `common/json` | 枚举 JSON 序列化扩展 |
| `LongJsonSerializer` / `LongJsonDeserializer` | `common/json` | Long 类型转字符串，避免前端精度丢失 |
| `BigDecimalNullZeroSerializer` | `common/json` | BigDecimal 的 null / 零值序列化处理 |
| `DataMaskingSerializer` | `common/json` | 配合 `@DataMasking` 实现字段脱敏输出 |
| `FileKeySerializer` / `FileKeyDeserializer` / `FileKeyVoSerializer` / `FileKeyVoDeserializer` | `common/json` | 文件 Key 与访问 URL 的序列化 / 反序列化转换 |
| `DictDataDeserializer` / `DictDataIntDeserializer` | `common/json` | 字典值反序列化 |
| `@OperateLog` | `support/operatelog` | 记录用户操作日志 |
| `@RepeatSubmit` | `support/repeatsubmit` | 防重复提交，`intervalMilliSecond` 可配置间隔 |
| `@ApiEncrypt` / `@ApiDecrypt` | `support/apiencrypt` | 响应加密 / 请求解密 |
| `@DataMasking` | `support/datamasking` | 字段级数据脱敏 |
| `@DataTracerFieldLabel` / `@DataTracerFieldEnum` / `@DataTracerFieldDict` / `@DataTracerFieldSql` / `@DataTracerFieldBigDecimal` | `support/datatracer` | 描述数据变更记录字段的展示方式 |
| `@DataScope` | `admin/system/datascope` | 数据范围 SQL 过滤注解 |
| `@SmartReload` | `support/reload` | 声明动态加载命令 |

### 公共支撑服务（可直接注入复用）

| 服务 / 接口 | 位置 | 用途与常用方法 |
| --- | --- | --- |
| `CacheService` | `support/cache` | 缓存管理：`cacheNames()`、`cacheKey(cacheName)`、`removeCache(cacheName)`；实现有 `RedisCacheServiceImpl`、`CaffeineCacheServiceImpl` |
| `RedisService` | `support/redis` | Redis 操作封装：字符串（`get` / `set` / `setIfAbsent` / `increment` / `decrement`）、对象（`set` / `getObject`）、Key（`expire` / `getExpire` / `hasKey` / `delete` / `deleteByPattern`）、Hash（`hSet` / `hGet` / `hGetAll` / `hDelete`）、List / Set / ZSet 常用操作、简易锁（`getLock` / `unLock`）及 `generateRedisKey` |
| `RedissonService` | `support/redis` | Redisson 分布式对象操作封装 |
| `SseConnectionManager` | `support/sse` | SSE 连接管理：`connect`、`sendToUser`、`sendToChannel`、`broadcast`、心跳保活与连接清理 |
| `ApiEncryptService` | `support/apiencrypt` | `encrypt` / `decrypt`；实现：`ApiEncryptServiceAesImpl`（AES）、`ApiEncryptServiceSmImpl`（国密 SM4） |
| `CaptchaService` | `support/captcha` | 图形验证码生成与校验 |
| `ConfigService` | `support/config` | 系统参数：`getConfig`、`getConfigValue`、`updateValueByKey`、`queryConfigPage` |
| `DictService` / `DictManager` | `support/dict` | 数据字典管理、按字典编码取字典项及翻译 |
| `FileService` / `IFileStorageService` | `support/file` | 文件上传、URL 获取、下载、分页；存储实现：`FileStorageLocalServiceImpl`（本地）、`FileStorageCloudServiceImpl`（S3 兼容云存储） |
| `MessageService` / `MessageManager` | `support/message` | 站内消息发送（`sendMessage` / `sendTemplateMessage`）、查询、未读数、已读、删除 |
| `MailService` | `support/mail` | 邮件发送与模板邮件 |
| `SerialNumberService` | `support/serialnumber` | 业务单号生成与记录查询；策略实现：`SerialNumberMysqlService`、`SerialNumberRedisService`、`SerialNumberInternService` |
| `DataTracerService` | `support/datatracer` | 数据变更记录：`update`、`insert`、`delete`、`batchDelete`、`addTrace`、`getChangeContent`、`query` |
| `SmartDataMaskingUtil` | `support/datamasking` | 脱敏工具：`dataMasking(String)`、`dataMasking(Object, DataMaskingTypeEnum)`、`dataMasking(Collection)` |
| `OperateLogService` / `LoginLogService` | `support/operatelog` / `loginlog` | 操作日志、登录日志查询 |
| `ReloadService` / `SmartReloadManager` | `support/reload` | SmartReload 注册、查询与动态执行；新命令继承 `AbstractSmartReloadCommand` |
| `SmartJob` / `SmartJobService` / `SmartJobUtil` | `support/job` | 定时任务接口、管理与工具（`checkCron`、`checkFixedDelay`、`queryNextTime`） |
| `HeartBeatService` | `support/heartbeat` | 服务心跳记录与查询 |
| `HelpDocService` / `HelpDocCatalogService` | `support/helpdoc` | 在线帮助文档及目录管理 |
| `FeedbackService` | `support/feedback` | 意见反馈 |
| `ChangeLogService` | `support/changelog` | 系统更新日志 |
| `TableColumnService` | `support/table` | 表格自定义列持久化 |
| `CodeGeneratorService` | `support/codegenerator` | 代码生成：表查询、表配置、代码预览与下载 |
| `SecurityLoginService` / `SecurityPasswordService` / `Level3ProtectConfigService` / `SecurityFileService` | `support/securityprotect` | 登录失败锁定、密码复杂度与密码记录、三级等保配置、安全文件校验 |

---

## 认证、权限与安全

### 登录与 Token

- 基于 **Sa-Token**，登录成功后返回 Token；后续请求携带请求头：

  ```http
  Authorization: Bearer <token>
  ```

- 默认配置：`token-name: Authorization`、`token-prefix: Bearer`、有效期 30 天、自动续签、同账号不允许同时在线（`is-concurrent: false`）。
- 使用 Sa-Token 官方 `SaInterceptor` + `SaRouter` 统一完成登录与路由鉴权（配置在 `MvcConfig`）：
  1. `@SaCheckPermission` 等注解鉴权由 `SaInterceptor` 自动处理；
  2. 后台接口（非 `/client/**`）要求必须登录且为后台用户；
  3. `/client/**` 客户端接口要求登录，后台用户和散户均可访问；
  4. `@NoNeedLogin`、`@SaIgnore` 接口免登录，已登录时仍写入请求用户上下文；
  5. 鉴权通过后写入 `SmartRequestUtil` 上下文，请求结束后由 `SmartSaInterceptor` 清理。
- 登录态、权限、异常分别映射为 `UserErrorCode` 中的错误码（如 `LOGIN_STATE_INVALID`、`NO_PERMISSION`、`LOGIN_ACTIVE_TIMEOUT`）。
- `LoginService` 实现 `StpInterface`，从角色 / 菜单加载权限列表；登录过程支持验证码、密码加密传输、邮箱验证码 / 双因子登录、登录日志记录。

### 用户类型与接口访问范围

- `t_employee.user_type` 区分用户身份：`1` 后台用户、`2` 散户，默认值为 `1`。
- 后台接口（非 `/client/**`）仅后台用户可访问；散户访问返回无权限。
- `/client/**` 为客户端接口：后台用户和散户均可访问。
- `POST /login` 仅允许后台用户登录；`POST /client/login` 允许后台用户和散户登录。
- 登录身份由数据库 `user_type` 决定，Sa-Token 的 `loginId` 格式为 `userType:employeeId`；后台用户同一个 Token 可同时调用后台接口与客户端接口。
- 散户不加载后台角色、菜单和接口权限；后台员工管理列表默认只查询 `user_type = 1` 的用户。
- 同账号支持多设备同时在线：登录时以 `LoginDeviceEnum`（PC / ANDROID / APPLE / H5 / WEIXIN_MP）作为 Sa-Token 设备类型，`replaced-range: CURR_DEVICE_TYPE` 表示同一设备类型互踢、不同设备类型可共存。后台与客户端共用账号同时在线时，前端需传入不同的 `loginDevice`。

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
| `spring.datasource.dynamic.primary` | `master` | 默认主数据源名称 |
| `spring.datasource.dynamic.datasource.master.*` | `jdbc:p6spy:mysql://127.0.0.1:3306/smart_admin_v3?...` | 主库连接信息；dev / test / pre 使用 P6Spy 驱动，prod 直连 MySQL 驱动 |
| `spring.datasource.dynamic.druid.*` | 见配置文件 | Druid 连接池公共参数（初始化大小、最大连接数、`filters` 等） |
| `spring.datasource.druid.*` | 非生产环境启用 | Druid 监控页 `/druid/*`、Web 统计与 AOP 统计 |
| `spring.data.redis` | `127.0.0.1:6379`，`database: 1` | Redis 连接 |
| `spring.rabbitmq.*` | `127.0.0.1:5672`，`guest / guest` | RabbitMQ 连接、发送确认、消费重试、并发等配置 |
| `spring.task.execution.*` | `core-size: 8`、`max-size: 32` | Spring Boot 自动配置的异步任务线程池（`@Async` 使用），无需手写 `ThreadPoolTaskExecutor` |
| `spring.task.scheduling.*` | `pool.size: 2` | Spring Boot 自动配置的定时任务调度线程池（`@Scheduled` 使用） |
| `spring.cache.type` | `redis` | 缓存实现 |
| `file.storage.mode` | `local` | `local` 本地存储 / `cloud` S3 兼容云存储 |
| `file.storage.local.upload-path` | `/home/smart_admin_v3/upload/` | 本地文件上传目录 |
| `file.storage.cloud.*` | 见配置文件 | 云存储（OSS / MinIO / S3 兼容）连接、桶、公网地址前缀及 `path-style-access` |
| `server.tomcat.accesslog` | 启用 | Tomcat 访问日志，位于 `${project.log-directory}/tomcat-logs` |
| `springdoc` / `knife4j` | 启用 | 接口文档开关与访问认证 |
| `access-control-allow-origin` | `*` | 跨域允许来源（生产环境请收紧） |
| `heart-beat.interval-seconds` | 300（dev）/ 60（prod） | 心跳间隔 |
| `reload.interval-seconds` | 300（dev）/ 60（prod） | SmartReload 间隔 |
| `smart.job.*` | 启用 | 定时任务初始化延迟、线程池、数据库刷新间隔 |
| `smart.sse.*` | `enabled: true`、`timeout: 30m` | SSE 开关、连接超时、心跳间隔、重连间隔、最大连接数 |
| `sa-token.*` | 见上 | Token 名称、前缀、有效期、并发登录等 |

> 生产部署前请务必修改数据库、Redis、邮件、文件存储凭证，收紧跨域配置，并关闭不必要的接口文档 / 监控入口。

### 多数据源

项目已集成 `dynamic-datasource-spring-boot3-starter`，默认使用名为 `master` 的主数据源；未加 `@DS` 的代码均走主数据源。`DataSourceConfig` 只负责 MyBatis-Plus 的 `SqlSessionFactory`、插件与全局配置，数据源本身由 dynamic-datasource 根据 YAML 自动创建。

新增数据源时，在 `sa-base.yaml` 的 `spring.datasource.dynamic.datasource` 下追加即可，例如：

```yaml
spring:
  datasource:
    dynamic:
      primary: master
      strict: false          # 访问不存在的数据源时，是否直接抛异常；false 时回退主库
      druid:
        initial-size: 2
        min-idle: 2
        max-active: 10
        max-wait: 60000
        validation-query: SELECT 1
        filters: stat
      datasource:
        master:
          type: com.alibaba.druid.pool.DruidDataSource
          driver-class-name: com.p6spy.engine.spy.P6SpyDriver
          url: jdbc:p6spy:mysql://127.0.0.1:3306/smart_admin_v3?...
          username: root
          password: SmartAdmin666
        biz:
          type: com.alibaba.druid.pool.DruidDataSource
          driver-class-name: com.p6spy.engine.spy.P6SpyDriver
          url: jdbc:p6spy:mysql://127.0.0.1:3306/smart_admin_biz?...
          username: root
          password: SmartAdmin666
```

使用方式：

```java
// 在 Service / Manager 方法或类上切换数据源（建议加在业务方法上）
@DS("biz")
public List<GoodsVO> queryBizGoods() {
    // 该方法的数据库操作走 biz 数据源
}

// 跨数据源的本地事务（基于 dynamic-datasource 的本地事务协调，非强一致分布式事务）
@DSTransactional
public void saveAcrossDataSources() {
    // 同时操作 master 与 biz
}
```

- `@DS` 可标注在类或方法上，方法级优先；同一方法内切换数据源时，事务需使用 `@DSTransactional`，普通 `@Transactional` 仅对当前数据源生效。
- 多实例部署且需要强一致跨库事务时，需额外引入 Seata 等分布式事务方案。
- 每个数据源可单独配置 `druid`、`driver-class-name`、`url`、`username`、`password`、`type` 等属性；`primary` 指定的数据源为默认数据源。

### 对象存储（OSS / MinIO）

文件存储支持本地与 S3 兼容云存储两种模式，通过 `file.storage.mode` 切换。MinIO 配置示例：

```yaml
file:
  storage:
    mode: cloud
    cloud:
      region: us-east-1
      endpoint: http://127.0.0.1:9000
      bucket-name: smart-admin
      access-key: minioadmin
      secret-key: minioadmin
      private-url-expire-seconds: 3600
      public-url-prefix: http://127.0.0.1:9000/smart-admin/
      path-style-access: true
```

- MinIO / 自建 S3 使用 `path-style-access: true`（路径风格访问）；阿里云 OSS 等云厂商保持 `false`。
- `endpoint` 是后端服务访问 MinIO 的地址；`public-url-prefix` 是浏览器访问文件的地址，末尾需保留 `/`，并拼接桶名。
- 需要提前创建好 Bucket；公共读文件需为 Bucket 配置匿名读取策略，私有文件通过预签名 URL 临时访问。

### 消息队列（RabbitMQ）

项目已引入 `spring-boot-starter-amqp`，连接与消费参数通过 `spring.rabbitmq.*` 配置，默认开启发送确认（`publisher-confirm-type: correlated`）、路由失败返回（`publisher-returns`、`mandatory`）以及消费重试；失败消息不重新入队，进入死信队列。

`RabbitMqConfig` 自动声明以下内容（名称常量见 `RabbitMqConst`）：

| 类型 | 名称 | 说明 |
| --- | --- | --- |
| Topic 交换机 | `smart.admin.exchange` | 默认业务交换机 |
| 队列 | `smart.admin.queue` | 默认业务队列，绑定死信交换机 |
| 路由键 | `smart.admin.message` | 默认业务路由键 |
| Direct 交换机 | `smart.admin.dlx` | 死信交换机 |
| 死信队列 | `smart.admin.dlq` | 死信队列 |
| 死信路由键 | `smart.admin.dead` | 死信路由键 |

发送与消费示例：

```java
@Resource
private RabbitTemplate rabbitTemplate;

// 发送对象消息（使用 Jackson JSON 转换器）
rabbitTemplate.convertAndSend(
        RabbitMqConst.DEFAULT_EXCHANGE,
        RabbitMqConst.DEFAULT_ROUTING_KEY,
        message);

// 消费消息
@RabbitListener(queues = RabbitMqConst.DEFAULT_QUEUE)
public void onMessage(MyMessage message) {
    // 处理消息
}
```

- 消息转换器只信任 `net.lab1024.sa` 包，新增消息实体请放在该包下。
- 生产环境请修改 `spring.rabbitmq` 的地址与账号密码，并按需调整 `listener.simple.*` 并发及重试参数。

#### 业务示例：普通消息、延迟消息、死信消息

`sa-admin` 的 `module/business/mqdemo` 下提供了完整示例：

| 类 | 说明 |
| --- | --- |
| `MqDemoConst` | 示例交换机、队列、路由键、延迟时间常量 |
| `MqDemoRabbitConfig` | 声明普通队列、延迟队列、延迟处理队列、死信交换机与死信队列 |
| `MqDemoMessage` | 消息体（`messageId`、`content`、`createTime`） |
| `MqDemoProducer` | 普通消息与延迟消息发送 |
| `MqDemoNormalConsumer` | 普通消息消费者 |
| `MqDemoDelayConsumer` | 延迟消息到期后的消费者 |
| `MqDemoDeadLetterConsumer` | 死信消费者，处理消息“死后”的逻辑 |
| `MqDemoController` | 测试接口 |

消息流转：

```text
普通消息：
  producer -> normal.exchange -> normal.queue -> normalConsumer
  消费失败重试耗尽 -> dlx -> dlq -> deadLetterConsumer

延迟消息：
  producer -> delay.exchange -> delay.queue（TTL 10 秒，不消费）
  到期死信 -> delay.process.exchange -> delay.process.queue -> delayConsumer
  消费失败重试耗尽 -> dlx -> dlq -> deadLetterConsumer
```

测试接口（需登录后调用）：

```text
POST /mqDemo/sendNormal?content=hello
POST /mqDemo/sendDelay?content=hello

# content 中包含 fail 时模拟消费失败，重试 3 次后进入死信队列
POST /mqDemo/sendNormal?content=fail
POST /mqDemo/sendDelay?content=fail
```

死信消费者 `MqDemoDeadLetterConsumer` 会读取 AMQP 的 `x-death` 头，记录原始交换机、原始路由键、死信原因、重试次数、死信时间和消息内容；实际项目可在 `handleDeadLetter` 中扩展落库、告警、人工重投或归档。

### Redis 配置与工具

- `RedisConfig` 注册 `RedisTemplate<String, Object>`：key / hashKey 使用 `StringRedisSerializer`（避免 key 带引号），value / hashValue 使用 Jackson JSON 序列化并支持 `LocalDateTime` 等类型。
- `StringRedisTemplate` 由 Spring Boot 自动配置，`RedisService` 将其用于验证码、登录验证码等纯字符串操作；对象、Hash、List、Set、ZSet 操作使用 `RedisTemplate`。
- `RedisService.getObject` 兼容历史 FastJSON 字符串缓存；`deleteByPattern` 使用 `SCAN` 而不是阻塞的 `KEYS`。
- `CustomRedisCacheManager` 支持 `cacheName#ttl` 形式（如 `user#10m`、`appConfig#-1`），默认 TTL 为 7 天；缓存 key 前缀为 `cache:<cacheName>:`。

### SSE 推送

项目基于 Spring MVC `SseEmitter` 提供 SSE 长连接推送，配置在 `sa-base.yaml` 的 `smart.sse` 下：

```yaml
smart:
  sse:
    enabled: true
    timeout: 30m                 # 0 表示不超时
    heartbeat-interval: 30s      # 心跳间隔
    retry-interval: 3000         # 浏览器重连间隔（毫秒）
    max-connections: 1000        # 最大连接数
```

- 连接接口：`GET /client/sse/connect?channel=default&clientId=xxx`
  - 需登录，后台用户和散户均可连接；
  - 同频道同 `clientId` 重连会替换旧连接；
  - 建立连接后服务端推送 `connected` 事件，之后按心跳间隔发送注释行保活。
- 断开连接：`GET /client/sse/disconnect?clientId=xxx&channel=default`（只能断开当前用户自己的连接）
- 推送服务：注入 `SseConnectionManager`
  ```java
  // 单实例推送：推送给指定用户的所有连接
  sseConnectionManager.sendToUser(userId, "notice", data);
  // 推送给指定频道
  sseConnectionManager.sendToChannel("default", "message", data);
  // 广播所有连接
  sseConnectionManager.broadcast("message", data);

  // 多实例部署推荐：通过 Redis Pub/Sub 广播，各实例只推送本机连接
  sseConnectionManager.publishToUser(userId, "notice", data);
  sseConnectionManager.publishToChannel("default", "message", data);
  sseConnectionManager.publishAll("message", data);
  ```
- 演示接口（后台用户）：
  - `GET /support/sse/stats`：查询当前连接数
  - `POST /support/sse/send?userId=&channel=&event=message&content=xxx`：测试推送（走 Redis Pub/Sub，多实例可用）
- 多实例说明：项目监听 Redis 主题 `smart:sse`，`publish*` 方法会被所有实例订阅，只有持有目标连接的实例实际推送；Redis 广播异常时降级为当前实例推送。
- SSE 超时/断连产生的 `AsyncRequestTimeoutException` 已在全局异常处理中忽略，避免产生无意义的错误日志。
- 连接与登录 Token 绑定：退出登录、被踢下线、被顶号、账号禁用时，`SseTokenListener` 会监听 Sa-Token 事件并关闭对应 Token 的 SSE 连接。
- 前端提示：浏览器原生 `EventSource` 不能自定义 `Authorization` 请求头，若使用当前 Header Token 认证方式，请使用 `fetch` 读取流式响应并携带 `Authorization: Bearer <token>`；或开启 `sa-token.is-read-cookie` 后通过同源 Cookie 认证。
- 部署提示：Nginx 代理 SSE 时需关闭缓冲，例如 `proxy_buffering off;`、`proxy_read_timeout 3600s;`；接口已设置 `X-Accel-Buffering: no`。
- 前端已接入 SSE：
  - `smart-admin-web-typescript`：`src/utils/sse.ts` 使用 `fetch + ReadableStream` 携带 `Authorization` 请求头连接，渠道默认 `admin`；
  - `smart-app`：`src/lib/smart-sse.js` 优先使用 `EventSource`（Query Token），不支持时降级为 `uni.request` 流式读取，渠道默认 `app`；
  - 两端均通过 `.env.*` 中的 `VITE_APP_SSE`、`VITE_APP_SSE_CHANNEL` 控制。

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

### 主键生成策略（业务表使用雪花 ID）

- **系统表与支撑表**：实体显式使用 `@TableId(type = IdType.AUTO)`，继续依赖数据库自增主键。
- **业务表**（`sa-admin` 下 `module/business` 的类目、商品、OA、通知公告等）：实体使用 `@TableId(type = IdType.ASSIGN_ID)`，由 MyBatis-Plus 雪花算法在应用端生成主键。
- **全局默认策略**：`DataSourceConfig` 中已将 `GlobalConfig.DbConfig.idType` 设置为 `IdType.ASSIGN_ID`。新建业务表时，主键定义为 `bigint` 且**不要设置 `AUTO_INCREMENT` / `IDENTITY`**，代码生成器会生成 `@TableId`（按全局策略使用雪花 ID）。
- **数据库脚本**：
  - 新建库直接执行 `smart_admin_v3.sql`（MySQL / PostgreSQL），业务表主键已调整为 `bigint` 且无自增；
  - 已有库升级执行 `sql-update-log/v3.31.0.sql`，将业务表主键及关联字段改为 `bigint` 并移除自增。
- **前端兼容**：`LongJsonSerializer` 会将超出 JS 安全整数范围的 `Long` 自动序列化为字符串，前端需按字符串处理雪花 ID，禁止 `parseInt` / 转 `Number`。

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

- 开发规范（AI 必读）：[CODING_STANDARDS.md](./CODING_STANDARDS.md)
- AI 协作入口：[AGENTS.md](./AGENTS.md)
- 官网：<https://smartadmin.vip>
- 电脑在线预览：<https://preview.smartadmin.vip>
- 移动端在线预览：<https://app.smartadmin.vip>
- 项目主页：<https://gitee.com/lab1024/smart-admin>
- 根目录说明：[README.md](../README.md)

## 许可证

本项目遵循仓库根目录 [LICENSE](../LICENSE) 中的开源协议。
