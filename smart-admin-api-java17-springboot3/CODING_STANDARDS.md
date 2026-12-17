# SmartAdmin 后端开发规范（AI 必读）

> 适用范围：`smart-admin-api-java17-springboot3`（`sa-base`、`sa-admin` 及后续新增模块）。
>
> **强制要求：任何 AI 助手在修改本仓库代码前，必须先完整阅读本文件，并遵守以下全部规则。**
> 公共能力清单见 [README.md](./README.md) 的「公共能力速查」章节；新增代码前先查阅，避免重复实现。

---

## 一、强制规则

### 1. 禁止重复建立同一用处的工具类，优先复用，没有再增加

**这是本规范的第一条硬性规则。**

- 新增任何工具类、枚举、常量类、注解、校验器、JSON 序列化器、通用 Service / Manager 之前，**必须先检索现有实现**，确认是否已有同用途能力。
- 必须优先检查以下位置：
  - `sa-base/src/main/java/net/lab1024/sa/base/common/util/`（`SmartXxxUtil` 系列工具类）
  - `sa-base/src/main/java/net/lab1024/sa/base/common/enumeration/`（`BaseEnum` 及公共枚举）
  - `sa-base/src/main/java/net/lab1024/sa/base/common/domain/`、`common/constant/`、`common/validator/`、`common/json/`
  - `sa-base/src/main/java/net/lab1024/sa/base/module/support/`（缓存、Redis、文件、字典、配置、消息、单号、脱敏、定时任务等公共组件）
  - 项目已引入的第三方库能力：Hutool、Apache Commons、Spring `BeanUtils`、Jackson 等
- 已有能力可满足需求时，**直接复用或扩展现有类的方法**，不得另起炉灶创建功能重叠的新类（例如已存在 `SmartStringUtil`，禁止再建 `StringUtil` / `StrUtils`；已存在 `SmartLocalDateUtil`，禁止再建 `DateUtil`；已存在 `SmartBeanUtil`，禁止再建 `BeanCopyUtil`）。
- 只有当现有实现确实无法满足需求，并且不适合扩展时，才允许新增；新增时必须在变更说明 / 提交信息中写明：
  1. 检索过哪些已有类；
  2. 为什么不能复用或扩展；
  3. 新类的职责边界。
- 新增工具类统一命名为 `SmartXxxUtil`，放在对应模块的 `util` 或所属 `support` 包下，方法优先设计为无状态 `static`；不得在工具类中保存业务状态或注入业务 Service。
- 发现已有工具类存在缺陷时，优先修复原类，而不是复制一份“新版本”。

### 2. 动手前先读 README 的公共能力清单

- 编码前先查看 [README.md](./README.md) 中的「公共能力速查」，确认可复用的工具类、枚举、常量、注解和支撑服务。
- 不确定某个能力是否已存在时，使用全局搜索确认后再编码。

### 3. 遵守四层架构与分包

- 统一采用 `controller → service → manager → dao` 四层结构。
- `controller` 只做参数接收、校验、调用 Service、返回 `ResponseDTO`，不写业务逻辑，不直接调用 Dao。
- `service` 负责业务编排与事务；通用逻辑下沉 `manager`；`dao` 只做数据访问。
- 领域对象放在 `domain` 下：`entity`（表映射）、`form`（入参）、`vo`（出参）、`dto`（内部传输）。接口不得直接暴露 `entity`。
- 模块内常量、枚举放在模块 `constant` 包；跨模块公共常量放 `sa-base` 的 `constant` 包。

### 4. 统一返回、错误码与异常

- 所有接口返回 `ResponseDTO<T>`；成功使用 `ResponseDTO.ok(...)`，失败使用 `ResponseDTO.error(...)` / `ResponseDTO.userErrorParam(...)`。
- 错误码使用 `ErrorCode` 体系（`SystemErrorCode`、`UserErrorCode`、`UnexpectedErrorCode`），禁止在业务代码中随意写裸数字错误码或直接返回 `null` 表示失败。
- 业务异常抛出 `BusinessException`，由 `GlobalExceptionHandler` 统一处理；禁止吞异常或只打印不处理。
- 入参对象使用 Jakarta Validation 注解并通过 `@Valid` 校验，校验提示使用中文且明确。

### 5. 枚举规范

- 业务枚举必须实现 `BaseEnum`，提供 `value` 与 `desc`，放在所属模块 `constant` 包。
- 枚举取值禁止魔法数字；前后端交互使用 `value`，展示使用 `desc`。
- 枚举工具优先使用 `SmartEnumUtil`；枚举字段校验使用 `@CheckEnum`；枚举 Swagger 说明使用 `@SchemaEnum`。

### 6. 登录、权限与安全

- 默认接口均需登录，由 `AdminInterceptor` 校验；仅确需匿名访问的接口才加 `@NoNeedLogin`。
- 涉及权限的接口必须声明权限标识（Sa-Token 注解 / 菜单权限），不得仅依赖前端隐藏按钮。
- 禁止在代码、配置文件、日志中硬编码或输出明文密码、密钥、Token；敏感字段输出使用 `@DataMasking`。
- 接口日志、操作日志使用项目已有的 `@OperateLog`、登录日志、数据变更记录能力，不自行重复实现。

### 7. 配置与依赖

- 配置写入对应环境的 YAML（`sa-base` 公共配置或 `sa-admin` 独有配置），通过 `@Value` / `@ConfigurationProperties` 读取，不在代码中写死环境相关参数。
- 不随意引入新依赖；确需引入时先确认现有依赖（Hutool、Commons、Spring、Jackson 等）是否已能实现。
- 不修改或删除与当前任务无关的配置、SQL 脚本和已有公共能力。

### 8. 代码质量与可维护性

- 遵循现有命名与注释风格，公共方法写清 Javadoc（用途、参数、返回值）。
- 禁止在业务代码中使用 `System.out.println`、`printStackTrace`；统一使用 `@Slf4j` 日志。
- 方法保持短小、职责单一；重复逻辑抽取到 `manager` 或既有工具类。
- 修改完成后必须保证可编译，并自测/核对受影响接口；涉及数据库变更时同步提供 SQL 脚本并说明执行顺序。

### 9. 每次修改完成后复核规范与 README

- 每次完成代码或配置修改后，必须检查本次改动是否影响了公共能力、目录结构、配置项、注解、枚举、接口约定或开发流程。
- 若存在影响，必须同步更新 [CODING_STANDARDS.md](./CODING_STANDARDS.md) 与 [README.md](./README.md) 中对应内容，保持文档与代码一致；确认无需更新时，在完成说明中简要说明原因。
- 新增公共工具类、枚举、支撑服务、注解或配置项时，必须同步补充到 README 的「公共能力速查」，避免后续重复实现。

### 10. 禁止 AI 自动提交

- **AI 助手禁止自动执行 `git commit`、`git push`、创建合并请求（MR / PR）、打标签等提交或发布操作。**
- AI 只负责修改工作区文件并说明变更内容；是否提交以及提交信息由用户自行决定。
- 如用户明确要求生成提交信息或提交命令，AI 可以给出建议文本或命令，但不得代为执行。

---

## 二、AI 修改代码前的检查清单

1. 是否已阅读本规范文件与 README 公共能力清单？
2. 所需工具 / 枚举 / 常量 / 服务是否已存在于 `sa-base`？能否直接复用或扩展原类？
3. 是否遵守四层架构、统一返回、统一异常、参数校验？
4. 新接口是否需要登录与权限标识？是否误加 `@NoNeedLogin`？
5. 是否引入魔法数字、重复代码、硬编码配置或敏感信息？
6. 是否补充 / 更新了必要的 SQL、枚举、字典、菜单权限配置？
7. 修改后是否编译通过并验证了相关功能？
8. 修改完成后是否检查并同步更新了规范文件与 README（或说明无需更新的原因）？
9. 是否遵守「禁止 AI 自动提交」，未执行任何 `git commit` / `git push` / 创建 PR 等操作？
