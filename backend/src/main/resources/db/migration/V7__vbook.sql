-- 纸质书成色评估。不改已有商品的五档成色，书的 A-E 记在旁边。

CREATE TABLE book_assessments (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    seller_id       BIGINT NOT NULL,
    book_kind       VARCHAR(16) NOT NULL COMMENT 'TEXTBOOK / PROFESSIONAL / LITERATURE / LEISURE',
    title           VARCHAR(30) NULL,
    status          VARCHAR(16) NOT NULL COMMENT 'QUEUED / RUNNING / DONE / NEED_RETAKE / FAILED',
    grade           CHAR(1) NULL COMMENT 'A-E，低置信或需补拍时为空',
    confidence      INT NULL COMMENT '0-100',
    low_confidence  TINYINT(1) NOT NULL DEFAULT 0,
    grade_capped    TINYINT(1) NOT NULL DEFAULT 0,
    cap_reason      VARCHAR(80) NULL,
    blank_page      TINYINT(1) NOT NULL DEFAULT 0,
    model_version   VARCHAR(64) NULL,
    hint            VARCHAR(200) NULL,
    inspected_by    BIGINT NULL,
    inspected_at    DATETIME(3) NULL,
    inspect_note    VARCHAR(100) NULL,
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    finished_at     DATETIME(3) NULL,
    KEY idx_book_assess_seller (seller_id, id),
    KEY idx_book_assess_status (status, id),
    CONSTRAINT fk_book_assess_seller FOREIGN KEY (seller_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='纸质书成色评估';

CREATE TABLE book_assessment_photos (
    assessment_id  BIGINT NOT NULL,
    file_id        VARCHAR(64) NOT NULL,
    role           VARCHAR(16) NOT NULL COMMENT 'COVER / SPINE / INNER / COPYRIGHT',
    sort           INT NOT NULL,
    PRIMARY KEY (assessment_id, role),
    UNIQUE KEY uk_book_photo_file (assessment_id, file_id),
    CONSTRAINT fk_book_photo_assess FOREIGN KEY (assessment_id) REFERENCES book_assessments (id),
    CONSTRAINT fk_book_photo_file FOREIGN KEY (file_id) REFERENCES stored_files (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评估用照片';

CREATE TABLE book_defects (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id  BIGINT NOT NULL,
    file_id        VARCHAR(64) NOT NULL,
    defect_type    VARCHAR(24) NOT NULL,
    x              INT NOT NULL COMMENT '左上角，千分比 0-1000',
    y              INT NOT NULL,
    width          INT NOT NULL,
    height         INT NOT NULL,
    KEY idx_book_defects_assess (assessment_id),
    CONSTRAINT fk_book_defect_assess FOREIGN KEY (assessment_id) REFERENCES book_assessments (id),
    CONSTRAINT fk_book_defect_file FOREIGN KEY (file_id) REFERENCES stored_files (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='瑕疵框';

CREATE TABLE book_listings (
    goods_id        BIGINT PRIMARY KEY,
    assessment_id   BIGINT NOT NULL,
    book_kind       VARCHAR(16) NOT NULL,
    edition         VARCHAR(40) NULL,
    isbn            VARCHAR(13) NULL,
    grade           CHAR(1) NOT NULL,
    grade_source    VARCHAR(24) NOT NULL COMMENT 'MODEL_CONFIRMED / SELLER_REPORTED',
    disclaimer      VARCHAR(40) NOT NULL,
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_book_listing_assess (assessment_id),
    CONSTRAINT fk_book_listing_goods FOREIGN KEY (goods_id) REFERENCES goods (id),
    CONSTRAINT fk_book_listing_assess FOREIGN KEY (assessment_id) REFERENCES book_assessments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='已发布的纸质书';

CREATE TABLE book_snapshots (
    order_id       BIGINT PRIMARY KEY,
    goods_id       BIGINT NOT NULL,
    assessment_id  BIGINT NOT NULL,
    grade          CHAR(1) NOT NULL,
    grade_source   VARCHAR(24) NOT NULL,
    book_kind      VARCHAR(16) NOT NULL,
    edition        VARCHAR(40) NULL,
    isbn           VARCHAR(13) NULL,
    photos_json    JSON NOT NULL,
    defects_json   JSON NOT NULL,
    frozen_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_book_snapshots_goods (goods_id),
    CONSTRAINT fk_book_snap_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_book_snap_goods FOREIGN KEY (goods_id) REFERENCES goods (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='交接完成时冻结的成色声明';

CREATE TABLE book_disputes (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id     BIGINT NOT NULL,
    opener_id    BIGINT NOT NULL,
    description  VARCHAR(300) NOT NULL,
    suggestion   VARCHAR(16) NOT NULL COMMENT 'MATCH / MISMATCH / INSUFFICIENT',
    basis        VARCHAR(200) NOT NULL,
    created_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_book_dispute_order (order_id),
    CONSTRAINT fk_book_dispute_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_book_dispute_opener FOREIGN KEY (opener_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成色异议，只给建议';

CREATE TABLE book_dispute_files (
    dispute_id  BIGINT NOT NULL,
    file_id     VARCHAR(64) NOT NULL,
    sort        INT NOT NULL,
    PRIMARY KEY (dispute_id, sort),
    CONSTRAINT fk_book_dfile_dispute FOREIGN KEY (dispute_id) REFERENCES book_disputes (id),
    CONSTRAINT fk_book_dfile_file FOREIGN KEY (file_id) REFERENCES stored_files (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成色异议补充照片';
