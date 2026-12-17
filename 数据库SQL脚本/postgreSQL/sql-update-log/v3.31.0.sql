-- ----------------------------
-- 业务表主键改为雪花算法（应用端生成，IdType.ASSIGN_ID）
-- 说明：
--   1. 仅调整 sa-admin 业务模块相关表：类目、商品、OA、通知公告；
--   2. 系统表、支撑表仍保持数据库自增主键；
--   3. 执行前请先备份数据库；已有数据无需迁移，后续新增数据由应用生成雪花ID；
--   4. 主键及关联字段统一为 bigint，避免雪花ID超出 integer 范围。
-- ----------------------------

ALTER TABLE public.t_category ALTER COLUMN category_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_category ALTER COLUMN category_id TYPE bigint;
ALTER TABLE public.t_category ALTER COLUMN parent_id TYPE bigint;

ALTER TABLE public.t_goods ALTER COLUMN goods_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_goods ALTER COLUMN goods_id TYPE bigint;
ALTER TABLE public.t_goods ALTER COLUMN category_id TYPE bigint;

ALTER TABLE public.t_notice ALTER COLUMN notice_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_notice ALTER COLUMN notice_id TYPE bigint;

ALTER TABLE public.t_notice_type ALTER COLUMN notice_type_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_notice_type ALTER COLUMN notice_type_id TYPE bigint;

ALTER TABLE public.t_oa_bank ALTER COLUMN bank_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_oa_bank ALTER COLUMN bank_id TYPE bigint;

ALTER TABLE public.t_oa_enterprise ALTER COLUMN enterprise_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_oa_enterprise ALTER COLUMN enterprise_id TYPE bigint;

ALTER TABLE public.t_oa_enterprise_employee ALTER COLUMN enterprise_employee_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_oa_enterprise_employee ALTER COLUMN enterprise_employee_id TYPE bigint;
ALTER TABLE public.t_oa_enterprise_employee ALTER COLUMN enterprise_id TYPE bigint USING enterprise_id::bigint;
ALTER TABLE public.t_oa_enterprise_employee ALTER COLUMN employee_id TYPE bigint USING employee_id::bigint;

ALTER TABLE public.t_oa_invoice ALTER COLUMN invoice_id DROP IDENTITY IF EXISTS;
ALTER TABLE public.t_oa_invoice ALTER COLUMN invoice_id TYPE bigint;
