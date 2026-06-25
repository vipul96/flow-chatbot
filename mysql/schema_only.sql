-- =============================================================================
-- Flow Chatbot - MySQL Schema Only (no seed data)
-- =============================================================================
-- Use this for schema migrations; use flow_chatbot.sql for full setup.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS flow_chatbot
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE flow_chatbot;

CREATE TABLE IF NOT EXISTS flow_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    version INT NOT NULL DEFAULT 1,
    root_node_code VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS flow_node (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    message_template TEXT,
    config JSON,
    CONSTRAINT fk_flow_node_flow FOREIGN KEY (flow_id) REFERENCES flow_definition(id),
    UNIQUE KEY uk_flow_node (flow_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS flow_transition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    from_node_code VARCHAR(100) NOT NULL,
    to_node_code VARCHAR(100) NOT NULL,
    trigger_type VARCHAR(50) NOT NULL,
    trigger_value VARCHAR(100),
    CONSTRAINT fk_flow_transition_flow FOREIGN KEY (flow_id) REFERENCES flow_definition(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS intent_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    patterns JSON NOT NULL,
    target_flow_code VARCHAR(100) NOT NULL,
    target_node_code VARCHAR(100),
    ack_message TEXT,
    priority INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_message_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    content TEXT,
    node_code VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
