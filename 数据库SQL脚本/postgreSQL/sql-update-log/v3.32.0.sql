-- ----------------------------
-- 员工表增加用户类型：1 后台用户 2 散户
-- ----------------------------
ALTER TABLE public.t_employee
  ADD COLUMN user_type smallint NOT NULL DEFAULT 1;

COMMENT ON COLUMN public.t_employee.user_type IS '用户类型: 1 后台用户 2 散户';

CREATE INDEX idx_user_type ON public.t_employee (user_type);
