CREATE TABLE IF NOT EXISTS flow_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    version INT NOT NULL DEFAULT 1,
    root_node_code VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS flow_node (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    message_template TEXT,
    config JSON,
    CONSTRAINT fk_flow_node_flow FOREIGN KEY (flow_id) REFERENCES flow_definition(id)
);

CREATE TABLE IF NOT EXISTS flow_transition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    from_node_code VARCHAR(100) NOT NULL,
    to_node_code VARCHAR(100) NOT NULL,
    trigger_type VARCHAR(50) NOT NULL,
    trigger_value VARCHAR(100),
    CONSTRAINT fk_flow_transition_flow FOREIGN KEY (flow_id) REFERENCES flow_definition(id)
);

CREATE TABLE IF NOT EXISTS chat_message_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    content TEXT,
    node_code VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS analytics_event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    event_key VARCHAR(255),
    event_value TEXT,
    flow_code VARCHAR(100),
    language VARCHAR(10),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_analytics_type (event_type),
    KEY idx_analytics_created (created_at)
);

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
);
