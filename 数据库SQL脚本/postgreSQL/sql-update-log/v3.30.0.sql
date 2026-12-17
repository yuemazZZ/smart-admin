-- ============================================================
-- SmartAdmin PostgreSQL 升级脚本
-- 由 MySQL 升级脚本转换生成，请按版本号从小到大顺序执行
-- ============================================================

ALTER TABLE public.t_dict_data ADD COLUMN data_style varchar(500);
COMMENT ON COLUMN public.t_dict_data.data_style IS '字典项样式';
