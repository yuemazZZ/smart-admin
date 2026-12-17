# AI 协作入口

在 `smart-admin-api-java17-springboot3` 内进行任何开发、修改或评审前，请先完整阅读：

- [CODING_STANDARDS.md](CODING_STANDARDS.md) — 开发规范（必须遵守）
- [README.md](README.md) — 项目说明与公共能力速查

首条硬性规则：**禁止重复建立同一用处的工具类、枚举等，优先复用已有公共能力，没有再新增。**

同时必须遵守：

- 每次修改完成后，检查并同步更新 `CODING_STANDARDS.md` 和 `README.md`（确认无需更新时说明原因）。
- **禁止 AI 自动提交**：不得自动执行 `git commit`、`git push`、创建 PR/MR 等操作。
