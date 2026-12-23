-- 0 为平台 FAQ，正数为目录 SPU。只有明确发布的版本有效，不回溯历史版本。
CREATE TABLE ai_reference_release (
    spu_id BIGINT UNSIGNED NOT NULL,
    current_version INT UNSIGNED NOT NULL,
    PRIMARY KEY (spu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ai_reference_chapter (
    spu_id BIGINT UNSIGNED NOT NULL,
    revision INT UNSIGNED NOT NULL,
    section VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    approval_number VARCHAR(100) NOT NULL,
    source_label VARCHAR(120) NOT NULL,
    body TEXT NOT NULL,
    review_state ENUM('DRAFT','APPROVED','WITHDRAWN') NOT NULL DEFAULT 'DRAFT',
    reviewer_ref VARCHAR(64) NOT NULL,
    reviewed_at DATETIME(3),
    valid_from DATETIME(3) NOT NULL,
    valid_until DATETIME(3) NOT NULL,
    reviewed_digest CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    PRIMARY KEY (spu_id,revision,section)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
