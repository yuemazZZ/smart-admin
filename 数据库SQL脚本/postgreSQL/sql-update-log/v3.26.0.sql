-- ============================================================
-- SmartAdmin PostgreSQL 升级脚本
-- 由 MySQL 升级脚本转换生成，请按版本号从小到大顺序执行
-- ============================================================

ALTER TABLE public.t_operate_log ADD COLUMN response text;
COMMENT ON COLUMN public.t_operate_log.response IS '返回结果';
