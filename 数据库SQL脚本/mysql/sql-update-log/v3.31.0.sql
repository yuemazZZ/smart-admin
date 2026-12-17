-- ----------------------------
-- 业务表主键改为雪花算法（应用端生成，IdType.ASSIGN_ID）
-- 说明：
--   1. 仅调整 sa-admin 业务模块相关表：类目、商品、OA、通知公告；
--   2. 系统表、支撑表仍保持数据库自增主键；
--   3. 执行前请先备份数据库；已有数据无需迁移，后续新增数据由应用生成雪花ID；
--   4. 主键及关联字段统一为 bigint，避免雪花ID超出 int 范围。
-- ----------------------------

ALTER TABLE `t_category`
  MODIFY COLUMN `category_id` bigint(0) NOT NULL COMMENT '分类id',
  MODIFY COLUMN `parent_id` bigint(0) NOT NULL COMMENT '父级id';

ALTER TABLE `t_goods`
  MODIFY COLUMN `goods_id` bigint(0) NOT NULL,
  MODIFY COLUMN `category_id` bigint(0) NOT NULL COMMENT '商品类目';

ALTER TABLE `t_notice`
  MODIFY COLUMN `notice_id` bigint(0) NOT NULL;

ALTER TABLE `t_notice_type`
  MODIFY COLUMN `notice_type_id` bigint(0) NOT NULL COMMENT '通知类型';

ALTER TABLE `t_oa_bank`
  MODIFY COLUMN `bank_id` bigint(0) NOT NULL COMMENT '银行信息ID';

ALTER TABLE `t_oa_enterprise`
  MODIFY COLUMN `enterprise_id` bigint(0) NOT NULL COMMENT '企业ID';

ALTER TABLE `t_oa_enterprise_employee`
  MODIFY COLUMN `enterprise_employee_id` bigint(0) NOT NULL COMMENT '主键ID',
  MODIFY COLUMN `enterprise_id` bigint(0) NOT NULL COMMENT '企业ID',
  MODIFY COLUMN `employee_id` bigint(0) NOT NULL COMMENT '员工ID';

ALTER TABLE `t_oa_invoice`
  MODIFY COLUMN `invoice_id` bigint(0) NOT NULL COMMENT '发票信息ID';
