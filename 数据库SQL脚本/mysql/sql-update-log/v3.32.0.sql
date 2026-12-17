-- ----------------------------
-- 员工表增加用户类型：1 后台用户 2 散户
-- ----------------------------
ALTER TABLE `t_employee`
  ADD COLUMN `user_type` tinyint(0) NOT NULL DEFAULT 1 COMMENT '用户类型: 1 后台用户 2 散户' AFTER `employee_uid`,
  ADD INDEX `idx_user_type`(`user_type`) USING BTREE;
