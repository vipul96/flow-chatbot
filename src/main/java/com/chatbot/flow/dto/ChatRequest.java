package com.chatbot.flow.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Incoming chat message from the user")
public class ChatRequest {

    @Schema(description = "Existing session UUID. Omit to start a new session.", example = "f47ac10b-58cc-4372-a567-0e02b2c3d479")
    private String sessionId;

    @Schema(description = "User message text", example = "I want to download my policy document", requiredMode = Schema.RequiredMode.REQUIRED)
    private String message;

    @Schema(description = "Language override: en, hi, or ta. Auto-detected if omitted.", example = "en", allowableValues = {"en", "hi", "ta"})
    private String language;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
