-- 校园身份白名单、模拟发票、模拟配送。名单为空时业务代码不拦截。

CREATE TABLE campus_whitelist (
    id                 BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_no_hash    CHAR(64) NOT NULL,
    student_no_masked  VARCHAR(20) NOT NULL,
    name               VARCHAR(20) NULL,
    college            VARCHAR(40) NULL,
    status             VARCHAR(8) NOT NULL COMMENT 'ACTIVE / LEFT',
    imported_by        BIGINT NOT NULL,
    created_at         DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at         DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_whitelist_student (student_no_hash),
    KEY idx_whitelist_status (status, id),
    CONSTRAINT fk_whitelist_admin FOREIGN KEY (imported_by) REFERENCES admins (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='校园身份白名单';

CREATE TABLE mock_invoices (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id      BIGINT NOT NULL,
    invoice_no    VARCHAR(32) NOT NULL,
    goods_title   VARCHAR(30) NOT NULL,
    amount        INT NOT NULL,
    tax_no        VARCHAR(20) NOT NULL,
    issuer_name   VARCHAR(40) NOT NULL,
    status        VARCHAR(8) NOT NULL COMMENT 'ISSUED / VOID',
    disclaimer    VARCHAR(80) NOT NULL,
    issued_at     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    voided_at     DATETIME(3) NULL,
    UNIQUE KEY uk_mock_invoice_order (order_id),
    UNIQUE KEY uk_mock_invoice_no (invoice_no),
    CONSTRAINT fk_mock_invoice_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟发票';

CREATE TABLE order_shipments (
    order_id      BIGINT PRIMARY KEY,
    tracking_no   VARCHAR(32) NOT NULL,
    status        VARCHAR(16) NOT NULL COMMENT 'PICKED_UP / IN_TRANSIT / DELIVERED',
    disclaimer    VARCHAR(80) NOT NULL,
    created_by    BIGINT NOT NULL,
    created_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_shipment_tracking (tracking_no),
    CONSTRAINT fk_shipment_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_shipment_user FOREIGN KEY (created_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟配送';
