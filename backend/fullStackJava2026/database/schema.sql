-- OpenPath MySQL Schema (Multi-Language Resource Variants + Performance Indexes)

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    role VARCHAR(120) NOT NULL DEFAULT 'LEARNER',
    preferred_language VARCHAR(16) DEFAULT 'en',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS learning_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    contributor_id INT NOT NULL,
    title VARCHAR(255) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    description TEXT,
    level VARCHAR(20) NOT NULL,
    duration_minutes INT NOT NULL DEFAULT 15,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW',
    accessibility_verified BOOLEAN NOT NULL DEFAULT FALSE,
    sr_captions_or_transcript BOOLEAN NOT NULL DEFAULT FALSE,
    sr_keyboard_navigation BOOLEAN NOT NULL DEFAULT FALSE,
    sr_alt_text BOOLEAN NOT NULL DEFAULT FALSE,
    sr_readable_contrast BOOLEAN NOT NULL DEFAULT FALSE,
    sr_accessible_format BOOLEAN NOT NULL DEFAULT FALSE,
    view_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_resources_contributor FOREIGN KEY (contributor_id) REFERENCES users (id),
    INDEX idx_resources_level (level),
    INDEX idx_resources_topic (topic),
    INDEX idx_resources_status (status),
    INDEX idx_resources_contributor_id (contributor_id),
    INDEX idx_resources_status_level (status, level)
);

CREATE TABLE IF NOT EXISTS resource_language_variants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resource_id BIGINT NOT NULL,
    language_code VARCHAR(16) NOT NULL,
    url VARCHAR(1000) NOT NULL,
    file_size_mb DOUBLE NOT NULL DEFAULT 0.0,
    format VARCHAR(20) NOT NULL,
    low_bandwidth BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_variants_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
    CONSTRAINT uk_variant_resource_lang UNIQUE (resource_id, language_code),
    INDEX idx_variants_language_code (language_code),
    INDEX idx_variants_format (format),
    INDEX idx_variants_resource_id (resource_id),
    INDEX idx_variants_lang_lb (language_code, low_bandwidth),
    INDEX idx_variants_lang_size (language_code, file_size_mb)
);

CREATE TABLE IF NOT EXISTS accessibility_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resource_id BIGINT NOT NULL,
    reviewer_id INT NOT NULL,
    decision VARCHAR(30) NOT NULL,
    vr_captions_or_transcript BOOLEAN NOT NULL DEFAULT FALSE,
    vr_keyboard_navigation BOOLEAN NOT NULL DEFAULT FALSE,
    vr_alt_text BOOLEAN NOT NULL DEFAULT FALSE,
    vr_readable_contrast BOOLEAN NOT NULL DEFAULT FALSE,
    vr_accessible_format BOOLEAN NOT NULL DEFAULT FALSE,
    comments TEXT,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reviews_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (id),
    INDEX idx_reviews_resource_id (resource_id),
    INDEX idx_reviews_reviewer_id (reviewer_id)
);

CREATE TABLE IF NOT EXISTS learning_paths (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    creator_id INT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    topic VARCHAR(120),
    language VARCHAR(16) NOT NULL DEFAULT 'en',
    level VARCHAR(20) NOT NULL DEFAULT 'BEGINNER',
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_paths_creator FOREIGN KEY (creator_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS path_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    learning_path_id BIGINT NOT NULL,
    resource_id BIGINT NOT NULL,
    sequence_no INT NOT NULL,
    prerequisite_sequence_no INT NULL,
    CONSTRAINT fk_path_items_path FOREIGN KEY (learning_path_id) REFERENCES learning_paths (id) ON DELETE CASCADE,
    CONSTRAINT fk_path_items_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id)
);

CREATE TABLE IF NOT EXISTS enrollments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    learner_id INT NOT NULL,
    learning_path_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED',
    enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_enrollments_learner FOREIGN KEY (learner_id) REFERENCES users (id),
    CONSTRAINT fk_enrollments_path FOREIGN KEY (learning_path_id) REFERENCES learning_paths (id) ON DELETE CASCADE,
    CONSTRAINT uk_enrollment_learner_path UNIQUE (learner_id, learning_path_id),
    INDEX idx_enrollments_learner_id (learner_id),
    INDEX idx_enrollments_path_id (learning_path_id)
);

CREATE TABLE IF NOT EXISTS progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    learner_id INT NULL,
    path_item_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_progress_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollments (id) ON DELETE CASCADE,
    CONSTRAINT fk_progress_learner FOREIGN KEY (learner_id) REFERENCES users (id),
    CONSTRAINT fk_progress_path_item FOREIGN KEY (path_item_id) REFERENCES path_items (id) ON DELETE CASCADE,
    CONSTRAINT uk_progress_enrollment_item UNIQUE (enrollment_id, path_item_id),
    INDEX idx_progress_learner_id (learner_id),
    INDEX idx_progress_enrollment_id (enrollment_id)
);

CREATE TABLE IF NOT EXISTS bookmarks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    learner_id INT NOT NULL,
    resource_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookmarks_learner FOREIGN KEY (learner_id) REFERENCES users (id),
    CONSTRAINT fk_bookmarks_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
    CONSTRAINT uk_bookmark_learner_resource UNIQUE (learner_id, resource_id),
    INDEX idx_bookmarks_learner_id (learner_id),
    INDEX idx_bookmarks_resource_id (resource_id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(40) DEFAULT 'INFO',
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id)
);
