-- =====================================================================
-- 二次开发新增表（第 1 周设计，第 2 周接入）
-- 风格与 schema.sql 保持一致：主键 id BIGINT 自增、全表带 create_time、
-- H2 / MySQL 通用，不含建库语句
-- =====================================================================

DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS equipment_maintain;

-- ---------------------------------------------------------------------
-- 16. 角色表（替代 sys_user.role 单字段）
-- ---------------------------------------------------------------------
CREATE TABLE sys_role (
    id          BIGINT      PRIMARY KEY AUTO_INCREMENT,
    role_code   VARCHAR(20) NOT NULL,
    role_name   VARCHAR(50) NOT NULL,
    remark      VARCHAR(200),
    status      TINYINT     NOT NULL DEFAULT 1,
    create_time DATETIME    NOT NULL
);
CREATE UNIQUE INDEX uk_role_code ON sys_role (role_code);

-- ---------------------------------------------------------------------
-- 17. 账号角色关联表
-- ---------------------------------------------------------------------
CREATE TABLE sys_user_role (
    id          BIGINT   PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL,
    role_id     BIGINT   NOT NULL,
    create_time DATETIME NOT NULL
);
CREATE UNIQUE INDEX uk_user_role ON sys_user_role (user_id, role_id);
CREATE INDEX idx_user_role_role ON sys_user_role (role_id);

-- ---------------------------------------------------------------------
-- 18. 器械维护记录表（保存后回写 equipment.next_maintain）
-- ---------------------------------------------------------------------
CREATE TABLE equipment_maintain (
    id             BIGINT       PRIMARY KEY AUTO_INCREMENT,
    equipment_id   BIGINT       NOT NULL,
    maintain_date  DATE         NOT NULL,
    maintain_type  VARCHAR(20)  NOT NULL DEFAULT 'ROUTINE',
    content        VARCHAR(500),
    cost           DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    operator       VARCHAR(50),
    next_date      DATE,
    create_time    DATETIME     NOT NULL
);
CREATE INDEX idx_maintain_equipment ON equipment_maintain (equipment_id);
CREATE INDEX idx_maintain_next_date ON equipment_maintain (next_date);

-- ---------------------------------------------------------------------
-- 初始数据：三个角色
-- ---------------------------------------------------------------------
INSERT INTO sys_role (role_code, role_name, remark, status, create_time) VALUES
    ('ADMIN', '管理员', '全部权限', 1, CURRENT_TIMESTAMP),
    ('FRONT', '前台', '会员、办卡、预约与签到', 1, CURRENT_TIMESTAMP),
    ('COACH', '教练', '查看本人排课与学员名单', 1, CURRENT_TIMESTAMP);

-- ---------------------------------------------------------------------
-- 迁移说明（第 2 周执行，暂不启用）
-- 1) 把 sys_user.role 的字符串值写入 sys_role，得到 role_id；
-- 2) 为每个账号插入 sys_user_role 记录；
-- 3) 校验无误后再删除 sys_user.role 字段，避免一次性改动不可回退。
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- 第 2 周补充：器械下次保养日期（维护记录回写目标）
-- 上游 equipment 表没有这一列，需要单独加
-- ---------------------------------------------------------------------
ALTER TABLE equipment ADD COLUMN next_maintain DATE;
