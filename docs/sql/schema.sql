-- =====================================================
-- 软件测试用例管理平台 数据库初始化脚本
-- 数据库版本: MySQL 8.0
-- 说明: 本脚本创建系统正式业务表，共17张；不包含历史迁移备份表
-- =====================================================

CREATE DATABASE IF NOT EXISTS `project_manage` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `project_manage`;

SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- 0. 清理旧表
-- =====================================================
DROP TABLE IF EXISTS `password_reset_request`;
DROP TABLE IF EXISTS `operation_log`;
DROP TABLE IF EXISTS `test_case_defect`;
DROP TABLE IF EXISTS `defect`;
DROP TABLE IF EXISTS `test_execution`;
DROP TABLE IF EXISTS `test_plan_case`;
DROP TABLE IF EXISTS `test_plan`;
DROP TABLE IF EXISTS `test_case_history`;
DROP TABLE IF EXISTS `test_case`;
DROP TABLE IF EXISTS `test_module`;
DROP TABLE IF EXISTS `requirement_test_case`;
DROP TABLE IF EXISTS `requirement`;
DROP TABLE IF EXISTS `project_member`;
DROP TABLE IF EXISTS `project`;
DROP TABLE IF EXISTS `sys_user_role`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_user`;

-- =====================================================
-- 1. 需求表 requirement
-- =====================================================
CREATE TABLE `requirement` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '需求ID',
    `project_id`  BIGINT       NOT NULL                COMMENT '所属项目ID',
    `req_key`     VARCHAR(50)  NOT NULL                COMMENT '需求编号（如 REQ-001）',
    `title`       VARCHAR(255) NOT NULL                COMMENT '需求标题',
    `description` TEXT                                 COMMENT '需求描述',
    `priority`    TINYINT(1)   NOT NULL DEFAULT 2      COMMENT '优先级：1=低，2=中，3=高，4=紧急',
    `status`      TINYINT(1)   NOT NULL DEFAULT 1      COMMENT '状态：1=草稿，2=进行中，3=已完成，4=已关闭',
    `owner_id`    BIGINT                                COMMENT '负责人ID',
    `created_by`  BIGINT       NOT NULL                COMMENT '创建人ID',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0      COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_req_key` (`project_id`, `req_key`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='需求表';

CREATE TABLE `requirement_test_case` (
    `id`             BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `requirement_id` BIGINT   NOT NULL                COMMENT '需求ID',
    `test_case_id`   BIGINT   NOT NULL                COMMENT '用例ID',
    `created_by`     BIGINT   NOT NULL                COMMENT '创建人ID',
    `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_requirement_case` (`requirement_id`, `test_case_id`),
    KEY `idx_requirement_id` (`requirement_id`),
    KEY `idx_test_case_id` (`test_case_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='需求与测试用例关联表';

-- =====================================================
-- 2. 用户表 sys_user
-- =====================================================

CREATE TABLE `sys_user` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT                  COMMENT '用户ID',
    `username`      VARCHAR(50)     NOT NULL                                 COMMENT '用户名（登录账号）',
    `password`      VARCHAR(255)    NOT NULL                                 COMMENT '密码（BCrypt加密）',
    `real_name`     VARCHAR(50)     NOT NULL DEFAULT ''                      COMMENT '真实姓名',
    `email`         VARCHAR(100)    NOT NULL DEFAULT ''                      COMMENT '邮箱',
    `phone`         VARCHAR(20)     NOT NULL DEFAULT ''                      COMMENT '手机号',
    `avatar`        VARCHAR(500)    NOT NULL DEFAULT ''                      COMMENT '头像URL',
    `status`        TINYINT(1)      NOT NULL DEFAULT 1                       COMMENT '状态：1=启用，0=禁用',
    `last_login_at` DATETIME                                                 COMMENT '最后登录时间',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP       COMMENT '创建时间',
    `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT(1)      NOT NULL DEFAULT 0                       COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';


-- =====================================================
-- 2. 角色表 sys_role
-- =====================================================

CREATE TABLE `sys_role` (
    `id`          BIGINT          NOT NULL AUTO_INCREMENT                    COMMENT '角色ID',
    `role_name`   VARCHAR(50)     NOT NULL                                   COMMENT '角色名称',
    `role_code`   VARCHAR(50)     NOT NULL                                   COMMENT '角色编码（如 ADMIN, TESTER, DEVELOPER）',
    `description` VARCHAR(255)    NOT NULL DEFAULT ''                        COMMENT '角色描述',
    `status`      TINYINT(1)      NOT NULL DEFAULT 1                         COMMENT '状态：1=启用，0=禁用',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP         COMMENT '创建时间',
    `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)      NOT NULL DEFAULT 0                         COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';


-- =====================================================
-- 3. 用户角色关联表 sys_user_role
-- =====================================================

CREATE TABLE `sys_user_role` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    `user_id`    BIGINT   NOT NULL                 COMMENT '用户ID（关联 sys_user.id）',
    `role_id`    BIGINT   NOT NULL                 COMMENT '角色ID（关联 sys_role.id）',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';


-- =====================================================
-- 4. 项目表 project
-- =====================================================

CREATE TABLE `project` (
    `id`          BIGINT          NOT NULL AUTO_INCREMENT                    COMMENT '项目ID',
    `name`        VARCHAR(100)    NOT NULL                                   COMMENT '项目名称',
    `code`        VARCHAR(50)     NOT NULL                                   COMMENT '项目编码（唯一标识）',
    `description` TEXT                                                       COMMENT '项目描述',
    `status`      TINYINT(1)      NOT NULL DEFAULT 1                         COMMENT '状态：1=进行中，2=已完成，0=已归档',
    `owner_id`    BIGINT          NOT NULL                                   COMMENT '项目负责人ID（关联 sys_user.id）',
    `start_date`  DATE                                                       COMMENT '项目开始日期',
    `end_date`    DATE                                                       COMMENT '项目结束日期',
    `created_by`  BIGINT          NOT NULL                                   COMMENT '创建人ID（关联 sys_user.id）',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP         COMMENT '创建时间',
    `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)      NOT NULL DEFAULT 0                         COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`),
    KEY `idx_owner_id` (`owner_id`),
    KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目表';


-- =====================================================
-- 5. 项目成员关联表 project_member
-- =====================================================

CREATE TABLE `project_member` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    `project_id` BIGINT      NOT NULL                 COMMENT '项目ID（关联 project.id）',
    `user_id`    BIGINT      NOT NULL                 COMMENT '用户ID（关联 sys_user.id）',
    `role`       VARCHAR(30) NOT NULL DEFAULT 'MEMBER' COMMENT '项目内角色：OWNER/TESTER/DEVELOPER/VIEWER',
    `joined_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_project_user` (`project_id`, `user_id`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目成员关联表';

-- 6. 测试模块表 test_module

CREATE TABLE `test_module` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '模块ID',
    `project_id` BIGINT       NOT NULL                 COMMENT '所属项目ID（关联 project.id）',
    `parent_id`  BIGINT       NOT NULL DEFAULT 0       COMMENT '父模块ID，0表示根节点',
    `name`       VARCHAR(100) NOT NULL                 COMMENT '模块名称',
    `sort_order` INT          NOT NULL DEFAULT 0       COMMENT '排序序号',
    `created_by` BIGINT       NOT NULL                 COMMENT '创建人ID（关联 sys_user.id）',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`    TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试模块表（用例目录树）';

-- 7. 测试用例表 test_case

CREATE TABLE `test_case` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '用例ID',
    `project_id`      BIGINT       NOT NULL                 COMMENT '所属项目ID（关联 project.id）',
    `module_id`       BIGINT       NOT NULL DEFAULT 0       COMMENT '所属模块ID（关联 test_module.id）',
    `case_no`         VARCHAR(50)  NOT NULL                 COMMENT '用例编号（如 TC-001）',
    `title`           VARCHAR(255) NOT NULL                 COMMENT '用例标题',
    `description`     TEXT                                  COMMENT '用例描述',
    `precondition`    TEXT                                  COMMENT '前置条件',
    `steps`           JSON                                  COMMENT '测试步骤（JSON数组）',
    `expected_result` TEXT                                  COMMENT '预期结果',
    `priority`        TINYINT(1)   NOT NULL DEFAULT 2       COMMENT '优先级：1=低，2=中，3=高，4=紧急',
    `case_type`       TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '用例类型：1=功能，2=性能，3=接口，4=UI',
    `status`          TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '状态：1=草稿，2=待评审，3=已通过，4=已废弃',
    `version`         VARCHAR(20)  NOT NULL DEFAULT 'V1.0'  COMMENT '用例版本号',
    `tags`            VARCHAR(500) NOT NULL DEFAULT ''      COMMENT '标签（逗号分隔）',
    `assigned_to`     BIGINT                                COMMENT '指派给（关联 sys_user.id）',
    `created_by`      BIGINT       NOT NULL                 COMMENT '创建人ID（关联 sys_user.id）',
    `updated_by`      BIGINT                                COMMENT '最后更新人ID（关联 sys_user.id）',
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_no` (`project_id`, `case_no`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_module_id` (`module_id`),
    KEY `idx_assigned_to` (`assigned_to`),
    KEY `idx_status` (`status`),
    KEY `idx_priority` (`priority`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试用例表';

-- 8. 测试用例版本历史表 test_case_history

CREATE TABLE `test_case_history` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '历史记录ID',
    `case_id`         BIGINT       NOT NULL                 COMMENT '用例ID（关联 test_case.id）',
    `version`         VARCHAR(20)  NOT NULL                 COMMENT '版本号',
    `title`           VARCHAR(255) NOT NULL                 COMMENT '用例标题快照',
    `steps`           JSON                                  COMMENT '测试步骤快照',
    `expected_result` TEXT                                  COMMENT '预期结果快照',
    `change_summary`  VARCHAR(500) NOT NULL DEFAULT ''      COMMENT '变更说明',
    `created_by`      BIGINT       NOT NULL                 COMMENT '操作人ID（关联 sys_user.id）',
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_case_id` (`case_id`),
    KEY `idx_version` (`case_id`, `version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试用例版本历史表';

-- 9. 测试计划表 test_plan

CREATE TABLE `test_plan` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '计划ID',
    `project_id`  BIGINT       NOT NULL                 COMMENT '所属项目ID（关联 project.id）',
    `name`        VARCHAR(100) NOT NULL                 COMMENT '计划名称',
    `description` TEXT                                  COMMENT '计划描述',
    `status`      TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '状态：1=未开始，2=进行中，3=已完成，4=已取消',
    `start_date`  DATE                                  COMMENT '计划开始日期',
    `end_date`    DATE                                  COMMENT '计划结束日期',
    `created_by`  BIGINT       NOT NULL                 COMMENT '创建人ID（关联 sys_user.id）',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试计划表';

-- 10. 执行记录表 test_execution

CREATE TABLE `test_execution` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '执行记录ID',
    `plan_id`       BIGINT                                COMMENT '所属计划ID（关联 test_plan.id，可为空）',
    `case_id`       BIGINT       NOT NULL                 COMMENT '测试用例ID（关联 test_case.id）',
    `project_id`    BIGINT       NOT NULL                 COMMENT '所属项目ID（关联 project.id）',
    `case_version`  VARCHAR(20)  NOT NULL DEFAULT ''      COMMENT '执行时的用例版本号',
    `result`        TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '执行结果：0=未执行，1=通过，2=失败，3=阻塞，4=跳过',
    `actual_result` TEXT                                  COMMENT '实际结果描述',
    `remark`        VARCHAR(500) NOT NULL DEFAULT ''      COMMENT '备注',
    `duration`      INT          NOT NULL DEFAULT 0       COMMENT '执行耗时（秒）',
    `executed_by`   BIGINT                                COMMENT '执行人ID（未执行可为空，已执行时关联 sys_user.id）',
    `executed_at`   DATETIME                              COMMENT '执行时间（未执行可为空）',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_case_id` (`case_id`),
    KEY `idx_plan_id` (`plan_id`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_executed_by` (`executed_by`),
    KEY `idx_result` (`result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试执行记录表';

-- 11. 缺陷表 defect

CREATE TABLE `defect` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '缺陷ID',
    `project_id`     BIGINT       NOT NULL                 COMMENT '所属项目ID（关联 project.id）',
    `defect_no`      VARCHAR(50)  NOT NULL                 COMMENT '缺陷编号（如 BUG-001）',
    `title`          VARCHAR(255) NOT NULL                 COMMENT '缺陷标题',
    `description`    TEXT                                  COMMENT '缺陷描述',
    `steps_to_repro` TEXT                                  COMMENT '复现步骤',
    `severity`       TINYINT(1)   NOT NULL DEFAULT 2       COMMENT '严重程度：1=轻微，2=一般，3=严重，4=致命',
    `priority`       TINYINT(1)   NOT NULL DEFAULT 2       COMMENT '优先级：1=低，2=中，3=高，4=紧急',
    `status`         TINYINT(1)   NOT NULL DEFAULT 1       COMMENT '缺陷状态：1=新建，2=处理中，3=已修复，4=已关闭，5=已拒绝，6=重新打开',
    `case_id`        BIGINT                                COMMENT '关联用例ID（关联 test_case.id）',
    `execution_id`   BIGINT                                COMMENT '关联执行记录ID（关联 test_execution.id）',
    `assigned_to`    BIGINT                                COMMENT '指派给（关联 sys_user.id）',
    `reported_by`    BIGINT       NOT NULL                 COMMENT '报告人ID（关联 sys_user.id）',
    `fixed_by`       BIGINT                                COMMENT '修复人ID（关联 sys_user.id）',
    `fixed_at`       DATETIME                              COMMENT '修复时间',
    `closed_at`      DATETIME                              COMMENT '关闭时间',
    `environment`    VARCHAR(100) NOT NULL DEFAULT ''      COMMENT '发现环境（dev/test/staging）',
    `attachments`    JSON                                  COMMENT '附件列表（JSON数组）',
    `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`        TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '逻辑删除：0=未删除，1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_defect_no` (`project_id`, `defect_no`),
    KEY `idx_project_id` (`project_id`),
    KEY `idx_case_id` (`case_id`),
    KEY `idx_execution_id` (`execution_id`),
    KEY `idx_assigned_to` (`assigned_to`),
    KEY `idx_status` (`status`),
    KEY `idx_severity` (`severity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='缺陷表';

-- 12. 测试用例与缺陷关联表 test_case_defect

CREATE TABLE `test_case_defect` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    `case_id`    BIGINT   NOT NULL                 COMMENT '用例ID（关联 test_case.id）',
    `defect_id`  BIGINT   NOT NULL                 COMMENT '缺陷ID（关联 defect.id）',
    `created_by` BIGINT   NOT NULL                 COMMENT '操作人ID（关联 sys_user.id）',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_defect` (`case_id`, `defect_id`),
    KEY `idx_case_id` (`case_id`),
    KEY `idx_defect_id` (`defect_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试用例与缺陷关联表';

-- 13. 测试计划与用例关联表 test_plan_case

CREATE TABLE `test_plan_case` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT  COMMENT '主键ID',
    `plan_id`    BIGINT   NOT NULL                 COMMENT '计划ID（关联 test_plan.id）',
    `case_id`    BIGINT   NOT NULL                 COMMENT '用例ID（关联 test_case.id）',
    `sort_order` INT      NOT NULL DEFAULT 0       COMMENT '排序序号',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_plan_case` (`plan_id`, `case_id`),
    KEY `idx_plan_id` (`plan_id`),
    KEY `idx_case_id` (`case_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试计划与用例关联表';

-- 14. 操作日志表 operation_log

CREATE TABLE `operation_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '日志ID',
    `user_id`     BIGINT       NOT NULL                 COMMENT '操作人ID（关联 sys_user.id）',
    `username`    VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作人用户名',
    `module`      VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作模块（如 test_case/defect）',
    `action`      VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作类型（CREATE/UPDATE/DELETE）',
    `target_id`   BIGINT                                COMMENT '操作目标ID',
    `target_name` VARCHAR(255) NOT NULL DEFAULT ''      COMMENT '操作目标名称',
    `content`     TEXT                                  COMMENT '操作详情（JSON）',
    `ip`          VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作IP',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_module_action` (`module`, `action`),
    KEY `idx_target_id` (`target_id`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- 15. 密码重置申请表 password_reset_request
CREATE TABLE `password_reset_request` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '申请ID',
    `username`    VARCHAR(50)  NOT NULL                COMMENT '申请人用户名',
    `real_name`   VARCHAR(50)  NOT NULL DEFAULT ''     COMMENT '申请人真实姓名',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0=待处理，1=已处理',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    `handled_at`  DATETIME                             COMMENT '处理时间',
    `handled_by`  BIGINT                               COMMENT '处理人ID',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='密码重置申请表';

-- 初始化角色数据
INSERT INTO `sys_role` (`role_name`, `role_code`, `description`) VALUES
('超级管理员', 'ADMIN',     '系统超级管理员，拥有所有权限'),
('测试工程师', 'TESTER',    '负责编写和执行测试用例'),
('开发工程师', 'DEVELOPER', '负责查看用例和处理缺陷'),
('观察者',     'VIEWER',    '只读权限，仅可查看');

-- 初始化管理员账号（密码 Admin@123 的BCrypt值）
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `email`, `status`) VALUES
('admin', '$2a$10$7JB720yubVSOfMSKHFbFxe9NUSBKCmudBcPDLPBUGNBa9HBH9BFdi', '超级管理员', 'admin@example.com', 1);

-- 绑定管理员角色
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

SET FOREIGN_KEY_CHECKS = 1;

