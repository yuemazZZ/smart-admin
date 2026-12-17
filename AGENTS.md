# 仓库 AI 协作规范

本文件供所有 AI 助手自动读取，适用于整个 `smart-admin` 仓库。

**每次会话开始、每次修改代码之前，必须先完整阅读并遵守：**

- 后端开发规范：[smart-admin-api-java17-springboot3/CODING_STANDARDS.md](smart-admin-api-java17-springboot3/CODING_STANDARDS.md)
- 后端能力说明：[smart-admin-api-java17-springboot3/README.md](smart-admin-api-java17-springboot3/README.md)

其中第一条硬性规则为：**禁止重复建立同一用处的工具类、枚举等公共能力，必须先检索并优先复用 `sa-base` 中已有实现，确实没有再新增。**

其他强制要求：

- 每次修改完成后，检查并同步更新 `CODING_STANDARDS.md` 和 `README.md`（确认无需更新时说明原因）。
- **禁止 AI 自动提交**：不得自动执行 `git commit`、`git push`、创建 PR/MR 等操作，由用户自行决定提交。
