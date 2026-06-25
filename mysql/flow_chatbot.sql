-- =============================================================================
-- Flow Chatbot - MySQL Setup Script
-- =============================================================================
-- Database  : flow_chatbot
-- User      : chatbot / chatbot (Docker default)
-- Usage     : mysql -u root -p < mysql/flow_chatbot.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS flow_chatbot
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE flow_chatbot;

-- Optional: create application user (skip if using Docker compose)
-- CREATE USER IF NOT EXISTS 'chatbot'@'%' IDENTIFIED BY 'chatbot';
-- GRANT ALL PRIVILEGES ON flow_chatbot.* TO 'chatbot'@'%';
-- FLUSH PRIVILEGES;

-- -----------------------------------------------------------------------------
-- Drop tables (clean install)
-- -----------------------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS analytics_event;
DROP TABLE IF EXISTS chat_message_log;
DROP TABLE IF EXISTS intent_definition;
DROP TABLE IF EXISTS flow_transition;
DROP TABLE IF EXISTS flow_node;
DROP TABLE IF EXISTS flow_definition;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- Schema
-- -----------------------------------------------------------------------------

CREATE TABLE flow_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    version INT NOT NULL DEFAULT 1,
    root_node_code VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE flow_node (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL COMMENT 'MENU, INPUT, CONFIRM, ACTION, BRANCH, MESSAGE, END, SWITCH_FLOW',
    message_template TEXT COMMENT 'Plain text or JSON {"en":"...","hi":"...","ta":"..."}',
    config JSON COMMENT 'Node-specific configuration (options, validators, action keys)',
    CONSTRAINT fk_flow_node_flow FOREIGN KEY (flow_id) REFERENCES flow_definition(id),
    UNIQUE KEY uk_flow_node (flow_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE flow_transition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flow_id BIGINT NOT NULL,
    from_node_code VARCHAR(100) NOT NULL,
    to_node_code VARCHAR(100) NOT NULL,
    trigger_type VARCHAR(50) NOT NULL COMMENT 'AUTO, OPTION, CONFIRM_YES, CONFIRM_NO, INPUT_VALID, ACTION_SUCCESS, ACTION_FAILURE, CONDITION_TRUE, CONDITION_FALSE',
    trigger_value VARCHAR(100),
    CONSTRAINT fk_flow_transition_flow FOREIGN KEY (flow_id) REFERENCES flow_definition(id),
    KEY idx_transition_from (flow_id, from_node_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE intent_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    patterns JSON NOT NULL COMMENT '{"en":["phrase"],"hi":["वाक्य"],"ta":["சொற்கள்"]}',
    target_flow_code VARCHAR(100) NOT NULL,
    target_node_code VARCHAR(100) COMMENT 'Optional specific node; uses flow root if NULL',
    ack_message TEXT COMMENT 'Plain text or multilingual JSON',
    priority INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE chat_message_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    direction VARCHAR(20) NOT NULL COMMENT 'INBOUND or OUTBOUND',
    content TEXT,
    node_code VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_session (session_id),
    KEY idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE analytics_event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(50) NOT NULL COMMENT 'INTENT_MATCHED, UNKNOWN_INTENT, MENU_SELECTION, FLOW_COMPLETED, RATING, SESSION_STARTED',
    event_key VARCHAR(255),
    event_value TEXT,
    flow_code VARCHAR(100),
    language VARCHAR(10),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_analytics_type (event_type),
    KEY idx_analytics_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- Seed: Flow definitions
-- -----------------------------------------------------------------------------
INSERT INTO flow_definition (id, code, name, version, root_node_code, is_active) VALUES
(1, 'MAIN_MENU', 'Main Menu', 1, 'MAIN_WELCOME', TRUE),
(2, 'REQUEST_DOCUMENTS', 'Request Documents', 1, 'DOC_TYPE_MENU', TRUE),
(3, 'POLICY_DOCUMENT', 'Policy Document Request', 1, 'SEARCH_METHOD', TRUE),
(4, 'SESSION_WRAP_UP', 'Session Wrap Up', 1, 'CONTINUE_PROMPT', TRUE);

-- -----------------------------------------------------------------------------
-- Seed: MAIN_MENU nodes
-- -----------------------------------------------------------------------------
INSERT INTO flow_node (flow_id, code, type, message_template, config) VALUES
(1, 'MAIN_WELCOME', 'MENU',
 '{"en":"Hi! How can I help you today?","hi":"नमस्ते! मैं आपकी कैसे मदद कर सकता हूँ?","ta":"வணக்கம்! நான் உங்களுக்கு எப்படி உதவலாம்?"}',
 '{"options":[{"id":"REQUEST_DOCS","label":{"en":"Request Documents","hi":"दस्तावेज़ का अनुरोध","ta":"ஆவணம் கோரல்"}},{"id":"LOCATE_US","label":{"en":"Locate Us","hi":"हमें खोजें","ta":"எங்களை கண்டுபிடி"}},{"id":"CLAIM","label":{"en":"Claim","hi":"क्लेम","ta":"க்ளைம்"}},{"id":"TELECONSULT","label":{"en":"Teleconsultation","hi":"टेलीकंसल्टेशन","ta":"டெலிகன்சல்ட்"}}],"retryMessage":{"en":"Please choose a valid option.","hi":"कृपया एक मान्य विकल्प चुनें।","ta":"சரியான விருப்பத்தைத் தேர்ந்தெடுக்கவும்."}}'),
(1, 'SWITCH_REQUEST_DOCS', 'SWITCH_FLOW',
 '{"en":"Connecting to document services...","hi":"दस्तावेज़ सेवा से जोड़ रहे हैं...","ta":"ஆவண சேவையுடன் இணைக்கிறது..."}',
 '{"switchFlowCode":"REQUEST_DOCUMENTS"}'),
(1, 'LOCATE_US_MSG', 'MESSAGE',
 '{"en":"Locate Us: Visit https://example.com/locate for nearest branch.","hi":"हमें खोजें: नजदीकी शाखा के लिए https://example.com/locate देखें।","ta":"எங்களை கண்டுபிடி: அருகிலுள்ள கிளைக்கு https://example.com/locate ஐப் பாருங்கள்."}',
 NULL),
(1, 'CLAIM_MSG', 'MESSAGE',
 '{"en":"Claim: Please call 1800-XXX-XXXX or visit the claims portal.","hi":"क्लेम: कृपया 1800-XXX-XXXX पर कॉल करें या क्लेम पोर्टल पर जाएँ।","ta":"க்ளைம்: 1800-XXX-XXXX ஐ அழைக்கவும் அல்லது க்ளைம் போர்டலைப் பாருங்கள்."}',
 NULL),
(1, 'TELECONSULT_MSG', 'MESSAGE',
 '{"en":"Teleconsultation: Book at https://example.com/teleconsult","hi":"टेलीकंसल्टेशन: https://example.com/teleconsult पर बुक करें।","ta":"டெலிகன்சல்ட்: https://example.com/teleconsult இல் பதிவு செய்யவும்."}',
 NULL),
(1, 'MAIN_END', 'END',
 '{"en":"Thank you. Have a great day!","hi":"धन्यवाद। आपका दिन शुभ हो!","ta":"நன்றி. நல்ல நாள்!"}',
 NULL);

INSERT INTO flow_transition (flow_id, from_node_code, to_node_code, trigger_type, trigger_value) VALUES
(1, 'MAIN_WELCOME', 'SWITCH_REQUEST_DOCS', 'OPTION', 'REQUEST_DOCS'),
(1, 'MAIN_WELCOME', 'LOCATE_US_MSG', 'OPTION', 'LOCATE_US'),
(1, 'MAIN_WELCOME', 'CLAIM_MSG', 'OPTION', 'CLAIM'),
(1, 'MAIN_WELCOME', 'TELECONSULT_MSG', 'OPTION', 'TELECONSULT'),
(1, 'LOCATE_US_MSG', 'MAIN_END', 'AUTO', NULL),
(1, 'CLAIM_MSG', 'MAIN_END', 'AUTO', NULL),
(1, 'TELECONSULT_MSG', 'MAIN_END', 'AUTO', NULL);

-- -----------------------------------------------------------------------------
-- Seed: REQUEST_DOCUMENTS nodes
-- -----------------------------------------------------------------------------
INSERT INTO flow_node (flow_id, code, type, message_template, config) VALUES
(2, 'DOC_TYPE_MENU', 'MENU',
 '{"en":"Which document would you like?","hi":"आप कौन सा दस्तावेज़ चाहते हैं?","ta":"எந்த ஆவணம் வேண்டும்?"}',
 '{"options":[{"id":"POLICY_DOC","label":{"en":"Policy Document","hi":"पॉलिसी दस्तावेज़","ta":"பாலிசி ஆவணம்"}},{"id":"ID_CARD","label":{"en":"Request ID Card","hi":"आईडी कार्ड अनुरोध","ta":"அடையாள அட்டை கோரல்"}},{"id":"CERT_80D","label":{"en":"Request 80D Certificate","hi":"80D प्रमाणपत्र","ta":"80D சான்றிதழ்"}}],"retryMessage":{"en":"Please select a document type.","hi":"कृपया दस्तावेज़ का प्रकार चुनें।","ta":"ஆவண வகையைத் தேர்ந்தெடுக்கவும்."}}'),
(2, 'SWITCH_POLICY', 'SWITCH_FLOW',
 '{"en":"Starting policy document flow...","hi":"पॉलिसी दस्तावेज़ प्रक्रिया शुरू हो रही है...","ta":"பாலிசி ஆவண நடைமுறை தொடங்குகிறது..."}',
 '{"switchFlowCode":"POLICY_DOCUMENT"}'),
(2, 'ID_CARD_MSG', 'MESSAGE',
 '{"en":"ID Card request received. Our team will contact you shortly.","hi":"आईडी कार्ड अनुरोध प्राप्त हुआ। हमारी टीम जल्द संपर्क करेगी।","ta":"அடையாள அட்டை கோரிக்கை பெறப்பட்டது. எங்கள் குழு விரைவில் தொடர்பு கொள்ளும்."}',
 NULL),
(2, 'CERT_80D_MSG', 'MESSAGE',
 '{"en":"80D Certificate request received. You will receive it via email within 48 hours.","hi":"80D प्रमाणपत्र अनुरोध प्राप्त हुआ। आपको 48 घंटों में ईमेल मिलेगा।","ta":"80D சான்றிதழ் கோரிக்கை பெறப்பட்டது. 48 மணி நேரத்தில் மின்னஞ்சல் வரும்."}',
 NULL),
(2, 'REQ_DOCS_END', 'END',
 '{"en":"Thank you!","hi":"धन्यवाद!","ta":"நன்றி!"}',
 NULL);

INSERT INTO flow_transition (flow_id, from_node_code, to_node_code, trigger_type, trigger_value) VALUES
(2, 'DOC_TYPE_MENU', 'SWITCH_POLICY', 'OPTION', 'POLICY_DOC'),
(2, 'DOC_TYPE_MENU', 'ID_CARD_MSG', 'OPTION', 'ID_CARD'),
(2, 'DOC_TYPE_MENU', 'CERT_80D_MSG', 'OPTION', 'CERT_80D'),
(2, 'ID_CARD_MSG', 'REQ_DOCS_END', 'AUTO', NULL),
(2, 'CERT_80D_MSG', 'REQ_DOCS_END', 'AUTO', NULL);

-- -----------------------------------------------------------------------------
-- Seed: POLICY_DOCUMENT nodes
-- -----------------------------------------------------------------------------
INSERT INTO flow_node (flow_id, code, type, message_template, config) VALUES
(3, 'SEARCH_METHOD', 'MENU',
 '{"en":"How would you like to search?","hi":"आप कैसे खोजना चाहते हैं?","ta":"எப்படி தேட விரும்புகிறீர்கள்?"}',
 '{"options":[{"id":"POLICY_NO","label":{"en":"Policy Number","hi":"पॉलिसी नंबर","ta":"பாலிசி எண்"}},{"id":"MOBILE","label":{"en":"Mobile Number","hi":"मोबाइल नंबर","ta":"மொபைல் எண்"}}],"retryMessage":{"en":"Select Policy Number or Mobile Number.","hi":"पॉलिसी नंबर या मोबाइल नंबर चुनें।","ta":"பாலிசி எண் அல்லது மொபைல் எண்ணைத் தேர்ந்தெடுக்கவும்."}}'),
(3, 'ENTER_MOBILE', 'INPUT',
 '{"en":"Please enter your mobile number.","hi":"कृपया अपना मोबाइल नंबर दर्ज करें।","ta":"உங்கள் மொபைல் எண்ணை உள்ளிடவும்."}',
 '{"inputType":"MOBILE","contextKey":"mobileNumber"}'),
(3, 'CONFIRM_REGISTERED', 'CONFIRM',
 '{"en":"Is {{mobileNumber}} your registered mobile number?","hi":"क्या {{mobileNumber}} आपका पंजीकृत मोबाइल नंबर है?","ta":"{{mobileNumber}} உங்கள் பதிவு செய்யப்பட்ட மொபைல் எண்ணா?"}',
 '{"contextKey":"registeredMobile"}'),
(3, 'ENTER_REGISTERED_MOBILE', 'INPUT',
 '{"en":"Please enter your registered mobile number.","hi":"कृपया अपना पंजीकृत मोबाइल नंबर दर्ज करें।","ta":"பதிவு செய்யப்பட்ட மொபைல் எண்ணை உள்ளிடவும்."}',
 '{"inputType":"MOBILE","contextKey":"mobileNumber"}'),
(3, 'SEND_OTP', 'ACTION',
 '{"en":"Sending OTP to your mobile number...","hi":"आपके मोबाइल नंबर पर OTP भेजा जा रहा है...","ta":"உங்கள் மொபைல் எண்ணுக்கு OTP அனுப்பப்படுகிறது..."}',
 '{"actionKey":"SEND_OTP"}'),
(3, 'ENTER_OTP', 'INPUT',
 '{"en":"Please enter the 6-digit OTP sent to your mobile. (Demo OTP: 123456)","hi":"कृपया 6 अंकों का OTP दर्ज करें। (डेमो OTP: 123456)","ta":"6 இலக்க OTP ஐ உள்ளிடவும். (டெமோ OTP: 123456)"}',
 '{"inputType":"OTP","contextKey":"enteredOtp"}'),
(3, 'VALIDATE_OTP', 'ACTION', 'Validating OTP...', '{"actionKey":"VALIDATE_OTP"}'),
(3, 'BRANCH_OTP', 'BRANCH', 'Checking OTP...', '{"conditionKey":"otpValid"}'),
(3, 'INVALID_OTP', 'MESSAGE', 'Invalid OTP. Please try again later.', NULL),
(3, 'FETCH_POLICIES', 'ACTION', 'Fetching policies linked to your mobile number...', '{"actionKey":"FETCH_POLICIES_BY_MOBILE"}'),
(3, 'SELECT_POLICY', 'MENU', 'Select a policy number:', '{"retryMessage":"Please select a valid policy."}'),
(3, 'RETURN_DOC_MOBILE', 'ACTION', 'Preparing your policy document...', '{"actionKey":"RETURN_POLICY_DOCUMENT"}'),
(3, 'END_MOBILE', 'END', 'Your policy document is ready.', NULL),
(3, 'ENTER_POLICY', 'INPUT', 'Please enter your Policy Number.', '{"inputType":"POLICY_NUMBER","contextKey":"policyNumber"}'),
(3, 'ENTER_DOB', 'INPUT', 'Please enter registered insured DOB (DD-MM-YYYY).', '{"inputType":"DATE","contextKey":"insuredDob"}'),
(3, 'VALIDATE_POLICY', 'ACTION', 'Validating policy details...', '{"actionKey":"VALIDATE_POLICY_DOB"}'),
(3, 'BRANCH_POLICY', 'BRANCH', 'Checking policy...', '{"conditionKey":"policyValid"}'),
(3, 'POLICY_INVALID', 'MESSAGE', 'Policy number or DOB is invalid. Please try again.', NULL),
(3, 'RETURN_DOC_POLICY', 'ACTION', 'Your policy document is ready for download.', '{"actionKey":"RETURN_POLICY_DOCUMENT"}'),
(3, 'CONFIRM_WHATSAPP', 'CONFIRM', 'Would you like the Policy Document on WhatsApp?', '{"contextKey":"shareOnWhatsapp"}'),
(3, 'SEND_OTP_WA', 'ACTION', 'Sending OTP to your registered mobile/email...', '{"actionKey":"SEND_OTP"}'),
(3, 'ENTER_OTP_WA', 'INPUT', 'Please enter the OTP to confirm WhatsApp sharing. (Demo OTP: 123456)', '{"inputType":"OTP","contextKey":"enteredOtp"}'),
(3, 'VALIDATE_OTP_WA', 'ACTION', 'Validating OTP...', '{"actionKey":"VALIDATE_OTP"}'),
(3, 'BRANCH_OTP_WA', 'BRANCH', 'Checking OTP...', '{"conditionKey":"otpValid"}'),
(3, 'SHARE_WHATSAPP', 'ACTION', 'Sharing policy document on WhatsApp...', '{"actionKey":"SHARE_ON_WHATSAPP"}'),
(3, 'END_WHATSAPP', 'END', 'Policy document shared on WhatsApp successfully.', NULL),
(3, 'END_NO_WHATSAPP', 'END', 'Process completed. Thank you!', NULL),
(3, 'END_INVALID_OTP', 'END', 'Session ended due to invalid OTP.', NULL),
(3, 'END_POLICY_INVALID', 'END', 'Session ended. Please start again.', NULL);

INSERT INTO flow_transition (flow_id, from_node_code, to_node_code, trigger_type, trigger_value) VALUES
(3, 'SEARCH_METHOD', 'ENTER_MOBILE', 'OPTION', 'MOBILE'),
(3, 'SEARCH_METHOD', 'ENTER_POLICY', 'OPTION', 'POLICY_NO'),
(3, 'ENTER_MOBILE', 'CONFIRM_REGISTERED', 'INPUT_VALID', NULL),
(3, 'CONFIRM_REGISTERED', 'FETCH_POLICIES', 'CONFIRM_YES', NULL),
(3, 'CONFIRM_REGISTERED', 'ENTER_REGISTERED_MOBILE', 'CONFIRM_NO', NULL),
(3, 'ENTER_REGISTERED_MOBILE', 'SEND_OTP', 'INPUT_VALID', NULL),
(3, 'SEND_OTP', 'ENTER_OTP', 'ACTION_SUCCESS', NULL),
(3, 'ENTER_OTP', 'VALIDATE_OTP', 'INPUT_VALID', NULL),
(3, 'VALIDATE_OTP', 'BRANCH_OTP', 'ACTION_SUCCESS', NULL),
(3, 'VALIDATE_OTP', 'INVALID_OTP', 'ACTION_FAILURE', NULL),
(3, 'BRANCH_OTP', 'FETCH_POLICIES', 'CONDITION_TRUE', NULL),
(3, 'BRANCH_OTP', 'INVALID_OTP', 'CONDITION_FALSE', NULL),
(3, 'INVALID_OTP', 'END_INVALID_OTP', 'AUTO', NULL),
(3, 'FETCH_POLICIES', 'SELECT_POLICY', 'ACTION_SUCCESS', NULL),
(3, 'SELECT_POLICY', 'RETURN_DOC_MOBILE', 'OPTION', 'SELECTED'),
(3, 'RETURN_DOC_MOBILE', 'END_MOBILE', 'ACTION_SUCCESS', NULL),
(3, 'ENTER_POLICY', 'ENTER_DOB', 'INPUT_VALID', NULL),
(3, 'ENTER_DOB', 'VALIDATE_POLICY', 'INPUT_VALID', NULL),
(3, 'VALIDATE_POLICY', 'BRANCH_POLICY', 'ACTION_SUCCESS', NULL),
(3, 'VALIDATE_POLICY', 'POLICY_INVALID', 'ACTION_FAILURE', NULL),
(3, 'BRANCH_POLICY', 'RETURN_DOC_POLICY', 'CONDITION_TRUE', NULL),
(3, 'BRANCH_POLICY', 'POLICY_INVALID', 'CONDITION_FALSE', NULL),
(3, 'POLICY_INVALID', 'END_POLICY_INVALID', 'AUTO', NULL),
(3, 'RETURN_DOC_POLICY', 'CONFIRM_WHATSAPP', 'ACTION_SUCCESS', NULL),
(3, 'CONFIRM_WHATSAPP', 'SEND_OTP_WA', 'CONFIRM_YES', NULL),
(3, 'CONFIRM_WHATSAPP', 'END_NO_WHATSAPP', 'CONFIRM_NO', NULL),
(3, 'SEND_OTP_WA', 'ENTER_OTP_WA', 'ACTION_SUCCESS', NULL),
(3, 'ENTER_OTP_WA', 'VALIDATE_OTP_WA', 'INPUT_VALID', NULL),
(3, 'VALIDATE_OTP_WA', 'BRANCH_OTP_WA', 'ACTION_SUCCESS', NULL),
(3, 'VALIDATE_OTP_WA', 'INVALID_OTP', 'ACTION_FAILURE', NULL),
(3, 'BRANCH_OTP_WA', 'SHARE_WHATSAPP', 'CONDITION_TRUE', NULL),
(3, 'BRANCH_OTP_WA', 'INVALID_OTP', 'CONDITION_FALSE', NULL),
(3, 'SHARE_WHATSAPP', 'END_WHATSAPP', 'ACTION_SUCCESS', NULL);

-- SESSION_WRAP_UP nodes
INSERT INTO flow_node (flow_id, code, type, message_template, config) VALUES
(4, 'CONTINUE_PROMPT', 'CONFIRM',
 '{"en":"Would you like to continue with something else?","hi":"क्या आप कुछ और जारी रखना चाहते हैं?","ta":"வேறு ஏதாவது தொடர விரும்புகிறீர்களா?"}',
 '{"contextKey":"continueSession"}'),
(4, 'CONTINUE_TO_MAIN', 'SWITCH_FLOW',
 '{"en":"Taking you back to the main menu...","hi":"आपको मुख्य मेनू पर ले जा रहे हैं...","ta":"முதன்மை மெனுவுக்கு அழைத்துச் செல்கிறோம்..."}',
 '{"switchFlowCode":"MAIN_MENU"}'),
(4, 'RATING_PROMPT', 'MENU',
 '{"en":"Please rate your experience (1 = Poor, 5 = Excellent):","hi":"कृपया अपना अनुभव रेट करें (1 = खराब, 5 = उत्कृष्ट):","ta":"உங்கள் அனுபவத்தை மதிப்பிடுங்கள் (1 = மோசம், 5 = சிறந்தது):"}',
 '{"options":[{"id":"RATING_1","label":{"en":"1 - Poor","hi":"1 - खराब","ta":"1 - மோசம்"}},{"id":"RATING_2","label":{"en":"2 - Fair","hi":"2 - ठीक","ta":"2 - சராசரி"}},{"id":"RATING_3","label":{"en":"3 - Good","hi":"3 - अच्छा","ta":"3 - நல்லது"}},{"id":"RATING_4","label":{"en":"4 - Very Good","hi":"4 - बहुत अच्छा","ta":"4 - மிக நல்லது"}},{"id":"RATING_5","label":{"en":"5 - Excellent","hi":"5 - उत्कृष्ट","ta":"5 - சிறந்தது"}}],"retryMessage":{"en":"Please select a rating from 1 to 5.","hi":"कृपया 1 से 5 के बीच रेटिंग चुनें।","ta":"1 முதல் 5 வரை மதிப்பீடு தேர்ந்தெடுக்கவும்."}}'),
(4, 'SESSION_END', 'END',
 '{"en":"Thank you for your feedback. Have a great day!","hi":"आपके फीडबैक के लिए धन्यवाद। आपका दिन शुभ हो!","ta":"உங்கள் கருத்துக்கு நன்றி. நல்ல நாள்!"}',
 NULL);

INSERT INTO flow_transition (flow_id, from_node_code, to_node_code, trigger_type, trigger_value) VALUES
(4, 'CONTINUE_PROMPT', 'CONTINUE_TO_MAIN', 'CONFIRM_YES', NULL),
(4, 'CONTINUE_PROMPT', 'RATING_PROMPT', 'CONFIRM_NO', NULL),
(4, 'RATING_PROMPT', 'SESSION_END', 'OPTION', 'RATING_1'),
(4, 'RATING_PROMPT', 'SESSION_END', 'OPTION', 'RATING_2'),
(4, 'RATING_PROMPT', 'SESSION_END', 'OPTION', 'RATING_3'),
(4, 'RATING_PROMPT', 'SESSION_END', 'OPTION', 'RATING_4'),
(4, 'RATING_PROMPT', 'SESSION_END', 'OPTION', 'RATING_5');

-- -----------------------------------------------------------------------------
-- Seed: Intent definitions (multilingual)
-- -----------------------------------------------------------------------------
INSERT INTO intent_definition (code, name, patterns, target_flow_code, target_node_code, ack_message, priority, is_active) VALUES
('POLICY_DOCUMENT', 'Policy Document Download',
 '{"en":["policy document","download policy","download my policy","my policy document","policy download","want policy","need policy copy"],"hi":["पॉलिसी दस्तावेज़","पॉलिसी डाउनलोड","मेरी पॉलिसी डाउनलोड","पॉलिसी चाहिए","पॉलिसी कॉपी"],"ta":["பாலிசி ஆவணம்","பாலிசி பதிவிறக்க","என் பாலிசி வேண்டும்","பாலிசி டாகுமெண்ட்"]}',
 'POLICY_DOCUMENT', 'SEARCH_METHOD',
 '{"en":"Sure, I can help you download your policy document.","hi":"ज़रूर, मैं आपकी पॉलिसी दस्तावेज़ डाउनलोड में मदद कर सकता हूँ।","ta":"நிச்சயமாக, உங்கள் பாலிசி ஆவணத்தை பதிவிறக்க நான் உதவுகிறேன்."}',
 100, TRUE),

('REQUEST_DOCUMENTS', 'Request Documents',
 '{"en":["request document","download document","need document","send document"],"hi":["दस्तावेज़ चाहिए","दस्तावेज़ डाउनलोड","दस्तावेज़ अनुरोध"],"ta":["ஆவணம் வேண்டும்","ஆவணம் பதிவிறக்க","ஆவணம் கோரல்"]}',
 'REQUEST_DOCUMENTS', NULL,
 '{"en":"I can help you request documents.","hi":"मैं दस्तावेज़ अनुरोध में मदद कर सकता हूँ।","ta":"ஆவணம் கோர நான் உதவுகிறேன்."}',
 60, TRUE),

('ID_CARD', 'Request ID Card',
 '{"en":["id card","identity card","request id"],"hi":["आईडी कार्ड","पहचान पत्र"],"ta":["அடையாள அட்டை","ஐடி கார்டு"]}',
 'REQUEST_DOCUMENTS', 'ID_CARD_MSG',
 '{"en":"Let me help you with your ID card request.","hi":"मैं आपके आईडी कार्ड अनुरोध में मदद करता हूँ।","ta":"அடையாள அட்டை கோரிக்கையில் நான் உதவுகிறேன்."}',
 90, TRUE),

('CERT_80D', '80D Certificate',
 '{"en":["80d certificate","80d","tax certificate"],"hi":["80d प्रमाणपत्र","टैक्स प्रमाणपत्र"],"ta":["80d சான்றிதழ்","வரி சான்றிதழ்"]}',
 'REQUEST_DOCUMENTS', 'CERT_80D_MSG',
 '{"en":"I can help you request your 80D certificate.","hi":"मैं 80D प्रमाणपत्र अनुरोध में मदद कर सकता हूँ।","ta":"80D சான்றிதழ் கோர நான் உதவுகிறேன்."}',
 90, TRUE),

('LOCATE_US', 'Locate Branch',
 '{"en":["locate us","find branch","nearest branch","hospital location","where are you"],"hi":["शाखा खोजें","नजदीकी शाखा","हॉस्पिटल कहाँ है"],"ta":["கிளை கண்டுபிடி","அருகிலுள்ள கிளை","மருத்துவமனை எங்கே"]}',
 'MAIN_MENU', 'LOCATE_US_MSG',
 '{"en":"Here is our location information.","hi":"यह हमारी लोकेशन जानकारी है।","ta":"இது எங்கள் இருப்பிட தகவல்."}',
 80, TRUE),

('CLAIM', 'Insurance Claim',
 '{"en":["file claim","insurance claim","claim status","raise claim"],"hi":["क्लेम करना","बीमा क्लेम","क्लेम स्टेटस"],"ta":["க்ளைம் செய்ய","காப்பீட்டு க்ளைம்","க்ளைம் நிலை"]}',
 'MAIN_MENU', 'CLAIM_MSG',
 '{"en":"I can guide you with claim support.","hi":"मैं क्लेम सहायता में मार्गदर्शन कर सकता हूँ।","ta":"க்ளைம் உதவியில் நான் வழிகாட்டுகிறேன்."}',
 80, TRUE),

('TELECONSULT', 'Teleconsultation',
 '{"en":["teleconsult","consult doctor","online doctor","video consultation"],"hi":["टेलीकंसल्ट","डॉक्टर से बात","ऑनलाइन डॉक्टर"],"ta":["டெலிகன்சல்ட்","டாக்டருடன் பேச","ஆன்லைன் டாக்டர்"]}',
 'MAIN_MENU', 'TELECONSULT_MSG',
 '{"en":"Let me help you with teleconsultation.","hi":"मैं टेलीकंसल्टेशन में मदद कर सकता हूँ।","ta":"டெலிகன்சல்ட்டில் நான் உதவுகிறேன்."}',
 80, TRUE);

-- -----------------------------------------------------------------------------
-- Verification queries
-- -----------------------------------------------------------------------------
-- SELECT code, name, root_node_code FROM flow_definition;
-- SELECT f.code, n.code, n.type FROM flow_node n JOIN flow_definition f ON n.flow_id = f.id ORDER BY f.id, n.id;
-- SELECT code, name, priority FROM intent_definition WHERE is_active = TRUE ORDER BY priority DESC;
