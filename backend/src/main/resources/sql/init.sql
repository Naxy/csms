-- CSMS 数据库初始化脚本
-- 执行前请先创建数据库：CREATE DATABASE csms DEFAULT CHARACTER SET utf8mb4;

USE csms;

-- ==================== 订单表 ====================
CREATE TABLE IF NOT EXISTS `orders` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_no`         VARCHAR(32)  NOT NULL                COMMENT '订单编号',
    `user_id`          BIGINT       NOT NULL                COMMENT '用户ID',
    `username`         VARCHAR(64)  NOT NULL                COMMENT '用户名',
    `receiver_name`    VARCHAR(64)  NOT NULL                COMMENT '收货人',
    `receiver_phone`   VARCHAR(20)  NOT NULL                COMMENT '收货电话',
    `receiver_address` VARCHAR(256) NOT NULL                COMMENT '收货地址',
    `product_info`     TEXT         NOT NULL                COMMENT '商品信息（JSON）',
    `total_amount`     DECIMAL(10,2) NOT NULL               COMMENT '订单总金额',
    `status`           VARCHAR(32)  NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态',
    `tracking_no`      VARCHAR(64)                          COMMENT '物流单号',
    `shipping_company` VARCHAR(64)                          COMMENT '物流公司',
    `remark`           VARCHAR(512)                         COMMENT '备注',
    `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`          TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ==================== 工单表 ====================
CREATE TABLE IF NOT EXISTS `tickets` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT,
    `ticket_no`        VARCHAR(32)  NOT NULL                COMMENT '工单编号',
    `order_id`         BIGINT                               COMMENT '关联订单ID',
    `order_no`         VARCHAR(32)                          COMMENT '关联订单编号',
    `user_id`          BIGINT       NOT NULL                COMMENT '提交用户ID',
    `username`         VARCHAR(64)  NOT NULL                COMMENT '用户名',
    `title`            VARCHAR(128) NOT NULL                COMMENT '工单标题',
    `description`      TEXT         NOT NULL                COMMENT '工单描述',
    `type`             VARCHAR(32)  NOT NULL DEFAULT 'OTHER' COMMENT '类型: REFUND/LOGISTICS/QUALITY/OTHER',
    `priority`         VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM' COMMENT '优先级: LOW/MEDIUM/HIGH/URGENT',
    `status`           VARCHAR(32)  NOT NULL DEFAULT 'OPEN' COMMENT '状态: OPEN/IN_PROGRESS/RESOLVED/CLOSED',
    `assigned_to`      BIGINT                               COMMENT '分配给客服ID',
    `assigned_to_name` VARCHAR(64)                          COMMENT '分配给客服名称',
    `resolution`       TEXT                                 COMMENT '解决方案',
    `session_id`       VARCHAR(64)                          COMMENT '关联会话ID',
    `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`          TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ticket_no` (`ticket_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_assigned_to` (`assigned_to`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单表';

-- ==================== 会话表 ====================
CREATE TABLE IF NOT EXISTS `chat_sessions` (
    `id`              VARCHAR(64)  NOT NULL                 COMMENT '会话ID（UUID）',
    `user_id`         BIGINT       NOT NULL                 COMMENT '用户ID',
    `username`        VARCHAR(64)  NOT NULL                 COMMENT '用户名',
    `status`          VARCHAR(32)  NOT NULL DEFAULT 'AI_SERVING' COMMENT 'AI_SERVING/HUMAN_SERVING/CLOSED',
    `agent_id`        BIGINT                                COMMENT '接管客服ID',
    `agent_name`      VARCHAR(64)                           COMMENT '接管客服名称',
    `last_message`    VARCHAR(256)                          COMMENT '最后一条消息摘要',
    `last_message_at` DATETIME                              COMMENT '最后消息时间',
    `unread_count`    INT          NOT NULL DEFAULT 0       COMMENT '未读消息数（客服视角）',
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_last_message_at` (`last_message_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天会话表';

-- ==================== 消息表 ====================
CREATE TABLE IF NOT EXISTS `chat_messages` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `session_id`   VARCHAR(64)  NOT NULL                   COMMENT '会话ID',
    `role`         VARCHAR(16)  NOT NULL                   COMMENT 'USER/AI/AGENT/SYSTEM',
    `sender_id`    BIGINT                                  COMMENT '发送者ID',
    `sender_name`  VARCHAR(64)                             COMMENT '发送者名称',
    `content`      TEXT         NOT NULL                   COMMENT '消息内容',
    `message_type` VARCHAR(16)  NOT NULL DEFAULT 'TEXT'    COMMENT 'TEXT/IMAGE/SYSTEM',
    `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `deleted`      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_session_id` (`session_id`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息表';

-- ==================== 示例数据 ====================

-- 测试订单
INSERT INTO `orders` (`order_no`,`user_id`,`username`,`receiver_name`,`receiver_phone`,
                       `receiver_address`,`product_info`,`total_amount`,`status`,
                       `tracking_no`,`shipping_company`) VALUES
('ORD-20240601-00001', 1001, '张三', '张三', '13800138001',
 '北京市朝阳区某街道100号', '[{"name":"iPhone 15 Pro","qty":1,"price":8999}]',
 8999.00, 'SHIPPED', 'SF1234567890', '顺丰快递'),
('ORD-20240602-00002', 1001, '张三', '张三', '13800138001',
 '北京市朝阳区某街道100号', '[{"name":"AirPods Pro","qty":2,"price":1799}]',
 3598.00, 'PAID', NULL, NULL),
('ORD-20240603-00003', 1002, '李四', '李四', '13900139002',
 '上海市浦东新区张江高科技园区', '[{"name":"MacBook Pro 14寸","qty":1,"price":14999}]',
 14999.00, 'COMPLETED', 'YT9876543210', '圆通快递'),
('ORD-20240604-00004', 1002, '李四', '李四', '13900139002',
 '上海市浦东新区张江高科技园区', '[{"name":"机械键盘","qty":1,"price":599}]',
 599.00, 'PENDING_PAYMENT', NULL, NULL),
('ORD-20240605-00005', 1003, '王五', '王五', '13700137003',
 '广州市天河区珠江新城', '[{"name":"运动耳机","qty":1,"price":299}]',
 299.00, 'REFUNDING', NULL, NULL);

-- 测试工单
INSERT INTO `tickets` (`ticket_no`,`order_id`,`order_no`,`user_id`,`username`,
                        `title`,`description`,`type`,`priority`,`status`) VALUES
('TKT-20240601-00001', 1, 'ORD-20240601-00001', 1001, '张三',
 '手机发货后一直未更新物流', '订单 ORD-20240601-00001 已发货3天，物流信息一直显示"已揽件"，请核查',
 'LOGISTICS', 'HIGH', 'IN_PROGRESS'),
('TKT-20240602-00002', 5, 'ORD-20240605-00005', 1003, '王五',
 '申请退款 - 耳机音质问题', '购买的运动耳机左耳声音明显小于右耳，属于质量问题，申请退款',
 'REFUND', 'MEDIUM', 'OPEN');
