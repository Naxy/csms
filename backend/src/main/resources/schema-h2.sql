-- H2 兼容建表脚本（去除 MySQL 专有语法）

CREATE TABLE IF NOT EXISTS orders (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    order_no         VARCHAR(32)   NOT NULL,
    user_id          BIGINT        NOT NULL,
    username         VARCHAR(64)   NOT NULL,
    receiver_name    VARCHAR(64)   NOT NULL,
    receiver_phone   VARCHAR(20)   NOT NULL,
    receiver_address VARCHAR(256)  NOT NULL,
    product_info     TEXT          NOT NULL,
    total_amount     DECIMAL(10,2) NOT NULL,
    status           VARCHAR(32)   NOT NULL DEFAULT 'PENDING_PAYMENT',
    tracking_no      VARCHAR(64),
    shipping_company VARCHAR(64),
    remark           VARCHAR(512),
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted          TINYINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_order_no UNIQUE (order_no)
);

CREATE TABLE IF NOT EXISTS tickets (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    ticket_no        VARCHAR(32)  NOT NULL,
    order_id         BIGINT,
    order_no         VARCHAR(32),
    user_id          BIGINT       NOT NULL,
    username         VARCHAR(64)  NOT NULL,
    title            VARCHAR(128) NOT NULL,
    description      TEXT         NOT NULL,
    type             VARCHAR(32)  NOT NULL DEFAULT 'OTHER',
    priority         VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    status           VARCHAR(32)  NOT NULL DEFAULT 'OPEN',
    assigned_to      BIGINT,
    assigned_to_name VARCHAR(64),
    resolution       TEXT,
    session_id       VARCHAR(64),
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted          TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_ticket_no UNIQUE (ticket_no)
);

CREATE TABLE IF NOT EXISTS chat_sessions (
    id              VARCHAR(64)  NOT NULL,
    user_id         BIGINT       NOT NULL,
    username        VARCHAR(64)  NOT NULL,
    status          VARCHAR(32)  NOT NULL DEFAULT 'AI_SERVING',
    agent_id        BIGINT,
    agent_name      VARCHAR(64),
    last_message    VARCHAR(256),
    last_message_at DATETIME,
    unread_count    INT          NOT NULL DEFAULT 0,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS chat_messages (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    session_id   VARCHAR(64) NOT NULL,
    role         VARCHAR(16) NOT NULL,
    sender_id    BIGINT,
    sender_name  VARCHAR(64),
    content      TEXT        NOT NULL,
    message_type VARCHAR(16) NOT NULL DEFAULT 'TEXT',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);
